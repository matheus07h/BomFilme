# BomFilme

[![CI](https://github.com/matheus07h/BomFilme/actions/workflows/ci.yml/badge.svg)](https://github.com/matheus07h/BomFilme/actions/workflows/ci.yml)

Projeto da disciplina DIM0547 — Desenvolvimento de Sistemas Web II, UFRN, período 2026.2.

O BomFilme é um sistema de ingressos e avaliações de filmes para espectadores e administradores de redes de cinema. O MVP inclui catálogo de filmes importado do TMDB, redes, cinemas, salas, sessões, assentos, compra de ingresso com pagamento simulado e avaliações.

| | |
| --- | --- |
| API no ar | [bomfilme-api.onrender.com](https://bomfilme-api.onrender.com) — plano gratuito do Render; a primeira requisição após inatividade pode demorar cerca de um minuto |
| OpenAPI publicado | [bomfilme-api.onrender.com/q/openapi](https://bomfilme-api.onrender.com/q/openapi) |
| Vídeo da Sprint 2 | [youtu.be/LMBDZKceBZY](https://youtu.be/LMBDZKceBZY) |
| Vídeo da Sprint 1 | [youtu.be/klJ6hjxVLYs](https://youtu.be/klJ6hjxVLYs?si=YuqccERRofqsbJz7) |
| Licença | [MIT](LICENSE) |

## Arquitetura

```mermaid
flowchart LR
    Cliente[Cliente HTTP] -->|REST/JSON + JWT| API[API Java / Quarkus<br/>porta 8080]
    API -->|JDBC + Flyway| Banco[(PostgreSQL 17)]
    API -->|gRPC, prazo de 1 s| Pagamentos[Serviço Go de pagamento simulado<br/>gRPC 50051, saúde 8081]
    API -->|HTTPS| TMDB[API do TMDB]
```

- **API Java/Quarkus** (`api/`): concentra as regras do negócio, a autenticação JWT, a persistência e as migrações. É a única que acessa o banco.
- **Serviço Go** (`services/`): recebe o valor e o id de uma compra e responde aprovado ou recusado. Não acessa o banco e não guarda estado. A API chama esse serviço fora da transação que reserva o assento; se ele não responde em 1 segundo, a compra fica `PENDENTE` e a API continua funcionando.
- **PostgreSQL**: banco da aplicação. Localmente roda no Docker Compose; em produção é um PostgreSQL gerenciado no Neon.
- **TMDB**: fonte dos dados dos filmes importados pelos administradores.
- **Contratos gRPC** (`protos/`): o contrato Protobuf entre a API e o serviço Go, validado com `buf lint` no CI.

O detalhamento está em [docs/arquitetura.md](docs/arquitetura.md) e em [api/ARCHITECTURE.md](api/ARCHITECTURE.md).

## Executar localmente

O caminho abaixo usa só o Docker e leva cerca de 5 minutos na primeira vez (download das imagens e compilação); depois, menos de 1 minuto.

### Pré-requisitos

- [Git](https://git-scm.com/).
- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (ou Docker Engine com o plugin Compose v2), em execução.
- Opcional: um token de leitura da [API do TMDB](https://developer.themoviedb.org/docs/getting-started), só para importar filmes. O resto da API funciona sem ele.
- Opcional, para compilar e rodar os testes fora do Docker: [mise](https://mise.jdx.dev/), que instala Java 25, Go e buf nas versões do projeto.

### Passo a passo

1. Clone o repositório e entre na pasta:

   ```bash
   git clone https://github.com/matheus07h/BomFilme.git
   cd BomFilme
   ```

2. Crie o `.env` a partir do exemplo e, se tiver, preencha `TMDB_API_TOKEN` e o e-mail do administrador em `BOMFILME_ADMIN_EMAIL` (veja [Variáveis de ambiente](#variáveis-de-ambiente)):

   ```bash
   cp .env.example .env
   ```

3. Gere o par de chaves que assina os tokens JWT. As chaves ficam em `.chaves-jwt/`, fora do Git. Com o mise, `mise run gerar-chaves-jwt`; sem ele, no Bash (Linux, macOS ou Git Bash no Windows):

   ```bash
   docker run --rm -v "$PWD/.chaves-jwt:/out" eclipse-temurin:25-jre sh -c "[ -f /out/privada.pem ] || (openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out /out/privada.pem && openssl rsa -in /out/privada.pem -pubout -out /out/publica.pem && chmod 644 /out/privada.pem /out/publica.pem)"
   ```

   No PowerShell, troque `"$PWD/.chaves-jwt:/out"` por `"${PWD}\.chaves-jwt:/out"`. No Git Bash, rode antes `export MSYS_NO_PATHCONV=1`.

4. Suba o PostgreSQL, a API e o serviço Go (com o mise, `mise run up`):

   ```bash
   docker compose up --build -d --wait
   ```

5. Confira se a API está pronta:

   ```bash
   curl http://localhost:8080/q/health/ready
   ```

   A resposta esperada é `{"status": "UP", ...}` com a verificação do banco também `UP`.

Para encerrar, `docker compose down` (ou `mise run down`). Os dados ficam no volume `bomfilme-postgres`; `docker compose down -v` apaga esse volume.

### Primeiro administrador

As rotas de cadastro (redes, cinemas, salas, sessões, importação de filmes) exigem o papel `ADMIN`. Nenhuma rota promove usuários, então o primeiro administrador vem da configuração:

1. Cadastre o usuário pela API (exemplo em [Usar a API](#usar-a-api)).
2. Coloque o e-mail dele em `BOMFILME_ADMIN_EMAIL` no `.env`.
3. Reinicie a API com `docker compose up -d --wait`. Na subida, ela promove esse usuário a `ADMIN`.
4. Faça login de novo: o token novo já traz o papel `ADMIN`.

### Variáveis de ambiente

Todas são opcionais no ambiente local; os valores padrão estão em `.env.example` e no `docker-compose.yml`.

| Variável | Para que serve | Padrão local |
| --- | --- | --- |
| `BOMFILME_API_PORT` | Porta da API no computador | `8080` |
| `BOMFILME_DB_PORT` | Porta do PostgreSQL no computador | `5432` |
| `BOMFILME_DB_NAME`, `BOMFILME_DB_USER`, `BOMFILME_DB_PASSWORD` | Banco e credenciais do PostgreSQL local | `bomfilme` |
| `BOMFILME_DB_URL` | URL JDBC do banco; o Compose monta a do PostgreSQL local, em produção aponta para o Neon | gerada pelo Compose |
| `TMDB_API_TOKEN` | Token de leitura do TMDB, usado na importação de filmes | vazio |
| `BOMFILME_ADMIN_EMAIL` | E-mail do usuário promovido a administrador na subida da API | vazio |
| `BOMFILME_JWT_CHAVE_PRIVADA`, `BOMFILME_JWT_CHAVE_PUBLICA` | Caminho das chaves PEM dentro do contêiner | `/chaves-jwt/privada.pem` e `/chaves-jwt/publica.pem` |
| `BOMFILME_JWT_CHAVE_PRIVADA_PEM`, `BOMFILME_JWT_CHAVE_PUBLICA_PEM` | Conteúdo das chaves, usado no Render, onde não há o volume `.chaves-jwt/` | não usado localmente |
| `BOMFILME_PAGAMENTOS_HOST`, `BOMFILME_PAGAMENTOS_PORT` | Endereço gRPC do serviço Go | `pagamentos` e `50051` |
| `BOMFILME_PAGAMENTOS_CENARIO` | Resposta do serviço Go: `aprovacao`, `recusa`, `demora` (3 s, estoura o prazo) ou `falha`. Para trocar, mude o `.env` e rode `docker compose up -d --wait` | `aprovacao` |

### Compilar e rodar os testes

Os testes usam Testcontainers, então o Docker precisa estar em execução. Com o mise:

```bash
mise install
mise run build
mise run test
```

`mise run ci` executa lint, build e testes na mesma ordem do GitHub Actions. `mise run dev` sobe a API em modo de desenvolvimento do Quarkus, com recarga automática.

## Usar a API

A especificação OpenAPI é gerada a partir do código:

| Recurso | Local | Publicado |
| --- | --- | --- |
| Especificação OpenAPI | <http://localhost:8080/q/openapi> | <https://bomfilme-api.onrender.com/q/openapi> |
| Swagger UI | <http://localhost:8080/q/swagger-ui> | <https://bomfilme-api.onrender.com/q/swagger-ui> |

As rotas de leitura do catálogo são públicas. Comprar, consultar compras e avaliar exigem login. Cadastrar e alterar o catálogo exige o papel `ADMIN`. O token vai no cabeçalho `Authorization: Bearer <token>`.

Os exemplos abaixo foram executados no ambiente local. Os ids e datas mudam a cada execução: use os que a sua API devolver. No Windows, textos com acento no `-d` do `curl` podem chegar com a codificação errada; nesse caso, salve o JSON num arquivo e use `--data-binary @arquivo.json`.

### Cadastro e login

```bash
curl -X POST http://localhost:8080/auth/cadastro \
  -H 'Content-Type: application/json' \
  -d '{"nome":"Ana Souza","email":"ana@exemplo.com","senha":"senha-segura-123"}'
```

```json
HTTP 201
{"id":1,"nome":"Ana Souza","email":"ana@exemplo.com","papel":"USUARIO","criadoEm":"2026-11-30T23:30:05.333788Z"}
```

```bash
curl -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"ana@exemplo.com","senha":"senha-segura-123"}'
```

```json
HTTP 200
{"token":"eyJ0eXAiOiJKV1Qi...","tipo":"Bearer","expiraEm":"2026-12-01T00:32:30.417645281Z"}
```

Guarde o token para as próximas chamadas:

```bash
TOKEN=eyJ0eXAiOiJKV1Qi...
curl http://localhost:8080/auth/eu -H "Authorization: Bearer $TOKEN"
```

```json
HTTP 200
{"id":1,"nome":"Ana Souza","email":"ana@exemplo.com","papel":"USUARIO","criadoEm":"2026-11-30T23:30:05.333788Z"}
```

### Montar o catálogo (administrador)

Com o token de um administrador em `$ADMIN`, importe um filme do TMDB pelo id dele (603 é *Matrix*) e cadastre rede, cinema, sala, assentos e sessão:

```bash
curl -X POST http://localhost:8080/filmes/importar-completo/603 -H "Authorization: Bearer $ADMIN"
```

```json
HTTP 200
{"id":1,"titulo":"Matrix","tituloOriginal":"The Matrix","duracaoMinutos":136,"dataLancamento":"1999-03-31","notaMediaTmdb":8.265,"notaMediaSistema":null,"generos":["Ação","Ficção científica"],"diretores":["Lana Wachowski","Lilly Wachowski"], ...}
```

```bash
curl -X POST http://localhost:8080/redes -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{"nome":"Cine Natal"}'
# HTTP 201 {"id":1,"nome":"Cine Natal","criadoEm":"..."}

curl -X POST http://localhost:8080/cinemas -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{"redeId":1,"nome":"Cine Natal Midway","cidade":"Natal","uf":"RN"}'
# HTTP 201 {"id":1,"redeId":1,"nome":"Cine Natal Midway","cidade":"Natal","uf":"RN","criadoEm":"..."}

curl -X POST http://localhost:8080/salas -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{"cinemaId":1,"nome":"Sala 1"}'
# HTTP 201 {"id":1,"cinemaId":1,"nome":"Sala 1","criadoEm":"..."}

curl -X POST http://localhost:8080/salas/1/assentos -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{"fileira":"A","numero":1}'
# HTTP 201 {"id":1,"salaId":1,"fileira":"A","numero":1,"criadoEm":"..."}

curl -X POST http://localhost:8080/sessoes -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{"salaId":1,"filmeId":1,"inicio":"2026-12-20T19:00:00-03:00"}'
# HTTP 201 {"id":1,"salaId":1,"filmeId":1,"inicio":"2026-12-20T22:00:00Z","fim":"2026-12-21T00:16:00Z","criadoEm":"..."}
```

O fim da sessão é calculado pela duração do filme. O início precisa estar no futuro.

### Consultar filmes e assentos

```bash
curl http://localhost:8080/filmes/em-cartaz
```

```json
HTTP 200
{"itens":[{"id":1,"titulo":"Matrix","posterPath":"/lDqMDI3xpbB9UQRyeXfei0MXhqb.jpg","dataLancamento":"1999-03-31","notaMediaTmdb":8.265,"generos":["Ficção científica","Ação"]}],"pagina":0,"tamanho":20,"total":1,"totalPaginas":1}
```

```bash
curl http://localhost:8080/sessoes/1/assentos
```

```json
HTTP 200
[{"id":1,"fileira":"A","numero":1,"disponivel":true},{"id":2,"fileira":"A","numero":2,"disponivel":true}]
```

### Comprar um ingresso

```bash
curl -i -X POST http://localhost:8080/sessoes/1/compras -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"assentoId":1}'
```

```json
HTTP 201
Location: http://localhost:8080/compras/1
{"id":1,"sessaoId":1,"assentoId":1,"valorCentavos":2500,"status":"CONFIRMADA","criadoEm":"2026-11-30T23:30:49.572642Z","ingresso":{"codigo":"e968abce-8f96-4dc9-a0dc-141111b5a631","emitidoEm":"2026-11-30T23:30:49.803528Z"}}
```

O resultado depende do serviço de pagamentos, controlado por `BOMFILME_PAGAMENTOS_CENARIO`:

- aprovado: `201` com a compra `CONFIRMADA` e o ingresso;
- recusado: `201` com a compra `RECUSADA`, sem ingresso;
- sem resposta em 1 segundo ou fora do ar: `202` com a compra `PENDENTE` e o assento reservado. A compra é decidida depois e pode ser acompanhada em `GET /compras/{id}`.

Comprar de novo o mesmo assento na mesma sessão:

```json
HTTP 409
{"type":"urn:bomfilme:erro:conflito","title":"Conflito com o estado atual","status":409,"detail":"assento 1 já está ocupado nesta sessão"}
```

Cada usuário só vê as próprias compras. `GET /compras/1` com o token de outra pessoa devolve `404`.

### Avaliar um filme

```bash
curl http://localhost:8080/filmes/1/avaliacoes
```

```json
HTTP 200
{"media":null,"itens":[],"pagina":0,"tamanho":20,"total":0,"totalPaginas":0}
```

Só avalia quem tem ingresso de uma sessão do filme que já começou. Antes disso, `POST /filmes/1/avaliacoes` com `{"nota":5,"texto":"Um clássico da ficção científica."}` devolve:

```json
HTTP 422
{"type":"urn:bomfilme:erro:nao-processavel","title":"Entidade não processável","status":422,"detail":"só avalia o filme quem tem ingresso de uma sessão dele que já começou"}
```

Administradores podem editar (`PUT`) e remover (`DELETE`) avaliações em `/filmes/{id}/avaliacoes/{avaliacaoId}`.

### Erros

Os erros seguem o formato *problem details* da [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457), servidos como `application/problem+json`:

| Situação | Exemplo de resposta |
| --- | --- |
| Campos inválidos | `400` `{"type":"urn:bomfilme:erro:entrada-invalida","title":"Entrada inválida","status":400,"detail":"a requisição tem campos inválidos","violacoes":["email: o e-mail deve ser válido","nome: o nome é obrigatório","senha: a senha deve ter entre 8 e 72 caracteres"]}` |
| Sem token | `401` `{"type":"urn:bomfilme:erro:nao-autenticado","title":"Não autenticado","status":401,"detail":"é preciso se autenticar para acessar este recurso"}` |
| Usuário comum em rota de administrador | `403` `{"type":"urn:bomfilme:erro:proibido","title":"Acesso proibido","status":403,"detail":"o usuário não tem permissão para esta operação"}` |

O membro `type` identifica a classe do erro e é estável, então o cliente pode comparar com ele. O `detail` descreve a ocorrência e pode mudar de texto. O `violacoes` só aparece quando a falha vem da validação de entrada.

## Implantação

A API está publicada em <https://bomfilme-api.onrender.com>:

- **Plataforma:** Web Service gratuito no Render, criado pelo Blueprint [`render.yaml`](render.yaml) a partir do mesmo `Dockerfile.jvm` usado localmente.
- **Banco:** PostgreSQL gerenciado no plano gratuito do Neon. As migrações Flyway rodam na subida da API e também pela task `mise run migrar`.
- **Implantação contínua:** o Render implanta a `main` depois que o CI aprova o commit (`checksPass`). No `main`, o CI também publica as imagens `ghcr.io/matheus07h/bomfilme-api` e `ghcr.io/matheus07h/bomfilme-pagamentos`.
- **Segredos:** credenciais do banco, token do TMDB, chaves JWT e e-mail do administrador ficam no painel do Render, nunca no repositório.
- **Saúde:** o Render usa `/q/health/ready`, que também confere a conexão com o banco.
- **Fora do ar:** o serviço Go roda só no Docker Compose, porque as plataformas gratuitas não oferecem comunicação gRPC privada entre serviços. Sem ele, a API responde normalmente e as compras ficam `PENDENTE`.
- **Limite do plano gratuito:** o serviço é suspenso após 15 minutos sem tráfego e a primeira requisição seguinte demora cerca de um minuto.

O passo a passo da publicação e das evidências está em [docs/publicacao.md](docs/publicacao.md), e a justificativa das escolhas, na [ADR 0002](docs/decisoes/0002-implantacao-render-e-neon.md).

## Documentação

- [Proposta do produto](docs/proposta.md): visão, MVP, entidades e decisões de arquitetura.
- [Arquitetura do sistema](docs/arquitetura.md): serviços, responsabilidades, fluxo e infraestrutura local.
- [Arquitetura da API](api/ARCHITECTURE.md): as camadas em detalhe, as convenções de cada uma e o roteiro para adicionar um caso de uso.
- Registro de decisões ([docs/decisoes/](docs/decisoes/)), com contexto, decisão, alternativas e consequências:
  - [ADR 0001 — Microsserviço Go para simular pagamentos](docs/decisoes/0001-microsservico-go-para-pagamentos.md);
  - [ADR 0002 — Implantação da API no Render com banco gerenciado no Neon](docs/decisoes/0002-implantacao-render-e-neon.md).
- [Revisão de segurança](docs/seguranca.md): riscos OWASP, controles, evidências e verificações finais.
- [Publicação](docs/publicacao.md): infraestrutura, CI, banco gerenciado e verificações de saúde.
- [Backlog inicial](docs/backlog.md): histórias e tarefas organizadas por prioridade e sprint.
- [Uso de IA](docs/uso-de-ia.md): registro do uso de ferramentas de IA no projeto.
- [GitHub Project](https://github.com/users/matheus07h/projects/3): quadro com prioridades, estimativas, sprints e responsáveis.

| Diretório | Conteúdo |
| --- | --- |
| `api/` | Serviço principal Java/Quarkus |
| `services/` | Serviço Go de pagamento simulado |
| `protos/` | Contratos gRPC entre os serviços |
| `docs/` | Proposta, arquitetura, decisões, publicação, segurança e backlog |

## Equipe

| Integrante | Matrícula | GitHub | Responsabilidade principal |
| --- | --- | --- | --- |
| Fernando Simonetti Meira Pires de Araújo | 20240017897 | [@Nandosmpa](https://github.com/Nandosmpa) | Compras, usuários e testes; apoio à base Java na Sprint 0 |
| Gabriel Eugênio Vitalino da Silva | 20240061349 | [@geugenio](https://github.com/geugenio) | Microsserviço Go |
| Hugo José de Lima Nunes | 20240062319 | [@Hugojoseof](https://github.com/Hugojoseof) | Infraestrutura e processo |
| Matheus Henrique Ferreira da Silva | 20240009311 | [@matheus07h](https://github.com/matheus07h) | API Java/Quarkus |

Coorte B — apresentações online. Sem integração com outra disciplina.

## Referências da disciplina

- [Guia da Sprint 0](https://github.com/fmarquesfilho/web2-2026-2/blob/main/docs/SPRINT-0.md)
- [Guia da Sprint 2](https://github.com/fmarquesfilho/web2-2026-2/blob/main/docs/SPRINT-2.md)
- [Rúbricas](https://github.com/fmarquesfilho/web2-2026-2/blob/main/docs/RUBRICAS.md)

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).
