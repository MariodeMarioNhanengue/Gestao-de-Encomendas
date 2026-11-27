package mz.encomendas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedido")
@Getter @Setter @NoArgsConstructor
public class Pedido {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** RN12: código único, ex.: ENC-2026-000123. */
    private String codigo;

    /** RN01: exatamente um cliente. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zona_entrega_id")
    private ZonaEntrega zonaEntrega;

    private String bairro;
    private String enderecoDetalhe;

    @Column(precision = 12, scale = 2) private BigDecimal subtotal;
    @Column(precision = 12, scale = 2) private BigDecimal taxaEntrega;
    @Column(precision = 12, scale = 2) private BigDecimal total;

    /** Nome de um {@link EstadoPedido}. */
    private String estado = EstadoPedido.PENDENTE.name();

    private Integer prazoEntregaDias;
    private String estadoPagamento = "NAO_APLICAVEL";

    private LocalDateTime criadoEm;

    @Column(insertable = false, updatable = false)
    private LocalDateTime atualizadoEm;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPedido> itens = new ArrayList<>();

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<HistoricoEstadoPedido> historico = new ArrayList<>();
}
