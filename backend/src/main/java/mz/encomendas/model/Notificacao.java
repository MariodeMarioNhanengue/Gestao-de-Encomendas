package mz.encomendas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** RF20: registo de cada notificação (email/WhatsApp), com sucesso ou falha. */
@Entity
@Table(name = "notificacao")
@Getter @Setter @NoArgsConstructor
public class Notificacao {
    public static final String EMAIL = "EMAIL";
    public static final String WHATSAPP = "WHATSAPP";
    public static final String ENVIADA = "ENVIADA";
    public static final String FALHADA = "FALHADA";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    private String canal;
    private String destinatario;

    @Column(columnDefinition = "TEXT")
    private String mensagem;

    private String estado = "PENDENTE";
    private String erro;
    private LocalDateTime enviadaEm;
}
