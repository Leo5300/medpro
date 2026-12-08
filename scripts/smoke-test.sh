#!/usr/bin/env bash
# Teste de fumaca da API MedPro (roteiro do professor + consultas).
# Uso: BASE_URL=http://localhost:8080 ./scripts/smoke-test.sh
# Precisa de: bash, curl, jq

BASE_URL="${BASE_URL:-http://localhost:8080}"
LOGIN="${LOGIN:-leonardo.malheiros@medpro.com}"
SENHA="${SENHA:-123456}"

PASSOU=0
FALHOU=0
TMP_HEADERS=$(mktemp)
trap 'rm -f "$TMP_HEADERS"' EXIT

ok()   { PASSOU=$((PASSOU + 1)); echo "  [ok]    $1"; }
erro() { FALHOU=$((FALHOU + 1)); echo "  [FALHA] $1"; echo "          status=$STATUS corpo=${CORPO:0:300}"; }

# req METODO CAMINHO [CORPO] [TOKEN]
req() {
    local metodo=$1 caminho=$2 corpo=$3 token=$4
    local args=(-s -X "$metodo" -D "$TMP_HEADERS" -o - -w '\n%{http_code}')
    [ -n "$corpo" ] && args+=(-H 'Content-Type: application/json' --data "$corpo")
    [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
    local saida
    saida=$(curl "${args[@]}" "$BASE_URL$caminho")
    STATUS=$(echo "$saida" | tail -n1)
    CORPO=$(echo "$saida" | sed '$d')
    LOCATION=$(grep -i '^location:' "$TMP_HEADERS" | sed 's/^[Ll]ocation: *//' | tr -d '\r')
}

espera() { # espera STATUS descricao [filtro jq que deve ser true]
    local esperado=$1 desc=$2 filtro=$3
    if [ "$STATUS" != "$esperado" ]; then erro "$desc (esperado $esperado)"; return; fi
    if [ -n "$filtro" ] && ! echo "$CORPO" | jq -e "$filtro" >/dev/null 2>&1; then erro "$desc (corpo inesperado)"; return; fi
    ok "$desc"
}

corpo_vazio() { [ -z "$(echo "$CORPO" | tr -d '[:space:]')" ]; }

# datas futuras: uma segunda-feira daqui a varias semanas (varia a cada execucao)
SEMANAS=$((10 + RANDOM % 150))
if date -d 'today' >/dev/null 2>&1; then
    SEGUNDA=$(date -d "next monday + $SEMANAS weeks" +%F)
    TERCA=$(date -d "$SEGUNDA + 1 day" +%F)
    QUARTA=$(date -d "$SEGUNDA + 2 day" +%F)
    DOMINGO=$(date -d "$SEGUNDA - 1 day" +%F)
else # macOS
    SEGUNDA=$(date -v+mon -v+${SEMANAS}w +%F)
    TERCA=$(date -j -v+1d -f %F "$SEGUNDA" +%F)
    QUARTA=$(date -j -v+2d -f %F "$SEGUNDA" +%F)
    DOMINGO=$(date -j -v-1d -f %F "$SEGUNDA" +%F)
fi

SUF=$((100000 + RANDOM % 899999))
crm() { printf '%06d' $(( (SUF + $1 * 7919) % 1000000 )); }
cpf() { printf '%011d' $(( SUF * 100000 + $1 )); }
endereco_completo='{"logradouro":"Rua Episcopal","bairro":"Centro","cep":"13560000","cidade":"Sao Carlos","uf":"SP","numero":"100","complemento":"sala 2"}'
endereco_simples='{"logradouro":"Rua XV de Novembro","bairro":"Centro","cep":"13560001","cidade":"Sao Carlos","uf":"SP"}'

medico_json() { echo "{\"nome\":\"$1\",\"email\":\"$2\",\"telefone\":\"16999990001\",\"crm\":\"$3\",\"especialidade\":\"$4\",\"endereco\":$5}"; }
paciente_json() { echo "{\"nome\":\"$1\",\"email\":\"$2\",\"telefone\":\"16999998888\",\"cpf\":\"$3\",\"endereco\":$endereco_completo}"; }

echo "== Autenticacao ($BASE_URL)"
req GET /medicos
espera 401 "T1  GET /medicos sem token -> 401"
corpo_vazio || erro "T1  corpo deveria ser vazio"

req POST /login "{\"login\":\"$LOGIN\",\"senha\":\"errada\"}"
espera 401 "T2  login com senha errada -> 401" '.mensagem == "Login ou senha inválidos"'

req POST /login '{"login":"ninguem@medpro.com","senha":"123456"}'
espera 401 "T3  login de usuario inexistente -> 401" '.mensagem == "Login ou senha inválidos"'

req POST /login "{\"login\":\"$LOGIN\",\"senha\":\"$SENHA\"}"
espera 200 "T4  login correto -> 200 com token" '.token | startswith("eyJ")'
TOKEN=$(echo "$CORPO" | jq -r .token)
if [ -z "$TOKEN" ] || [ "$TOKEN" = "null" ]; then echo "Sem token, abortando."; exit 1; fi

req GET /medicos "" "$TOKEN"
espera 200 "T5  GET /medicos com token -> 200 paginado" '.size == 10 and (.totalElements | type) == "number" and (.content | type) == "array"'

ULTIMO=${TOKEN: -1}; [ "$ULTIMO" = "A" ] && TROCA=B || TROCA=A
TOKEN_RUIM="${TOKEN%?}$TROCA"
req GET /medicos "" "$TOKEN_RUIM"
espera 401 "T6  token adulterado -> 401" '.mensagem == "Token JWT inválido ou expirado!"'

echo "== Medicos"
req POST /medicos "$(medico_json 'Ana Souza' "ana.souza.$SUF@medpro.com" "$(crm 1)" CARDIOLOGIA "$endereco_completo")" "$TOKEN"
espera 201 "T7  cadastrar Ana Souza -> 201" '.id != null and .endereco.numero == "100" and .telefone == "16999990001"'
ID_ANA=$(echo "$CORPO" | jq -r .id)
[[ "$LOCATION" == "$BASE_URL/medicos/$ID_ANA" ]] && ok "T7  header Location = $LOCATION" || erro "T7  Location inesperado: $LOCATION"

req POST /medicos "$(medico_json 'Bruno Lima' "bruno.lima.$SUF@medpro.com" "$(crm 2)" ORTOPEDIA "$endereco_simples")" "$TOKEN"
espera 201 "T8  cadastrar Bruno Lima sem numero/complemento -> 201" '.endereco.numero == null'
ID_BRUNO=$(echo "$CORPO" | jq -r .id)

req GET "/medicos/$ID_ANA" "" "$TOKEN"
espera 200 "T9  detalhar medico -> 200 completo" '.telefone != null and .endereco.cidade == "Sao Carlos" and .crm != null'

req GET "/medicos?size=1000" "" "$TOKEN"
espera 200 "T10 listar medicos -> 200 com Ana e Bruno" "([.content[].id] | index($ID_ANA) != null and index($ID_BRUNO) != null)"
echo "$CORPO" | jq -e '.content[0] | keys == ["crm","email","especialidade","id","nome"]' >/dev/null && ok "T10 itens so com id/nome/email/crm/especialidade" || erro "T10 campos da listagem"
echo "$CORPO" | jq -e '[.content[].nome] as $n | $n == ($n | sort)' >/dev/null && ok "T10 ordenado por nome" || erro "T10 ordenacao por nome"
req GET "/medicos?size=1&page=1" "" "$TOKEN"
espera 200 "T10 paginacao ?size=1&page=1" '.size == 1 and .number == 1 and (.content | length) <= 1'

req PUT /medicos "{\"id\":$ID_ANA,\"telefone\":\"16988887777\"}" "$TOKEN"
espera 200 "T11 atualizar telefone -> 200" '.telefone == "16988887777" and .nome == "Ana Souza" and .endereco.numero == "100"'

# medico extra so para inativar (a Ana continua ativa para as consultas)
req POST /medicos "$(medico_json 'Diego Inativo' "diego.$SUF@medpro.com" "$(crm 3)" DERMATOLOGIA "$endereco_simples")" "$TOKEN"
ID_INATIVO=$(echo "$CORPO" | jq -r .id)
req DELETE "/medicos/$ID_INATIVO" "" "$TOKEN"
espera 204 "T12 excluir medico -> 204"
corpo_vazio || erro "T12 corpo deveria ser vazio"
req GET "/medicos?size=1000" "" "$TOKEN"
espera 200 "T12 medico excluido some da listagem" "([.content[].id] | index($ID_INATIVO)) == null"
req GET "/medicos/$ID_INATIVO" "" "$TOKEN"
espera 200 "T12 detalhar medico excluido ainda -> 200" '.ativo == false'

req GET /medicos/999999 "" "$TOKEN"
espera 404 "T13 medico inexistente -> 404"
corpo_vazio && ok "T13 corpo vazio, sem stack trace" || erro "T13 corpo deveria ser vazio"

req POST /medicos '{"nome":"","email":"email-invalido","telefone":"169","crm":"12","especialidade":"CARDIOLOGIA","endereco":{"logradouro":"Rua A","bairro":"Centro","cep":"123","cidade":"Sao Carlos","uf":"SP"}}' "$TOKEN"
espera 400 "T14 cadastro invalido -> 400 com 4 erros" '(length == 4) and ([.[].campo] | sort == ["crm","email","endereco.cep","nome"])'
echo "$CORPO" | jq -e '.[] | select(.campo == "nome") | .mensagem == "não deve estar em branco"' >/dev/null && ok "T14 mensagens em portugues" || erro "T14 mensagens deveriam estar em portugues"

req POST /medicos '{"nome":"Medica Ginecologia","email":"gine.'$SUF'@medpro.com","telefone":"16999990003","crm":"'$(crm 4)'","especialidade":"GINICOLOGIA","endereco":'"$endereco_simples"'}' "$TOKEN"
espera 201 "Especialidade GINICOLOGIA aceita"
req POST /medicos '{"nome":"Medico Duplicado","email":"ana.souza.'$SUF'@medpro.com","telefone":"16999990004","crm":"'$(crm 5)'","especialidade":"GINECOLOGIA","endereco":'"$endereco_simples"'}' "$TOKEN"
espera 400 "E-mail duplicado -> 400 com mensagem (GINECOLOGIA tambem aceito)" '.mensagem | test("Já existe")'

echo "== Pacientes"
req POST /pacientes "$(paciente_json 'Carla Mendes' "carla.mendes.$SUF@email.com" "$(cpf 1)")" "$TOKEN"
espera 201 "T15 cadastrar Carla Mendes -> 201" '.cpf != null'
ID_CARLA=$(echo "$CORPO" | jq -r .id)
[[ "$LOCATION" == "$BASE_URL/pacientes/$ID_CARLA" ]] && ok "T15 header Location = $LOCATION" || erro "T15 Location inesperado: $LOCATION"

req GET /pacientes
espera 401 "T16 GET /pacientes sem token -> 401"
req GET "/pacientes?size=1000" "" "$TOKEN"
espera 200 "T16 GET /pacientes com token mostra Carla" "([.content[].id] | index($ID_CARLA)) != null"

req POST /pacientes "$(paciente_json 'Leonardo Teste' "leonardo.teste.$SUF@email.com" "$(cpf 2)")" "$TOKEN"; ID_P2=$(echo "$CORPO" | jq -r .id)
req POST /pacientes "$(paciente_json 'Marina Rocha' "marina.$SUF@email.com" "$(cpf 3)")" "$TOKEN"; ID_P3=$(echo "$CORPO" | jq -r .id)
req POST /pacientes "$(paciente_json 'Paulo Inativo' "paulo.$SUF@email.com" "$(cpf 4)")" "$TOKEN"; ID_P_INATIVO=$(echo "$CORPO" | jq -r .id)
req DELETE "/pacientes/$ID_P_INATIVO" "" "$TOKEN"
espera 204 "Exclusao logica de paciente -> 204"
req PUT /pacientes "{\"id\":$ID_P2,\"nome\":\"Leonardo Teste Silva\"}" "$TOKEN"
espera 200 "Atualizar paciente -> 200" '.nome == "Leonardo Teste Silva"'

echo "== Consultas (datas: $SEGUNDA / $TERCA)"
for m in GET POST DELETE; do
    req $m /consultas
    espera 401 "$m /consultas sem token -> 401"
done
req GET /consultas/1
espera 401 "GET /consultas/{id} sem token -> 401"
req GET /consultas "" "$TOKEN_RUIM"
espera 401 "GET /consultas com token adulterado -> 401" '.mensagem == "Token JWT inválido ou expirado!"'

agenda() { echo "{\"idPaciente\":$1,${2:+\"idMedico\":$2,}\"data\":\"$3\"}"; }

req POST /consultas "$(agenda $ID_CARLA $ID_ANA "${SEGUNDA}T10:00")" "$TOKEN"
espera 201 "Agendar com medico -> 201" ".idMedico == $ID_ANA and .idPaciente == $ID_CARLA and .cancelada == false"
ID_C1=$(echo "$CORPO" | jq -r .id)
[[ "$LOCATION" == "$BASE_URL/consultas/$ID_C1" ]] && ok "Location = $LOCATION" || erro "Location inesperado: $LOCATION"
STATUS=$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" "$LOCATION")
espera 200 "GET no Location -> 200"

req POST /consultas "$(agenda $ID_P2 "" "${SEGUNDA}T10:00")" "$TOKEN"
espera 201 "Agendar sem medico -> 201 com medico sorteado" ".idMedico != null and .idMedico != $ID_ANA"

req POST /consultas "$(agenda $ID_P3 $ID_ANA "${SEGUNDA}T10:30")" "$TOKEN"
espera 400 "Mesmo medico em horario sobreposto (10:30) -> 400" '.mensagem == "Médico já possui outra consulta agendada nesse horário!"'

req POST /consultas "$(agenda $ID_CARLA $ID_BRUNO "${SEGUNDA}T15:00")" "$TOKEN"
espera 400 "Paciente com 2a consulta no mesmo dia -> 400" '.mensagem == "Paciente já possui uma consulta agendada neste dia!"'

req POST /consultas "$(agenda $ID_P3 $ID_BRUNO "${DOMINGO}T10:00")" "$TOKEN"
espera 400 "Domingo -> 400" '.mensagem | test("horário de funcionamento")'
req POST /consultas "$(agenda $ID_P3 $ID_BRUNO "${SEGUNDA}T06:00")" "$TOKEN"
espera 400 "06:00 -> 400" '.mensagem | test("horário de funcionamento")'
req POST /consultas "$(agenda $ID_P3 $ID_BRUNO "${SEGUNDA}T19:00")" "$TOKEN"
espera 400 "19:00 -> 400" '.mensagem | test("horário de funcionamento")'
req POST /consultas "$(agenda $ID_P3 $ID_BRUNO "${SEGUNDA}T18:30")" "$TOKEN"
espera 400 "18:30 (terminaria 19:30) -> 400" '.mensagem | test("horário de funcionamento")'
req POST /consultas "$(agenda $ID_P3 $ID_BRUNO "${SEGUNDA}T18:00:00")" "$TOKEN"
espera 201 "18:00 (ultimo horario, com segundos) -> 201"

req POST /consultas "$(agenda $ID_P2 $ID_BRUNO "2020-01-06T10:00")" "$TOKEN"
espera 400 "Data no passado -> 400 antecedencia" '.mensagem | test("antecedência mínima de 30 minutos")'

req POST /consultas "$(agenda $ID_P_INATIVO $ID_BRUNO "${TERCA}T10:00")" "$TOKEN"
espera 400 "Paciente inativo -> 400" '.mensagem == "Não é permitido agendar consulta com paciente inativo!"'
req POST /consultas "$(agenda $ID_P3 $ID_INATIVO "${TERCA}T10:00")" "$TOKEN"
espera 400 "Medico inativo -> 400" '.mensagem == "Não é permitido agendar consulta com médico inativo!"'

req POST /consultas "$(agenda 999999 "" "${TERCA}T10:00")" "$TOKEN"
espera 404 "Paciente inexistente -> 404"
corpo_vazio && ok "404 sem corpo/stack trace" || erro "404 deveria vir sem corpo"
req POST /consultas "$(agenda $ID_P3 999999 "${TERCA}T10:00")" "$TOKEN"
espera 404 "Medico inexistente -> 404"

req POST /consultas "{\"idPaciente\":$ID_P3}" "$TOKEN"
espera 400 "Campo data ausente -> 400 lista campo/mensagem" '.[0].campo == "data" and (.[0].mensagem | type) == "string"'
req POST /consultas '{"idPaciente": 1, "data": ' "$TOKEN"
espera 400 "JSON malformado -> 400" '.mensagem | test("Corpo da requisição")'

req GET "/consultas/$ID_C1" "" "$TOKEN"
espera 200 "Detalhar consulta -> 200" ".id == $ID_C1 and .nomePaciente == \"Carla Mendes\""
req GET /consultas/999999 "" "$TOKEN"
espera 404 "Consulta inexistente -> 404"

echo "== Cancelamento"
req DELETE /consultas "{\"idConsulta\":$ID_C1}" "$TOKEN"
espera 400 "Motivo ausente -> 400 lista" '.[0].campo == "motivo"'
req DELETE /consultas "{\"idConsulta\":$ID_C1,\"motivo\":\"xyz\"}" "$TOKEN"
espera 400 "Motivo invalido -> 400" '.mensagem | test("valor não permitido")'
req DELETE /consultas '{"idConsulta":999999,"motivo":"OUTROS"}' "$TOKEN"
espera 404 "Cancelar consulta inexistente -> 404"
req DELETE /consultas "{\"idConsulta\":$ID_C1,\"motivo\":\"PACIENTE_DESISTIU\"}" "$TOKEN"
espera 204 "Cancelar consulta -> 204"
corpo_vazio || erro "Cancelamento deveria vir sem corpo"
req DELETE /consultas "{\"idConsulta\":$ID_C1,\"motivo\":\"OUTROS\"}" "$TOKEN"
espera 400 "Cancelar de novo -> 400" '.mensagem == "Consulta já foi cancelada!"'

req GET "/consultas?size=200&sort=id,desc" "" "$TOKEN"
espera 200 "Listagem mostra consulta cancelada" ".content[] | select(.id == $ID_C1) | .cancelada == true and .motivoCancelamento == \"PACIENTE_DESISTIU\""
echo "$CORPO" | jq -e '.content[0] | has("id") and has("idPaciente") and has("nomePaciente") and has("idMedico") and has("nomeMedico") and has("data")' >/dev/null && ok "Listagem traz id, paciente, medico e data" || erro "Campos da listagem de consultas"
req GET /consultas "" "$TOKEN"
espera 200 "Listagem padrao: 10 por pagina, ordenada por data" '.size == 10 and ([.content[].data] as $d | $d == ($d | sort))'

req POST /consultas "$(agenda $ID_CARLA $ID_ANA "${SEGUNDA}T10:00")" "$TOKEN"
espera 201 "Depois de cancelar, mesmo horario/dia fica livre -> 201"

echo
echo "Resultado: $PASSOU passaram, $FALHOU falharam"
[ "$FALHOU" -eq 0 ]
