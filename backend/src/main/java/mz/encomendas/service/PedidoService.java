package mz.encomendas.service;

import mz.encomendas.dto.ItemPedidoResponse;
import mz.encomendas.dto.PedidoForm;
import mz.encomendas.dto.PedidoResponse;
import mz.encomendas.dto.PedidoResumoResponse;
import mz.encomendas.dto.ZonaEntregaResponse;
import mz.encomendas.exception.ApiException;
import mz.encomendas.model.*;
import mz.encomendas.repository.ClienteRepository;
import mz.encomendas.repository.DocumentoIdentificacaoRepository;
import mz.encomendas.repository.PedidoRepository;
import mz.encomendas.repository.ProdutoRepository;
import mz.encomendas.repository.ZonaEntregaRepository;
import mz.encomendas.storage.DocumentStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Sprint 3: criação da encomenda.
 * RN01 (um cliente por pedido), RN03 (preço copiado), RN04 (zonas), RN05 (BI e foto), RN06 (telefone),
 * RN09 (produto ativo e com stock), RN12 (código), RN14 (total calculado no servidor),
 * RN16 (limite de quantidade), RN17 (stock descontado ao criar).
 * Nunca se registam em log o BI, o telefone nem a foto.
 */
@Service
public class PedidoService {

    private static final Logger log = LoggerFactory.getLogger(PedidoService.class);
    private static final long MAX_BYTES_FOTO = 5L * 1024 * 1024;

    private final ProdutoRepository produtos;
    private final ZonaEntregaRepository zonas;
    private final ClienteRepository clientes;
    private final PedidoRepository pedidos;
    private final DocumentoIdentificacaoRepository documentos;
    private final DocumentStorage storage;
    private final Clock clock;
    private final ApplicationEventPublisher eventos;
    private final int limiteGlobal;
    private final int retencaoDias;

    public PedidoService(ProdutoRepository produtos, ZonaEntregaRepository zonas, ClienteRepository clientes,
                         PedidoRepository pedidos, DocumentoIdentificacaoRepository documentos,
                         DocumentStorage storage, Clock clock,
                         ApplicationEventPublisher eventos,
                         @Value("${app.order.max-quantity:10}") int limiteGlobal,
                         @Value("${app.order.bi-retention-days:90}") int retencaoDias) {
        this.produtos = produtos;
        this.zonas = zonas;
        this.clientes = clientes;
        this.pedidos = pedidos;
        this.documentos = documentos;
        this.storage = storage;
        this.clock = clock;
        this.eventos = eventos;
        this.limiteGlobal = limiteGlobal;
        this.retencaoDias = retencaoDias;
    }

    /** Zonas onde se entrega, com a taxa de cada uma (RN04). */
    @Transactional(readOnly = true)
    public List<ZonaEntregaResponse> zonasDisponiveis() {
        return zonas.findByAtivaTrueOrderByProvinciaAscCidadeAsc().stream().map(this::toZona).toList();
    }

    /** RF07/RN14: resumo calculado no servidor, sem gravar nem reservar stock. */
    @Transactional(readOnly = true)
    public PedidoResumoResponse orcamento(Long produtoId, Integer quantidade, Long zonaId) {
        if (produtoId == null || quantidade == null || zonaId == null) {
            throw ApiException.badRequest("Indique o produto, a quantidade e a zona de entrega");
        }
        Produto p = produtos.findById(produtoId).orElseThrow(() -> ApiException.notFound("Produto não encontrado"));
        validarDisponibilidade(p, quantidade);
        ZonaEntrega z = zonaAtiva(zonaId);
        CalculoPedido c = CalculoPedido.calcular(p.getPreco(), quantidade, z.getTaxaEntrega());
        return new PedidoResumoResponse(p.getId(), p.getNome(), p.getMoeda(), c.precoUnitario(), c.quantidade(),
                c.subtotal(), c.taxaEntrega(), c.total(), toZona(z));
    }

    @Transactional
    public PedidoResponse criar(PedidoForm f) {
        // 1) Tudo o que não precisa da base de dados, primeiro (falha cedo, sem efeitos)
        String tipoFoto = validarFoto(f.fotoBi());
        String telefone = Formatos.telefone(f.telefone()).orElseThrow(() -> ApiException.badRequest("Telefone inválido"));
        String bi = Formatos.bi(f.numeroBi()).orElseThrow(() -> ApiException.badRequest("Número do BI inválido"));
        ZonaEntrega zona = zonaAtiva(f.zonaId());

        // 2) Bloqueia a linha do produto: duas encomendas em simultâneo não vendem o mesmo stock
        Produto produto = produtos.findWithLockById(f.produtoId())
                .orElseThrow(() -> ApiException.notFound("Produto não encontrado"));
        validarDisponibilidade(produto, f.quantidade());

        // 3) RN14: o preço vem da base de dados e o total é calculado aqui, nunca do navegador
        CalculoPedido calculo = CalculoPedido.calcular(produto.getPreco(), f.quantidade(), zona.getTaxaEntrega());

        // 4) RN17: reserva (desconta) o stock
        produto.setStock(produto.getStock() - f.quantidade());

        // 5) RN01: reutiliza o cliente com o mesmo BI, senão cria
        Cliente cliente = clientes.findByNumeroBi(bi).orElseGet(Cliente::new);
        cliente.setNumeroBi(bi);
        cliente.setNomeCompleto(f.nomeCompleto().trim());
        cliente.setTelefone(telefone);
        cliente.setTelefoneWhatsapp(true);
        if (f.email() != null && !f.email().isBlank()) cliente.setEmail(f.email().trim());
        cliente = clientes.save(cliente);

        LocalDateTime agora = LocalDateTime.now(clock);
        String chave = storage.store(f.fotoBi(), tipoFoto);
        try {
            DocumentoIdentificacao doc = new DocumentoIdentificacao();
            doc.setCliente(cliente);
            doc.setCaminhoFicheiro(chave);
            doc.setMimeType(tipoFoto);
            doc.setTamanhoBytes(f.fotoBi().getSize());
            doc.setEliminarApos(LocalDate.now(clock).plusDays(retencaoDias));
            doc.setConsentimentoEm(agora);
            documentos.save(doc);

            Pedido pedido = new Pedido();
            pedido.setCodigo("TMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
            pedido.setCliente(cliente);
            pedido.setZonaEntrega(zona);
            pedido.setBairro(f.bairro().trim());
            pedido.setEnderecoDetalhe(f.enderecoDetalhe() == null || f.enderecoDetalhe().isBlank() ? null : f.enderecoDetalhe().trim());
            pedido.setSubtotal(calculo.subtotal());
            pedido.setTaxaEntrega(calculo.taxaEntrega());
            pedido.setTotal(calculo.total());
            pedido.setCriadoEm(agora);

            ItemPedido item = new ItemPedido();   // RN03: preço e nome copiados
            item.setPedido(pedido);
            item.setProduto(produto);
            item.setNomeProduto(produto.getNome());
            item.setPrecoUnitario(calculo.precoUnitario());
            item.setQuantidade(calculo.quantidade());
            item.setTotalLinha(calculo.subtotal());
            pedido.getItens().add(item);

            HistoricoEstadoPedido h = new HistoricoEstadoPedido();
            h.setPedido(pedido);
            h.setEstadoNovo(EstadoPedido.PENDENTE.name());
            h.setAlteradoEm(agora);
            h.setNota("Encomenda criada pelo cliente");
            pedido.getHistorico().add(h);

            pedido = pedidos.save(pedido);
            // RN12: o código usa o id gerado pela base de dados, por isso é único e sem corridas
            pedido.setCodigo(String.format("ENC-%d-%06d", LocalDate.now(clock).getYear(), pedido.getId()));
            log.info("Encomenda {} criada", pedido.getCodigo());
            PedidoResponse resposta = toResponse(pedido, cliente, zona, produto.getMoeda());
            // RF19: o aviso ao admin corre depois do commit e em segundo plano (NotificacaoService)
            eventos.publishEvent(new PedidoCriadoEvent(pedido.getId(), resposta, telefone));
            return resposta;
        } catch (RuntimeException e) {
            storage.delete(chave); // não deixar a foto do BI órfã
            throw e;
        }
    }

    // ---------- regras ----------

    /** RN09 e RN16. Lança erro se o produto não puder ser encomendado nesta quantidade. */
    void validarDisponibilidade(Produto p, int quantidade) {
        if (!p.isAtivo() || !p.getCategoria().isAtiva()) {
            throw ApiException.conflict("Este produto já não está disponível");
        }
        if (p.getStock() <= 0) {
            throw ApiException.conflict("Produto esgotado");
        }
        if (quantidade < 1) {
            throw ApiException.badRequest("A quantidade mínima é 1");
        }
        int maximo = p.getQuantidadeMaxima() != null ? p.getQuantidadeMaxima() : limiteGlobal;
        int limite = CatalogoService.limiteQuantidade(p.getStock(), p.getQuantidadeMaxima(), limiteGlobal);
        if (quantidade > limite) {
            if (p.getStock() <= maximo) {
                throw ApiException.conflict("Stock insuficiente: só " + (p.getStock() == 1 ? "há 1 unidade disponível"
                        : "há " + p.getStock() + " unidades disponíveis"));
            }
            throw ApiException.badRequest("Só é possível encomendar até " + maximo + " unidades por encomenda");
        }
    }

    /** RN04: só zonas ativas. A mensagem de erro diz quais são. */
    private ZonaEntrega zonaAtiva(Long id) {
        return zonas.findByIdAndAtivaTrue(id).orElseThrow(() -> {
            String lista = zonas.findByAtivaTrueOrderByProvinciaAscCidadeAsc().stream()
                    .map(ZonaEntrega::getCidade).collect(Collectors.joining(", "));
            return ApiException.badRequest("Zona de entrega não disponível. De momento entregamos em: " + lista);
        });
    }

    /** RN05: obrigatória, JPG/PNG, até 5 MB. O tipo vem do conteúdo, não do que o navegador diz. */
    private String validarFoto(MultipartFile foto) {
        if (foto == null || foto.isEmpty()) throw ApiException.badRequest("Envie a foto do BI");
        if (foto.getSize() > MAX_BYTES_FOTO) throw ApiException.badRequest("A foto do BI deve ter no máximo 5 MB");
        byte[] inicio;
        try (InputStream in = foto.getInputStream()) {
            inicio = in.readNBytes(FotoBi.BYTES_ASSINATURA);
        } catch (IOException e) {
            throw ApiException.badRequest("Não foi possível ler a foto do BI");
        }
        return FotoBi.detetarTipo(inicio).orElseThrow(() -> ApiException.badRequest("A foto do BI deve ser JPG ou PNG"));
    }

    // ---------- conversão ----------

    private ZonaEntregaResponse toZona(ZonaEntrega z) {
        return new ZonaEntregaResponse(z.getId(), z.getProvincia(), z.getCidade(), z.getTaxaEntrega());
    }

    private PedidoResponse toResponse(Pedido p, Cliente c, ZonaEntrega z, String moeda) {
        List<ItemPedidoResponse> itens = p.getItens().stream()
                .map(i -> new ItemPedidoResponse(i.getNomeProduto(), i.getPrecoUnitario(), i.getQuantidade(), i.getTotalLinha()))
                .toList();
        return new PedidoResponse(p.getCodigo(), p.getEstado(), p.getCriadoEm(), c.getNomeCompleto(), itens,
                p.getSubtotal(), p.getTaxaEntrega(), p.getTotal(), moeda,
                z.getProvincia(), z.getCidade(), p.getBairro(), p.getEnderecoDetalhe());
    }
}
