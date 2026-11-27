package mz.encomendas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** RN03: nome e preço são copiados no momento da compra e não mudam se o produto mudar. */
@Entity
@Table(name = "item_pedido")
@Getter @Setter @NoArgsConstructor
public class ItemPedido {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id")
    private Produto produto;

    private String nomeProduto;

    @Column(precision = 12, scale = 2) private BigDecimal precoUnitario;
    private int quantidade;
    @Column(precision = 12, scale = 2) private BigDecimal totalLinha;
}
