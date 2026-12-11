package mz.encomendas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Foto do BI (dado sensível, RNF02). Guarda só a chave do ficheiro no armazenamento privado. */
@Entity
@Table(name = "documento_identificacao")
@Getter @Setter @NoArgsConstructor
public class DocumentoIdentificacao {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    private String tipo = "BI";
    private String caminhoFicheiro;
    private String mimeType;
    private Long tamanhoBytes;

    @Column(insertable = false, updatable = false)
    private LocalDateTime enviadoEm;

    /** RN13: data a partir da qual a foto deve ser eliminada. */
    private LocalDate eliminarApos;

    /** RNF02: momento em que o cliente consentiu o tratamento. */
    private LocalDateTime consentimentoEm;

    /** RN13: quando a foto foi eliminada (o registo fica, sem o ficheiro). */
    private LocalDateTime eliminadoEm;
}
