# user-api

API REST de criação de usuários.

Implementada em **Java 21 / Spring Boot 4.1**, seguindo a estrutura de banco
de dados fornecida no desafio (`roles`, `claims`, `users`, `user_claims`).

## Stack

- Java 21
- Spring Boot 4.1 (Web MVC, Data JPA, Validation)
- PostgreSQL + Flyway (migrations em `src/main/resources/db/migration`)
- Spring Security Crypto (hash de senha com BCrypt)
- SpringDoc OpenAPI / Swagger UI
- JUnit 5, Mockito, AssertJ, Testcontainers

## Estrutura de pacotes

```
com.shipay.user_api
├── config        -> beans de infraestrutura (PasswordEncoder, OpenAPI)
├── controller     -> camada REST
├── domain.entity  -> entidades JPA (User, Role, Claim)
├── dto            -> DTOs de request/response
├── exception      -> exceções de domínio + @RestControllerAdvice
├── repository     -> Spring Data JPA repositories
├── service        -> regras de negócio
└── util           -> utilitários (gerador de senha)
```

## Como rodar localmente

### Opção 1 — Tudo via Docker Compose

Sobe o PostgreSQL e a aplicação (build automático da imagem):

```bash
cp .env.example .env
docker compose up -d --build
```

A API ficará disponível em `http://localhost:8080` (ou na porta definida em
`APP_PORT`).

### Opção 2 — Postgres no Docker + aplicação local (`bootRun`)

Útil para desenvolvimento, com reload/debug pela IDE.

1. Suba apenas o PostgreSQL:

   ```bash
   cp .env.example .env
   docker compose up -d postgres
   ```

2. Exporte as mesmas variáveis de ambiente do `.env` (ou use um plugin como
   `dotenv` da sua IDE) e rode a aplicação:

   ```bash
   export $(cat .env | xargs)
   ./gradlew bootRun
   ```

As migrations do Flyway (`V1.0__create_database_ddl.sql` e
`V1.1__seed_roles.sql`) são aplicadas automaticamente na inicialização e
criam o schema + 3 roles iniciais:

| id | description |
|----|--------------|
| 1  | ADMIN        |
| 2  | MANAGER      |
| 3  | USER         |

## Documentação da API (Swagger / OpenAPI)

Com a aplicação em execução, a documentação interativa está disponível em:

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## Endpoints

### `POST /api/v1/user`

Cria um novo usuário. Campos `name`, `email` e `roleId` são obrigatórios;
`password` é opcional — quando ausente, uma senha aleatória é gerada pelo
servidor e devolvida **uma única vez** na resposta, em `generatedPassword`.
Em todos os casos a senha é armazenada com hash BCrypt, nunca em texto puro.

**Request**

```json
{
    "name": "John Doe",
    "email": "john.doe@example.com",
    "roleId": 3,
    "password": "MyStr0ng#Pass"
}
```

`password` pode ser omitido ou `null`.

**Response — `201 Created`**

```json
{
    "id": 1,
    "name": "John Doe",
    "email": "john.doe@example.com",
    "role": {
        "id": 3,
        "description": "USER"
    },
    "createdAt": "2026-06-14",
    "generatedPassword": null
}
```

Quando a senha é gerada automaticamente, `generatedPassword` traz o valor em
texto puro (única vez em que ele fica disponível).

**Erros**

| Cenário                          | Status | Corpo                                            |
|-----------------------------------|--------|---------------------------------------------------|
| Campo obrigatório ausente/invalido | `400`  | `ErrorResponse` com `fieldErrors` por campo       |
| `email` já cadastrado              | `409`  | `ErrorResponse`                                    |
| `roleId` inexistente                | `422`  | `ErrorResponse`                                    |

As mensagens de validação (`fieldErrors`) ficam centralizadas em
`src/main/resources/ValidationMessages.properties`, seguindo o padrão do
Bean Validation (`@NotBlank(message = "{user.name.required}")`). Isso
facilita manutenção e permite internacionalização (ex.:
`ValidationMessages_pt_BR.properties`).

```json
{
    "timestamp": "2026-06-14T10:00:00",
    "status": 409,
    "error": "Conflict",
    "message": "A user with email 'john.doe@example.com' already exists",
    "fieldErrors": null
}
```

### `GET /api/v1/user`

Lista os usuários cadastrados de forma paginada (parâmetros padrão do Spring
Data: `page`, `size`, `sort`). O campo `generatedPassword` nunca é retornado
nesta listagem.

**Response — `200 OK`**

```json
{
    "content": [
        {
            "id": 1,
            "name": "John Doe",
            "email": "john.doe@example.com",
            "role": {
                "id": 3,
                "description": "USER"
            },
            "createdAt": "2026-06-14",
            "generatedPassword": null
        }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1
}
```

## Testes

```bash
./gradlew test
```

Inclui:

- `UserServiceTest` — regras de negócio (Mockito): senha informada vs.
  gerada, e-mail duplicado, role inexistente, listagem paginada.
- `UserControllerTest` — camada web (`@WebMvcTest` + MockMvc): validação de
  payload, códigos HTTP de cada cenário, listagem paginada.
- `UserCreationIntegrationTest` / `UserListingIntegrationTest` /
  `UserApiApplicationTests` — testes de integração ponta a ponta com
  PostgreSQL real via **Testcontainers** (requer Docker em execução).
