package br.com.portal.solicitacao.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tb_solicitacoes")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class Solicitacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    private Categoria categoria;

    @Enumerated(EnumType.STRING)
    private StatusSolicitacao status;

    private Long solicitanteId;
    private String solicitanteNome;

    private LocalDateTime dataCriacao;
    private LocalDateTime dataConclusao;

    @Column(columnDefinition = "TEXT")
    private String respostaOperador;

    @PrePersist
    public void prePersist() {
        this.dataCriacao = LocalDateTime.now();
        if (this.status == null) {
            this.status = StatusSolicitacao.ABERTO;
        }
    }
}