package mz.encomendas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** RN04: zonas onde se entrega. Só as ativas podem ser escolhidas. */
@Entity
@Table(name = "zona_entrega")
@Getter @Setter @NoArgsConstructor
public class ZonaEntrega {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String provincia;
    private String cidade;

    @Column(precision = 12, scale = 2)
    private BigDecimal taxaEntrega = BigDecimal.ZERO;

    private Integer prazoSugeridoDias;
    private boolean ativa = true;
}
