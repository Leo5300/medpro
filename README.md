# MedPro API

API REST para gestão de uma clínica médica: cadastro de médicos e pacientes, autenticação com JWT e agendamento/cancelamento de consultas.

Projeto 2 da disciplina **Aplicações WEB** – CST em Análise e Desenvolvimento de Sistemas, Faculdade de Tecnologia SENAI Antonio Adolpho Lobbe (São Carlos).
Autor: **Leonardo Marchi Malheiros**.

## API publicada

- URL base: `https://medpro-ch06.onrender.com`
- Usuário de teste (gravado na migration `V6__insert-usuario.sql`):
  - login: `leonardo.malheiros@medpro.com`
  - senha: `123456`

> No plano gratuito do Render a API "dorme" depois de 15 minutos sem acesso. A primeira requisição depois disso pode demorar cerca de 1 minuto.

## Tecnologias

- Java 25
- Spring Boot 4.1.2 (Web MVC, Validation, Data JPA, Security, DevTools)
- PostgreSQL 16 + Flyway
- java-jwt (com.auth0) 4.5.0
- Lombok
- Maven (wrapper `mvnw`)
- Docker / Docker Compose
- Insomnia para testes manuais

## Como rodar

### Com Docker Compose (recomendado)

```bash
cp .env.example .env      # opcional, ja tem valores padrao
docker compose up --build
```

Sobe o PostgreSQL e a API em `http://localhost:8080`. O Flyway cria as tabelas e o usuário de teste sozinho.

Para parar e apagar o banco: `docker compose down -v`

### Sem Docker

Precisa de JDK 25 e de um PostgreSQL rodando com o banco `medpro_api`.

```bash
./mvnw spring-boot:run
```

Por padrão conecta em `jdbc:postgresql://localhost:5432/medpro_api` com `postgres`/`postgres`.

### Testes

```bash
./mvnw test                                        # testes unitarios das regras de negocio
BASE_URL=http://localhost:8080 ./scripts/smoke-test.sh   # testa a API rodando (precisa de curl e jq)
```

## Variáveis de ambiente

| Variável | Descrição | Padrão (local) |
|---|---|---|
| `DB_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/medpro_api` |
| `DB_USER` | usuário do banco | `postgres` |
| `DB_PASSWORD` | senha do banco | `postgres` |
| `JWT_SECRET` | segredo usado para assinar o token | `12345678` (troque em produção) |
| `PORT` | porta HTTP (o Render injeta) | `8080` |

## Endpoints

Todas as rotas, menos `POST /login`, exigem o header `Authorization: Bearer <token>`. Sem token a resposta é **401**.

| Método | Rota | Descrição | Sucesso | Erros |
|---|---|---|---|---|
| POST | `/login` | gera o token JWT (pública) | 200 | 401 |
| POST | `/medicos` | cadastra médico | 201 + `Location` | 400, 401 |
| GET | `/medicos` | lista médicos ativos (10 por página, por nome) | 200 | 401 |
| GET | `/medicos/{id}` | detalha médico | 200 | 404, 401 |
| PUT | `/medicos` | atualiza nome, telefone e endereço | 200 | 400, 404, 401 |
| DELETE | `/medicos/{id}` | exclusão lógica | 204 | 404, 401 |
| POST | `/pacientes` | cadastra paciente | 201 + `Location` | 400, 401 |
| GET | `/pacientes` | lista pacientes ativos (10 por página, por nome) | 200 | 401 |
| GET | `/pacientes/{id}` | detalha paciente | 200 | 404, 401 |
| PUT | `/pacientes` | atualiza nome, telefone e endereço | 200 | 400, 404, 401 |
| DELETE | `/pacientes/{id}` | exclusão lógica | 204 | 404, 401 |
| POST | `/consultas` | agenda consulta | 201 + `Location` | 400, 404, 401 |
| GET | `/consultas` | lista consultas (10 por página, por data) | 200 | 401 |
| GET | `/consultas/{id}` | detalha consulta | 200 | 404, 401 |
| DELETE | `/consultas` | cancela consulta | 204 | 400, 404, 401 |

Paginação: `?page=0&size=10&sort=data,desc` (vale para todas as listagens).

### Formatos de erro

- Regra de negócio: **400** `{"mensagem": "Paciente já possui uma consulta agendada neste dia!"}`
- Validação de campos: **400** `[{"campo": "data", "mensagem": "não deve ser nulo"}]`
- Id inexistente: **404** sem corpo
- Login inválido: **401** `{"mensagem": "Login ou senha inválidos"}`
- Token inválido/expirado: **401** `{"mensagem": "Token JWT inválido ou expirado!"}`

## Consultas

### Agendar

```http
POST /consultas
{
  "idPaciente": 1,
  "idMedico": 2,
  "data": "2027-03-01T10:00"
}
```

`idMedico` é opcional. Se não for enviado, o sistema sorteia um médico ativo que esteja livre nesse horário.

Regras validadas (cada uma em uma classe em `service/validacao`):

- a clínica funciona de **segunda a sábado, das 07:00 às 19:00**;
- cada consulta dura **1 hora**, então o último horário possível é **18:00**;
- antecedência mínima de **30 minutos**;
- não agenda com **paciente inativo** nem com **médico inativo**;
- o paciente só pode ter **uma consulta por dia**;
- o médico não pode ter outra consulta no mesmo horário. Como a consulta dura 1h, uma das 10:00 também bloqueia 10:30;
- consultas canceladas não bloqueiam a agenda.

### Cancelar

```http
DELETE /consultas
{
  "idConsulta": 1,
  "motivo": "PACIENTE_DESISTIU"
}
```

- `motivo` é obrigatório: `PACIENTE_DESISTIU`, `MEDICO_CANCELOU` ou `OUTROS`;
- só pode cancelar com no mínimo **24 horas** de antecedência;
- uma consulta cancelada continua aparecendo na listagem com `"cancelada": true` e o motivo.

## Insomnia

1. No Insomnia: **Import** → selecione `insomnia/MedPro-Projeto-2.json`.
2. Escolha o ambiente **Local** ou **Render** (no Render, troque `base_url` pela URL publicada).
3. Rode **T4 - Login correto**, copie o `token` da resposta e cole na variável `token` do ambiente.
4. As outras requisições já usam `Bearer {{ token }}`.

## Estrutura

```
com.medpro.medpro
├── controller        (Medico, Paciente, Autenticacao, Consulta)
├── enums             (Especialidade, MotivoCancelamento)
├── model/dto         (records Dados*)
├── model/entity      (Medico, Paciente, Endereco, Usuario, Consulta)
├── repository
├── service           (ConsultaService, RegrasClinica)
│   └── validacao     (uma classe por regra de agendamento/cancelamento)
└── infra
    ├── exception     (TratadorDeErros, ValidacaoException)
    └── security      (SecurityConfigurations, SecurityFilter, TokenService, AutenticacaoService)
```

Migrations em `src/main/resources/db/migration` (V1 a V7).

## Deploy

Passo a passo do Render em [DEPLOY.md](DEPLOY.md).
