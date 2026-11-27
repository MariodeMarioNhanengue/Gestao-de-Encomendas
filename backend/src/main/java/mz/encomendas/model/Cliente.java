package mz.encomendas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** RN01: um cliente pode ter vários pedidos. É identificado pelo número do BI. */
@Entity
@Table(name = "cliente")
@Getter @Setter @NoArgsConstructor
public class Cliente {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nomeCompleto;
    private String numeroBi;
    private String telefone;
    private boolean telefoneWhatsapp = true;
    private String email;

    @Column(insertable = false, updatable = false)
    private LocalDateTime criadoEm;
}
