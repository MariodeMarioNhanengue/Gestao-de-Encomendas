package mz.encomendas.service;

import jakarta.persistence.criteria.Predicate;
import mz.encomendas.dto.*;
import mz.encomendas.exception.ApiException;
import mz.encomendas.model.*;
import mz.encomendas.repository.*;
import mz.encomendas.storage.DocumentStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Sprint 4: gestão das encomendas pelo admin (RF13–RF17). Nunca regista BI nem telefone em log. */
@Service
public class PedidoAdminService {

    /** Foto do BI pronta a enviar ao admin. */
    public record Ficheiro(byte[] bytes, String mimeType) {}

    private final PedidoRepository pedidos;
    private final ProdutoRepository produtos;
    private final DocumentoIdentificacaoRepository documentos;
    private final NotificacaoRepository notificacoes;
    private final AdministradorRepository admins;
    private final DocumentStorage storage;
    private final Clock clock;
    private final ApplicationEventPublisher eventos;
    private final String frontendUrl;

    public PedidoAdminService(PedidoRepository pedidos, ProdutoRepository produtos,
                              DocumentoIdentificacaoRepository documentos, NotificacaoRepository notificacoes,
                              AdministradorRepository admins, DocumentStorage storage, Clock clock,
                              ApplicationEventPublisher eventos,
                              @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.pedidos = pedidos;
        this.produtos = produtos;
        this.documentos = documentos;
        this.notificacoes = notificacoes;
        this.admins = admins;
        this.storage = storage;
        this.clock = clock;
        this.eventos = eventos;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    // ---------- RF13: listar e filtrar ----------

    @Transactional(readOnly = true)
    public PedidoAdminPagina listar(String estado, Long zonaId, LocalDate de, LocalDate ate, int pagina, int tamanho) {
        String estadoFiltro = estado == null || estado.isBlank() ? null : parseEstado(estado).name();
        int tam = Math.min(Math.max(tamanho, 1), 50);
        int pag = Math.max(pagina, 0);

        Specification<Pedido> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (estadoFiltro != null) ps.add(cb.equal(root.get("estado"), estadoFiltro));
            if (zonaId != null) ps.add(cb.equal(root.get("zonaEntrega").get("id"), zonaId));
            if (de != null) ps.add(cb.greaterThanOrEqualTo(root.get("criadoEm"), de.atStartOfDay()));
            if (ate != null) ps.add(cb.lessThan(root.get("criadoEm"), ate.plusDays(1).atStartOfDay()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Page<Pedido> r = pedidos.findAll(spec, PageRequest.of(pag, tam, Sort.by(Sort.Direction.DESC, "criadoEm", "id")));
        return new PedidoAdminPagina(r.getContent().stream().map(this::toResumo).toList(),
                r.getTotalElements(), pag, tam, r.getTotalPages());
    }

    /** Total de pedidos por estado (todos os estados aparecem, mesmo com 0). */
    @Transactional(readOnly = true)
    public Map<String, Long> contagens() {
        Map<String, Long> m = new LinkedHashMap<>();
        for (EstadoPedido e : EstadoPedido.values()) m.put(e.name(), 0L);
        for (Object[] linha : pedidos.contarPorEstado()) m.put((String) linha[0], (Long) linha[1]);
        return m;
    }

    // ---------- RF14: detalhe ----------

    @Transactional(readOnly = true)
    public PedidoAdminDetalhe detalhe(Long id) {
        return toDetalhe(obter(id));
    }

    /** RF14: foto do BI mais recente do cliente deste pedido. */
    @Transactional(readOnly = true)
    public Ficheiro fotoBi(Long id) {
        Pedido p = obter(id);
        DocumentoIdentificacao d = documentos.findFirstByClienteIdAndEliminadoEmIsNullOrderByIdDesc(p.getCliente().getId())
                .orElseThrow(() -> ApiException.notFound("Este pedido não tem foto do BI"));
        return new Ficheiro(storage.read(d.getCaminhoFicheiro()), d.getMimeType() == null ? "image/jpeg" : d.getMimeType());
    }

    // ---------- RF17: estado com histórico ----------

    @Transactional
    public PedidoAdminDetalhe alterarEstado(Long id, EstadoRequest req, String emailAdmin) {
        Pedido p = obter(id);
        EstadoPedido atual = EstadoPedido.valueOf(p.getEstado());
        EstadoPedido novo = parseEstado(req.estado());
        if (!atual.podeIrPara(novo)) {                               // RN10 e RN11
            throw ApiException.conflict("Não é possível passar de " + atual + " para " + novo
                    + (atual.finalizado() ? " (a encomenda já está finalizada)" : ""));
        }
        if (novo == EstadoPedido.CANCELADO) devolverStock(p);        // RN17

        HistoricoEstadoPedido h = new HistoricoEstadoPedido();
        h.setPedido(p);
        h.setEstadoAnterior(atual.name());
        h.setEstadoNovo(novo.name());
        h.setAlteradoPor(admins.findByEmailIgnoreCase(emailAdmin).map(Administrador::getId).orElse(null));
        h.setAlteradoEm(LocalDateTime.now(clock));
        h.setNota(req.nota() == null || req.nota().isBlank() ? null : req.nota().trim());
        p.getHistorico().add(h);
        p.setEstado(novo.name());
        // O cliente recebe um email com cada mudança de estado (se tiver indicado o email)
        emailAoCliente(p, MensagensCliente.assuntoEstado(p.getCodigo(), novo), MensagensCliente.corpoEstado(dadosCliente(p), novo));
        return toDetalhe(p);
    }

    private void devolverStock(Pedido p) {
        for (ItemPedido i : p.getItens()) {
            produtos.findWithLockById(i.getProduto().getId())
                    .ifPresent(pr -> pr.setStock(pr.getStock() + i.getQuantidade()));
        }
    }

    // ---------- RF15: prazo ----------

    @Transactional
    public PedidoAdminDetalhe definirPrazo(Long id, int dias) {
        Pedido p = obter(id);
        if (EstadoPedido.valueOf(p.getEstado()).finalizado()) {
            throw ApiException.conflict("A encomenda já está finalizada");
        }
        p.setPrazoEntregaDias(dias);
        return toDetalhe(p);
    }

    // ---------- RF16: WhatsApp ao cliente (link wa.me, MVP) ----------

    @Transactional
    public WhatsAppClienteResponse whatsappCliente(Long id) {
        Pedido p = obter(id);
        if (p.getPrazoEntregaDias() == null) {                       // RN08
            throw ApiException.conflict("Defina primeiro o prazo de entrega");
        }
        String produtosTxt = p.getItens().stream().map(i -> i.getQuantidade() + " x " + i.getNomeProduto())
                .collect(Collectors.joining(", "));
        String texto = MensagensAdmin.mensagemCliente(p.getCliente().getNomeCompleto(), p.getCodigo(), produtosTxt,
                p.getTotal(), moedaDe(p), p.getBairro() + ", " + p.getZonaEntrega().getCidade(), p.getPrazoEntregaDias());
        // MVP: o admin envia manualmente a partir do link; fica registado que a mensagem foi preparada e aberta
        Notificacao n = new Notificacao();
        n.setPedido(p);
        n.setCanal(Notificacao.WHATSAPP);
        n.setDestinatario(p.getCliente().getTelefone());
        n.setMensagem(texto);
        n.setEstado(Notificacao.ENVIADA);
        n.setEnviadaEm(LocalDateTime.now(clock));
        notificacoes.save(n);
        String tel = p.getCliente().getTelefone();
        // O mesmo aviso também vai por email, se o cliente o indicou
        emailAoCliente(p, MensagensCliente.assuntoPrazo(p.getCodigo()), MensagensCliente.corpoPrazo(dadosCliente(p)));
        return new WhatsAppClienteResponse(MensagensAdmin.linkWaMe(tel, texto), MensagensAdmin.linkWhatsAppWeb(tel, texto), texto);
    }

    // ---------- auxiliares ----------

    /** Publica o email ao cliente; só se ele indicou email. Corre depois do commit (NotificacaoService). */
    private void emailAoCliente(Pedido p, String assunto, String corpo) {
        String para = p.getCliente().getEmail();
        if (para == null || para.isBlank()) return;
        eventos.publishEvent(new ClienteAvisoEvent(p.getId(), para.trim(), assunto, corpo));
    }

    private MensagensCliente.Dados dadosCliente(Pedido p) {
        String produtosTxt = p.getItens().stream().map(i -> i.getQuantidade() + " x " + i.getNomeProduto())
                .collect(Collectors.joining(", "));
        return new MensagensCliente.Dados(p.getCliente().getNomeCompleto(), p.getCodigo(), produtosTxt, p.getTotal(),
                moedaDe(p), p.getBairro() + ", " + p.getZonaEntrega().getCidade(), p.getPrazoEntregaDias(),
                frontendUrl + "/consultar?codigo=" + p.getCodigo());
    }

    private Pedido obter(Long id) {
        return pedidos.findById(id).orElseThrow(() -> ApiException.notFound("Encomenda não encontrada"));
    }

    private static EstadoPedido parseEstado(String texto) {
        try {
            return EstadoPedido.valueOf(texto.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Estado inválido: " + texto);
        }
    }

    private static String moedaDe(Pedido p) {
        return p.getItens().isEmpty() ? "MZN" : p.getItens().get(0).getProduto().getMoeda();
    }

    private PedidoAdminResumo toResumo(Pedido p) {
        String produtosTxt = p.getItens().stream().map(i -> i.getQuantidade() + " x " + i.getNomeProduto())
                .collect(Collectors.joining(", "));
        return new PedidoAdminResumo(p.getId(), p.getCodigo(), p.getCriadoEm(), p.getEstado(),
                p.getCliente().getNomeCompleto(), produtosTxt, p.getZonaEntrega().getCidade(),
                p.getTotal(), moedaDe(p), p.getPrazoEntregaDias());
    }

    private PedidoAdminDetalhe toDetalhe(Pedido p) {
        Cliente c = p.getCliente();
        ZonaEntrega z = p.getZonaEntrega();
        Map<Long, String> nomesAdmin = admins.findAllById(p.getHistorico().stream()
                        .map(HistoricoEstadoPedido::getAlteradoPor).filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(Administrador::getId, Administrador::getNome));
        boolean temFoto = documentos.findFirstByClienteIdAndEliminadoEmIsNullOrderByIdDesc(c.getId()).isPresent();

        return new PedidoAdminDetalhe(p.getId(), p.getCodigo(), p.getEstado(), p.getEstadoPagamento(), p.getCriadoEm(),
                new PedidoAdminDetalhe.ClienteAdmin(c.getNomeCompleto(), c.getNumeroBi(), c.getTelefone(), c.getEmail()),
                p.getItens().stream().map(i -> new ItemPedidoResponse(i.getNomeProduto(), i.getPrecoUnitario(),
                        i.getQuantidade(), i.getTotalLinha())).toList(),
                p.getSubtotal(), p.getTaxaEntrega(), p.getTotal(), moedaDe(p),
                z.getProvincia(), z.getCidade(), p.getBairro(), p.getEnderecoDetalhe(),
                p.getPrazoEntregaDias(), z.getPrazoSugeridoDias(),
                EstadoPedido.valueOf(p.getEstado()).transicoesPermitidas().stream().map(Enum::name).toList(),
                temFoto,
                p.getHistorico().stream().sorted(Comparator.comparing(HistoricoEstadoPedido::getAlteradoEm))
                        .map(h -> new PedidoAdminDetalhe.HistoricoItem(h.getEstadoAnterior(), h.getEstadoNovo(),
                                h.getAlteradoPor() == null ? "Sistema" : nomesAdmin.getOrDefault(h.getAlteradoPor(), "Admin"),
                                h.getAlteradoEm(), h.getNota())).toList(),
                notificacoes.findByPedidoIdOrderByIdAsc(p.getId()).stream()
                        .map(n -> new PedidoAdminDetalhe.NotificacaoItem(n.getCanal(), n.getDestinatario(), n.getEstado(),
                                n.getErro(), n.getEnviadaEm())).toList());
    }
}
