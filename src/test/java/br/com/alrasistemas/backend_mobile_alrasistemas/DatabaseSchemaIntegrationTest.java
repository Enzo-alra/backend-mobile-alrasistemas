package br.com.alrasistemas.backend_mobile_alrasistemas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.DadosEmpresaEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.DadosEmpresaRepository;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = "app.security.bootstrap.enabled=true"
)
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(
        named = "RUN_DATABASE_INTEGRATION_TESTS",
        matches = "true"
)
class DatabaseSchemaIntegrationTest {

    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "\\\"token\\\":\\\"([^\\\"]+)\\\""
    );

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DadosEmpresaRepository empresaRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void flywayCriaTabelasEFluxoDeAutenticacaoFunciona() throws Exception {
        List<String> tabelas = jdbcTemplate.queryForList(
                """
                SELECT tablename
                  FROM pg_tables
                 WHERE schemaname = 'public'
                """,
                String.class
        );

        assertTrue(tabelas.contains("dados_empresas"));
        assertTrue(tabelas.contains("funcionarios_login"));
        assertTrue(tabelas.contains("acessos"));
        assertTrue(tabelas.contains("flyway_schema_history"));

        Integer migrationsAplicadas = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE success",
                Integer.class
        );
        assertEquals(3, migrationsAplicadas);

        DadosEmpresaEntity empresa = new DadosEmpresaEntity();
        empresa.setIdSistema("SISTEMA-TESTE");
        empresa.setNome("Empresa de Teste");
        empresa.setStatus(StatusCadastro.ATIVO);
        empresaRepository.saveAndFlush(empresa);
        assertEquals("SISTEMA-TESTE", empresa.getIdSistema());

        String colunaPkEmpresa = jdbcTemplate.queryForObject(
                """
                SELECT a.attname
                  FROM pg_constraint c
                  JOIN pg_attribute a
                    ON a.attrelid = c.conrelid
                   AND a.attnum = ANY (c.conkey)
                 WHERE c.conrelid = 'public.dados_empresas'::regclass
                   AND c.contype = 'p'
                """,
                String.class
        );
        assertEquals("id_sistema", colunaPkEmpresa);

        mockMvc.perform(post("/funcionarios/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idSistema": "SISTEMA-TESTE",
                                  "nome": "Administrador",
                                  "login": "admin",
                                  "senha": "senha-segura-123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.administrador").value(true))
                .andExpect(jsonPath("$.status").value("ATIVO"));

        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .header(HttpHeaders.USER_AGENT, "JUnit")
                        .header("X-App-Version", "1.0.0-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idSistema": "SISTEMA-TESTE",
                                  "login": "admin",
                                  "senha": "senha-segura-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.funcionario.login").value("admin"))
                .andReturn();

        Matcher matcher = TOKEN_PATTERN.matcher(loginResult.getResponse().getContentAsString());
        assertTrue(matcher.find());
        String token = matcher.group(1);

        mockMvc.perform(get("/funcionarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].login").value("admin"));

        mockMvc.perform(get("/acessos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sucesso").value(true));

        mockMvc.perform(get("/auth/account")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.funcionario.login").value("admin"))
                .andExpect(jsonPath("$.statusMultilojas").value("NAO_CONFIGURADO"))
                .andExpect(jsonPath("$.empresa.idSistema").value("SISTEMA-TESTE"))
                .andExpect(jsonPath("$.empresa.nome").value("Empresa de Teste"))
                .andExpect(jsonPath("$.empresa.fotoUrl").doesNotExist());

        mockMvc.perform(put("/auth/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "senha-segura-123",
                                  "novaSenha": "nova-senha-segura-456",
                                  "confirmacaoNovaSenha": "nova-senha-segura-456"
                                }
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());

        Integer acessosEncerrados = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM acessos WHERE horario_saida IS NOT NULL",
                Integer.class
        );
        assertEquals(1, acessosEncerrados);
    }
}
