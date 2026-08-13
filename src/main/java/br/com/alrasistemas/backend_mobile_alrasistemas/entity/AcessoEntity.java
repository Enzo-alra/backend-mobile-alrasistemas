package br.com.alrasistemas.backend_mobile_alrasistemas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.net.InetAddress;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "acessos", schema = "public")
@Getter
@Setter
@NoArgsConstructor
public class AcessoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_acesso")
    private Long idAcesso;

    @Column(name = "id_funcionario")
    private Long idFuncionario;

    @Column(name = "id_sistema", nullable = false, length = 100)
    private String idSistema;

    @Column(name = "login_informado", nullable = false, length = 100)
    private String loginInformado;

    @JdbcTypeCode(SqlTypes.INET)
    @Column(name = "ip_acesso", nullable = false, columnDefinition = "inet")
    private InetAddress ipAcesso;

    @CreationTimestamp
    @Column(name = "horario", nullable = false, updatable = false)
    private Instant horario;

    @Column(name = "horario_saida")
    private Instant horarioSaida;

    @Column(name = "sucesso", nullable = false)
    private Boolean sucesso;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "versao_aplicativo", length = 50)
    private String versaoAplicativo;

    @Column(name = "motivo_falha", length = 255)
    private String motivoFalha;
}
