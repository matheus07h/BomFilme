# ADR 0002 — Implantação da API no Render com banco gerenciado no Neon

## Status

Aceita.

## Contexto

A Sprint 2 pede a API e um banco gerenciado implantados numa plataforma de
container, com migrações aplicadas por task ou CI, segredos fora do
repositório, health check, e a API respondendo mesmo quando o serviço Go não
está acessível. O ajuste de 19/11 da rubrica deixou de exigir uma URL pública
funcionando o tempo todo, mas continua pedindo a implantação em si e as
evidências dela — a equipe, portanto, tinha liberdade para escolher a
plataforma mais simples de operar sem custo, dado que o grupo não tem budget
para infraestrutura paga.

Nas plataformas gratuitas avaliadas, a comunicação gRPC entre dois serviços
privados não está disponível de graça (no Render, por exemplo, um serviço
privado é recurso pago, e um Web Service gratuito não recebe tráfego por
rede privada nem gRPC pelo endereço público). Isso limitou o que dava para
publicar sem custo: a API Java dá para publicar sozinha, o serviço Go de
pagamentos não.

## Decisão

Publicar somente a API Java como Web Service gratuito no Render, usando um
Blueprint (`render.yaml`) versionado no repositório, e usar o Neon como
banco PostgreSQL gerenciado, também no plano gratuito, por manter o dado fora
do Render (o PostgreSQL gratuito do próprio Render expira depois de 30 dias).

O Blueprint:

- builda a imagem a partir do mesmo `Dockerfile.jvm` usado localmente;
- implanta automaticamente (`autoDeployTrigger: checksPass`) só depois que o
  CI aprova o commit na `main`, então a implantação nunca roda sobre um
  código que não passou nas verificações do grupo;
- usa `/q/health/ready` como health check, que também confere a conexão com
  o banco;
- recebe sete valores preenchidos no painel do Render, nunca commitados:
  `BOMFILME_DB_URL`, `BOMFILME_DB_USER`, `BOMFILME_DB_PASSWORD`,
  `TMDB_API_TOKEN`, `BOMFILME_JWT_CHAVE_PRIVADA_PEM`,
  `BOMFILME_JWT_CHAVE_PUBLICA_PEM` e `BOMFILME_ADMIN_EMAIL`. As duas chaves
  JWT são materializadas em arquivos pelo `entrypoint.sh` antes da subida da
  API; o e-mail configurado identifica o usuário a promover a administrador.

As migrações Flyway rodam de duas formas complementares: por uma task do
`mise` (`mise run migrar`), que qualquer integrante roda localmente contra o
Neon, usando as mesmas variáveis de ambiente; e automaticamente na
inicialização da própria API, como já acontecia em desenvolvimento local.

O serviço Go de pagamentos continua existindo só no Docker Compose. A API
precisa responder mesmo com ele fora do ar — o que a ADR 0001 já garante,
via prazo de 1 segundo e compra pendente com resposta HTTP 202 quando o
pagamento falha — então publicar só a API não compromete esse critério.

## Alternativas consideradas

- **Publicar também o serviço Go, em outra plataforma gratuita com suporte
  a gRPC por fora.** Foi descartada por custo de tempo desproporcional ao
  peso desse critério na rubrica: a avaliação do contrato Protobuf e da
  integração gRPC já acontece via `docker compose` e testes de integração,
  então publicar o Go não muda a nota, só adiciona uma segunda implantação
  para manter no ar.
- **Usar o PostgreSQL gratuito do próprio Render em vez do Neon.** Foi
  descartada porque esse plano expira depois de 30 dias, o que é curto
  demais para o período de avaliação e para o uso contínuo do grupo depois
  da entrega.
- **Publicar em uma plataforma paga (ou usar o free trial de um provedor de
  nuvem maior).** Foi descartada por não ser o objetivo da disciplina nem
  do grupo assumir custo recorrente para um projeto acadêmico, e porque a
  rubrica aceita evidências de implantação mesmo quando a URL pública não
  fica permanentemente ativa.

## Consequências

- O Web Service gratuito do Render suspende depois de 15 minutos sem
  tráfego; a primeira requisição depois da suspensão pode demorar cerca de
  um minuto. Isso é aceitável para uma entrega acadêmica, não para uso em
  produção real.
- O time precisa manter os sete valores configurados no painel do Render
  atualizados. Se as credenciais do Neon, o token do TMDB ou as chaves JWT
  mudarem, os respectivos valores precisam ser substituídos. O e-mail do
  administrador também precisa acompanhar a conta escolhida para esse papel.
- Qualquer mudança no `render.yaml` se propaga automaticamente para o
  serviço no próximo sync do Blueprint, inclusive mudanças que alterem
  custo — por isso o Blueprint é revisado como qualquer outro código, por
  pull request.
- Se o grupo precisar publicar o serviço Go no futuro, a ADR recomenda
  registrar a decisão e a plataforma escolhida numa nova ADR, como já
  previsto pela nota da rubrica sobre esse cenário.
