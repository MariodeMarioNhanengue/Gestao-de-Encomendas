package mz.encomendas.service;

import mz.encomendas.dto.ItemPedidoResponse;
import mz.encomendas.dto.PedidoConsultaResponse;
import mz.encomendas.exception.ApiException;
import mz.encomendas.model.HistoricoEstadoPedido;
import mz.encomendas.model.Pedido;
import mz.encomendas.repository.PedidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * RF09: consulta pública da encomenda com código + telefone.
 * Os códigos são sequenciais (ENC-2026-000007), por isso o telefone é a prova de que quem pergunta é o cliente.
 * Defesas: a mesma resposta para "código inexistente" e "telefone errado" (não revela que códigos existem),
 * limite por IP e bloqueio temporário de um código depois de falhas repetidas.
 */
@Service
public class PedidoConsultaService {

    static final String NAO_ENCONTRADA = "Encomenda não encontrada. Confirme o código e o telefone usados na encomenda.";
    private static final Pattern CODIGO = Pattern.compile("^ENC-\\d{4}-\\d{6}$");

    private final PedidoRepository pedidos;
    private final LimitadorTentativas porIp;
    private final LimitadorTentativas porCodigo;

    public PedidoConsultaService(PedidoRepository pedidos, Clock clock) {
        this.pedidos = pedidos;
        this.porIp = new LimitadorTentativas(clock, 30, Duration.ofMinutes(10));      // todas as consultas do IP
        this.porCodigo = new LimitadorTentativas(clock, 5, Duration.ofMinutes(15));   // só as falhadas, por código
    }

    @Transactional(readOnly = true)
    public PedidoConsultaResponse consultar(String codigoBruto, String telefoneBruto, String ip) {
        String chaveIp = ip == null || ip.isBlank() ? "desconhecido" : ip;
        if (!porIp.permitido(chaveIp)) throw demasiadas();
        porIp.registar(chaveIp);

        String codigo = codigoBruto == null ? "" : codigoBruto.strip().toUpperCase(Locale.ROOT);
        boolean formatoValido = CODIGO.matcher(codigo).matches();
        if (formatoValido && !porCodigo.permitido(codigo)) throw demasiadas();

        String telefone = Formatos.telefone(telefoneBruto).orElse(null);
        Pedido p = formatoValido ? pedidos.findByCodigo(codigo).orElse(null) : null;
        boolean ok = p != null && telefone != null && iguais(p.getCliente().getTelefone(), telefone);
        if (!ok) {
            if (formatoValido) porCodigo.registar(codigo);
            throw ApiException.notFound(NAO_ENCONTRADA);
        }
        porCodigo.limpar(codigo);
        return toResponse(p);
    }

    private static boolean iguais(String a, String b) {
        return a != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static ApiException demasiadas() {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Demasiadas tentativas. Tente novamente dentro de alguns minutos.");
    }

    private PedidoConsultaResponse toResponse(Pedido p) {
        String moeda = p.getItens().isEmpty() ? "MZN" : p.getItens().get(0).getProduto().getMoeda();
        return new PedidoConsultaResponse(p.getCodigo(), p.getEstado(), p.getCriadoEm(),
                p.getItens().stream().map(i -> new ItemPedidoResponse(i.getNomeProduto(), i.getPrecoUnitario(),
                        i.getQuantidade(), i.getTotalLinha())).toList(),
                p.getSubtotal(), p.getTaxaEntrega(), p.getTotal(), moeda,
                p.getZonaEntrega().getCidade(), p.getBairro(), p.getPrazoEntregaDias(),
                p.getHistorico().stream().sorted(Comparator.comparing(HistoricoEstadoPedido::getAlteradoEm))
                        .map(h -> new PedidoConsultaResponse.Passo(h.getEstadoNovo(), h.getAlteradoEm())).toList());
    }
}
