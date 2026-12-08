# Deploy no Render

Passo a passo para publicar a API MedPro no [Render](https://render.com) usando o plano gratuito: um **PostgreSQL** e um **Web Service com Docker**, os dois **na mesma região**.

> Limites conferidos em https://render.com/docs/free em dezembro de 2026. Veja a seção 8 antes de escolher a data de criação do banco.

## 1. Criar o PostgreSQL

1. No painel do Render: **New → Postgres**.
2. Preencha:
   - **Name**: `medpro-db`
   - **Database**: `medpro_api`
   - **User**: `medpro` (ou deixe o Render gerar)
   - **Region**: escolha uma (ex.: `Ohio (US East)`) e **anote**. O Web Service tem que ficar na **mesma região**.
   - **Plan**: Free
3. Clique em **Create Database** e espere o status ficar **Available**.

## 2. Montar o `DB_URL`, `DB_USER` e `DB_PASSWORD`

Na página do banco, aba **Info** (seção *Connections*), copie a **Internal Database URL**. Ela vem neste formato:

```
postgresql://USUARIO:SENHA@HOST_INTERNO/medpro_api
```

Esse formato **não serve direto para o JDBC**. Separe as partes:

| Variável | Valor |
|---|---|
| `DB_URL` | `jdbc:postgresql://HOST_INTERNO:5432/medpro_api` |
| `DB_USER` | `USUARIO` |
| `DB_PASSWORD` | `SENHA` |

Exemplo (valores fictícios):

```
Internal Database URL: postgresql://medpro:Xyz123abc@dpg-abc123xyz-a/medpro_api
DB_URL      = jdbc:postgresql://dpg-abc123xyz-a:5432/medpro_api
DB_USER     = medpro
DB_PASSWORD = Xyz123abc
```

Use o host **interno**, não o externo (o que termina em `.render.com`).

## 3. Criar o Web Service

1. **New → Web Service** → conecte o GitHub e escolha o repositório `medpro`.
2. Preencha:
   - **Name**: `medpro-api` (vira a URL `https://medpro-api.onrender.com`, ou com um sufixo se o nome já existir)
   - **Language**: **Docker**
   - **Branch**: `main`
   - **Root Directory**: deixe vazio (o `Dockerfile` está na raiz)
   - **Region**: **a mesma do banco**
   - **Instance Type**: Free
3. Em **Advanced**, deixe o **Health Check Path em branco**. Todas as rotas exigem token, então um health check daria 401 e o deploy falharia.

## 4. Variáveis de ambiente

Ainda na criação do serviço (ou depois, em **Environment**), adicione:

| Key | Value |
|---|---|
| `DB_URL` | `jdbc:postgresql://HOST_INTERNO:5432/medpro_api` |
| `DB_USER` | usuário do banco |
| `DB_PASSWORD` | senha do banco |
| `JWT_SECRET` | um segredo forte, gerado com `openssl rand -base64 32` |
| `TZ` | `America/Sao_Paulo` |

Não crie a variável `PORT`: o Render injeta sozinho e a aplicação já lê com `server.port=${PORT:8080}`.

## 5. Primeiro deploy

Clique em **Deploy Web Service** e acompanhe a aba **Logs**:

1. o Render faz o build da imagem com o `Dockerfile` (alguns minutos na primeira vez);
2. na subida, o Flyway aplica as migrations `V1` a `V7`: cria as tabelas e insere o usuário de teste;
3. o deploy termina quando aparecer `Started MedproApplication` e o status ficar **Live**.

## 6. Testar

No Insomnia, importe `insomnia/MedPro-Projeto-2.json`, escolha o ambiente **Render** e troque `base_url` pela URL do serviço.

```bash
curl -X POST https://<servico>.onrender.com/login \
  -H "Content-Type: application/json" \
  -d '{"login":"leonardo.malheiros@medpro.com","senha":"123456"}'
```

Copie o `token`, cole na variável `token` do ambiente e teste `/medicos`, `/pacientes` e `/consultas`.

Também dá para rodar o teste automático contra o Render:

```bash
BASE_URL=https://<servico>.onrender.com ./scripts/smoke-test.sh
```

O script cria médicos, pacientes e consultas de teste no banco. Rode antes de entregar, se quiser deixar dados de exemplo, ou não rode, se preferir o banco limpo.

## 7. Atualizar o README

Troque `https://<preencher>.onrender.com` no `README.md` pela URL real e faça o push:

```bash
git add README.md
git commit -m "url da api no render"
git push
```

O Render faz um novo deploy sozinho a cada push na `main`.

## 8. Cuidados com o plano gratuito

- **O PostgreSQL gratuito expira 30 dias depois de criado.** Depois disso fica inacessível; há 14 dias para fazer upgrade e então o Render apaga o banco. **Crie o banco de forma que os 30 dias cubram a data de encerramento da avaliação.** Se precisar, crie um banco novo, atualize `DB_URL`/`DB_USER`/`DB_PASSWORD` no Web Service e faça um **Manual Deploy**. O Flyway recria tudo e o usuário de teste.
- Só pode existir **1 banco gratuito ativo** por conta. O limite é 1 GB e **não há backup**.
- O Web Service gratuito **dorme depois de 15 minutos sem requisições**. A próxima requisição acorda o serviço, mas demora **cerca de 1 minuto**. A API continua funcional, só fica lenta no primeiro acesso.
  - Antes de mostrar ao professor, faça uma requisição qualquer (ex.: o `POST /login`) para acordar a API.
  - Para evitar o sono, dá para usar um monitor externo gratuito (ex.: UptimeRobot) chamando a URL a cada 10–14 minutos. Uma resposta 401 também conta como tráfego. Atenção: a conta tem **750 horas gratuitas por mês** somadas entre todos os serviços gratuitos, e um serviço sempre acordado gasta ~720 h. Se as horas acabarem, o Render suspende os serviços até o mês seguinte.
- O serviço gratuito tem **512 MB de RAM e 0,1 CPU**. O `Dockerfile` já limita a JVM (`-XX:MaxRAMPercentage=75 -XX:+UseSerialGC`). A subida demora mais que no computador local; isso é normal.

## 9. Problemas comuns

| Sintoma no log | Causa provável / solução |
|---|---|
| `Connection refused`, `UnknownHostException` ou `Connection attempt failed` | Banco e Web Service em **regiões diferentes**, ou uso do host **externo**. Use o host da *Internal Database URL* e a mesma região. |
| `password authentication failed for user` | `DB_USER`/`DB_PASSWORD` errados. Copie de novo da aba Info do banco (sem espaços no fim). |
| `Driver ... claims to not accept jdbcUrl` | `DB_URL` sem o prefixo `jdbc:`. Deve começar com `jdbc:postgresql://`. |
| Erro do Flyway (`Validate failed`, `checksum mismatch`) | Alguma migration já aplicada foi alterada. Nunca edite migrations antigas: crie uma nova. Em último caso, crie um banco novo. |
| `No open ports detected` / deploy travado | A app ainda não subiu (veja o erro acima no log) ou alguém fixou `server.port`. Não defina `PORT` manualmente. |
| `401` com token gerado antes do deploy | O `JWT_SECRET` mudou ou o token passou de 2 horas. Faça login de novo. |
| Primeira requisição demora ~1 minuto | Cold start do plano gratuito (o serviço estava dormindo). É esperado. |
| `OutOfMemoryError` / serviço reiniciando | Confirme que o deploy usa o `Dockerfile` do repositório (com as flags de memória). |
