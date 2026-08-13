package br.com.alrasistemas.backend_mobile_alrasistemas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "dados_empresas", schema = "public")
@Getter
@Setter
@NoArgsConstructor
public class DadosEmpresaEntity {

    @Id
    @Column(name = "id_sistema", nullable = false, length = 100)
    private String idSistema;

    @Column(name = "foto", length = 1024)
    private String foto;

    @Column(name = "nome", nullable = false, length = 200)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusCadastro status = StatusCadastro.ATIVO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_multilojas", nullable = false, length = 20)
    private StatusMultilojas statusMultilojas = StatusMultilojas.NAO_CONFIGURADO;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;
}
