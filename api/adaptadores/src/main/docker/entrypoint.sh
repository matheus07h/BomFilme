#!/bin/sh
set -eu

# Aceita URL JDBC diretamente ou converte uma URI PostgreSQL para o driver JDBC.
# Usuário e senha são passados em variáveis separadas pela plataforma.
case "${BOMFILME_DB_URL:-}" in
  postgres://*|postgresql://*)
    endereco="${BOMFILME_DB_URL#*://}"
    endereco="${endereco#*@}"
    export BOMFILME_DB_URL="jdbc:postgresql://${endereco}"
    ;;
esac

# Em produção não há volume com as chaves JWT, só variáveis de ambiente. Quando a
# plataforma fornece o conteúdo PEM (com \n escapado) nessas variáveis, materializa
# os arquivos num diretório gravável por qualquer usuário antes de subir a API, e
# aponta BOMFILME_JWT_CHAVE_PRIVADA/PUBLICA para eles.
valor_privada_pem="${BOMFILME_JWT_CHAVE_PRIVADA_PEM:-}"
echo "DIAGNOSTICO: tamanho de BOMFILME_JWT_CHAVE_PRIVADA_PEM = ${#valor_privada_pem}" >&2
if [ -n "${BOMFILME_JWT_CHAVE_PRIVADA_PEM:-}" ]; then
  diretorio_chaves=/tmp/chaves-jwt
  mkdir -p "$diretorio_chaves"
  printf '%b' "$BOMFILME_JWT_CHAVE_PRIVADA_PEM" > "$diretorio_chaves/privada.pem"
  printf '%b' "$BOMFILME_JWT_CHAVE_PUBLICA_PEM" > "$diretorio_chaves/publica.pem"
  chmod 600 "$diretorio_chaves/privada.pem"
  chmod 644 "$diretorio_chaves/publica.pem"
  export BOMFILME_JWT_CHAVE_PRIVADA="$diretorio_chaves/privada.pem"
  export BOMFILME_JWT_CHAVE_PUBLICA="$diretorio_chaves/publica.pem"
  echo "DIAGNOSTICO: chaves materializadas, head do arquivo:" >&2
  head -c 40 "$diretorio_chaves/privada.pem" >&2
  echo "" >&2
fi
echo "DIAGNOSTICO: BOMFILME_JWT_CHAVE_PRIVADA=${BOMFILME_JWT_CHAVE_PRIVADA:-<vazio>}" >&2

exec java --add-opens java.base/java.lang=ALL-UNNAMED -jar /aplicacao/quarkus-run.jar
