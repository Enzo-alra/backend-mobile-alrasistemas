# Backend Mobile Alra Sistemas

API Spring Boot do aplicativo mobile da Alra Sistemas para autenticação, funcionários e
auditoria de acessos.

## Stack

- Spring Boot 4.0.3 e Spring Framework 7.0.5
- Java 25 e Maven Wrapper 3.9.14
- Tomcat 11.0.18 e Hibernate 7.2.4.Final
- PostgreSQL JDBC 42.7.4 e Flyway
- Jackson 2.20.2, Lombok 1.18.46 e JJWT 0.11.2
- AWS SDK S3 2.25.39 e Commons Net 3.11.1

O Spring Boot 4 usa Jackson 3 internamente. O Jackson 2.20.2 permanece como dependência
para compatibilidade com `jjwt-jackson` 0.11.2.

## Configuração do banco local

A configuração padrão aponta para:

```text
jdbc:postgresql://localhost:5432/app_mobile_alrasistemas
```

Crie o banco antes da primeira execução:

```sql
CREATE DATABASE app_mobile_alrasistemas WITH ENCODING 'UTF8';
```

O arquivo `config/application-local.properties` é usado por padrão durante o desenvolvimento
e está ignorado pelo Git. Informe nele a senha real do PostgreSQL. Ele já
possui um segredo JWT exclusivo para testes locais; em produção, forneça outro segredo pela
variável `APP_JWT_SECRET`.

Para iniciar pelo PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

No NetBeans não é necessário informar o perfil enquanto o projeto estiver sendo testado
localmente. O perfil `local` é o padrão. O `pom.xml` também já contém a propriedade
`start-class`; isso corrige o erro em que o NetBeans tentava executar literalmente
`${start-class}`.

Também é possível executar sem perfil, usando variáveis de ambiente:

```powershell
$env:SPRING_DATASOURCE_USERNAME = 'postgres'
$env:SPRING_DATASOURCE_PASSWORD = 'sua-senha-local'
$env:APP_JWT_SECRET = 'um-segredo-forte-com-pelo-menos-32-caracteres'
$env:APP_BOOTSTRAP_ENABLED = 'true'
.\mvnw.cmd spring-boot:run
```

## Flyway e tabelas

As migrations ficam em `src/main/resources/db/migration`. O Flyway cria a tabela de
controle `flyway_schema_history` e aplica, em ordem:

- `V1__estrutura_inicial.sql`;
- `V2__cria_empresas_funcionarios_e_acessos.sql`;
- `V3__adiciona_status_multilojas.sql`.

O Hibernate usa `ddl-auto=validate`: somente o Flyway altera o esquema e o Hibernate
confere se ele corresponde às entidades.

O modelo inicial contém:

- `dados_empresas`: empresa, nome, status e chave da foto no S3;
- `funcionarios_login`: login por empresa, senha BCrypt, status e indicador de administrador;
- `acessos`: tentativas de login, IP, horários de entrada e saída, resultado, user-agent,
  versão do aplicativo e motivo da falha.

A coluna `foto` guarda somente a chave do objeto no S3, por exemplo
`empresas/123/logo.webp`. Não deve guardar uma URL pré-assinada, pois ela expira.

## Primeiro acesso

Por enquanto a empresa é configurada diretamente no banco:

```sql
INSERT INTO public.dados_empresas (id_sistema, nome, status)
VALUES ('SEU-ID-SISTEMA', 'Sua Empresa', 'ATIVO');
```

Com `app.security.bootstrap.enabled=true`, crie o primeiro administrador. Esse endpoint
só funciona se a empresa ainda não possuir nenhum funcionário:

```http
POST /funcionarios/bootstrap
Content-Type: application/json

{
  "idSistema": "SEU-ID-SISTEMA",
  "nome": "Administrador",
  "login": "admin",
  "senha": "senha-forte"
}
```

Depois do primeiro cadastro, altere `app.security.bootstrap.enabled` para `false` e reinicie
a API.

## Endpoints

A URL local base é:

```text
http://localhost:8095/backend-mobile-alrasistemas
```

Endpoints públicos:

- `POST /auth/login` — autentica e registra o acesso;
- `POST /funcionarios/bootstrap` — cria somente o primeiro administrador, quando habilitado;
- `GET /actuator/health` — verifica a saúde da aplicação.

Exemplo de login:

```http
POST /auth/login
Content-Type: application/json
X-App-Version: 1.0.0

{
  "idSistema": "SEU-ID-SISTEMA",
  "login": "admin",
  "senha": "senha-forte"
}
```

Envie o token retornado nos demais endpoints:

```http
Authorization: Bearer SEU_TOKEN
```

Autenticação:

- `GET /auth/me` — retorna o funcionário autenticado;
- `POST /auth/logout` — encerra o acesso atual e invalida imediatamente esse token.
- `GET /auth/account` — retorna os dados da conta e o status da integração Multilojas;
- `PUT /auth/password` — altera a própria senha e encerra a sessão atual.

Funcionários, restritos a administradores:

- `POST /funcionarios` — cadastra funcionário;
- `GET /funcionarios?status=ATIVO&page=0&size=20` — lista funcionários;
- `GET /funcionarios/{id}` — consulta um funcionário;
- `PUT /funcionarios/{id}` — atualiza dados, senha opcional, perfil e status;
- `PATCH /funcionarios/{id}/status` — altera somente o status.

Exemplo de cadastro:

```json
{
  "nome": "Maria da Silva",
  "login": "maria",
  "senha": "senha-segura",
  "administrador": false
}
```

Acessos, restritos a administradores:

- `GET /acessos` — lista a auditoria;
- `GET /acessos/{id}` — consulta um acesso;
- filtros opcionais: `idFuncionario`, `sucesso`, `inicio`, `fim`, `page` e `size`.

Exemplo com período em UTC:

```text
GET /acessos?sucesso=true&inicio=2026-08-01T00:00:00Z&fim=2026-08-08T00:00:00Z
```

Todas as consultas respeitam o `id_sistema` do usuário autenticado. Um administrador de
uma empresa não consegue consultar ou alterar registros de outra empresa.

Empresas:

- `POST /empresas/nomes` — recebe até 200 IDs Sistema e devolve somente `idSistema` e
  `nomeEmpresa`. Exige autenticação e não consulta nem devolve credenciais;
- `PUT /empresas/foto` — exclusivo para administradores, recebe a parte multipart
  `foto`, aceita JPG, PNG ou WebP válido com até 5 MB, envia o objeto ao S3 e grava apenas
  sua chave em `dados_empresas.foto`.

Exemplo da consulta de nomes:

```json
{
  "idsSistema": ["22072026003417"]
}
```

O retorno de `GET /auth/account` inclui também:

```json
{
  "empresa": {
    "idSistema": "22072026003417",
    "nome": "Grupo Alra Teste",
    "fotoUrl": "https://cdn.exemplo.com/empresas/22072026003417/foto.webp"
  }
}
```

Para habilitar o upload, configure `APP_S3_BUCKET`, `APP_S3_REGION`, credenciais AWS no
ambiente do servidor e `APP_S3_PUBLIC_BASE_URL`. Sem bucket configurado, o upload retorna
HTTP 503. A URL pública nunca é armazenada na tabela; ela é montada a partir da chave.

## Validação

```powershell
.\mvnw.cmd verify
```

O teste de integração completo também pode ser ativado com
`RUN_DATABASE_INTEGRATION_TESTS=true`; ele requer uma instância PostgreSQL de teste e as
propriedades de conexão correspondentes.
