package mz.encomendas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "historico_estado_pedido")
@Getter @Setter @NoArgsConstructor
public class HistoricoEstadoPedido {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    private String estadoAnterior;
    private String estadoNovo;

    /** id do administrador; null quando o estado inicial é criado pelo sistema. */
    private Long alteradoPor;

    private LocalDateTime alteradoEm;
    private String nota;
}
