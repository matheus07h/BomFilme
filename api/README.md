# BomFilme - serviço principal (Java/Quarkus)

| Item      | Valor         |
| --------- | ------------- |
| Java      | 25            |
| Quarkus   | 3.28.2        |
| Banco     | PostgreSQL 17 |
| Migrações | Flyway        |
| Testes    | JUnit 5       |

Um módulo Maven por camada: `dominio`, `aplicacao` e `adaptadores`. As convenções de
cada uma e o roteiro para adicionar um caso de uso estão em
[ARCHITECTURE.md](ARCHITECTURE.md).

## Pré-requisitos

- JDK 25
- Docker Desktop **em execução** - os testes e o modo `dev` sobem um PostgreSQL em container

## Comandos

Da raiz do monorepo:

```bash
mise run build   # compila os três módulos
mise run test    # sobe o PostgreSQL, aplica as migrações e roda os testes
mise run dev     # modo de desenvolvimento em http://localhost:8080, com Live Coding
```

Direto pelo Maven, de `BomFilme/api`:

```bash
./mvnw package -DskipTests   # compila os três módulos
./mvnw verify                # sobe o PostgreSQL, aplica as migrações e roda os testes
```

O modo de desenvolvimento precisa de dois passos. `api/` é um agregador e o plugin do
Quarkus vive no módulo `adaptadores`, então `./mvnw quarkus:dev` aqui falha com
"No plugin found for prefix 'quarkus'":

```bash
# publica dominio e aplicacao no repositório local
./mvnw install -DskipTests -Dquarkus.build.skip=true
cd adaptadores && ../mvnw quarkus:dev
```

`mise run dev` encapsula esses dois passos.

## Endpoints

| Método   | Rota            | Descrição                                                   | Sucesso |
| -------- | --------------- | ----------------------------------------------------------- | ------- |
| `GET`    | `/redes`        | Lista as redes com paginação e filtro opcional por nome     | `200`   |
| `POST`   | `/redes` 🛡️        | Cria uma rede                                               | `201`   |
| `GET`    | `/redes/{id}`   | Consulta uma rede                                           | `200`   |
| `PUT`    | `/redes/{id}` 🛡️   | Substitui os dados de uma rede                              | `200`   |
| `DELETE` | `/redes/{id}` 🛡️   | Remove uma rede sem cinemas                                 | `204`   |
| `GET`    | `/cinemas`      | Lista os cinemas com paginação e filtros opcionais          | `200`   |
| `POST`   | `/cinemas` 🛡️      | Cria um cinema                                              | `201`   |
| `GET`    | `/cinemas/{id}` | Consulta um cinema                                          | `200`   |
| `PUT`    | `/cinemas/{id}` 🛡️ | Substitui os dados de um cinema, inclusive a rede           | `200`   |
| `DELETE` | `/cinemas/{id}` 🛡️ | Remove um cinema sem salas                                  | `204`   |
| `GET`    | `/salas`        | Lista as salas com paginação e filtros opcionais            | `200`   |
| `POST`   | `/salas` 🛡️        | Cria uma sala num cinema                                    | `201`   |
| `GET`    | `/salas/{id}`   | Consulta uma sala                                           | `200`   |
| `PUT`    | `/salas/{id}` 🛡️   | Substitui os dados de uma sala, inclusive o cinema          | `200`   |
| `DELETE` | `/salas/{id}` 🛡️   | Remove uma sala sem assentos nem sessões                    | `204`   |
| `GET`    | `/salas/{salaId}/assentos`      | Lista os assentos da sala, com paginação e filtro por fileira | `200` |
| `POST`   | `/salas/{salaId}/assentos` 🛡️      | Cria um assento na sala                     | `201`   |
| `GET`    | `/salas/{salaId}/assentos/{id}` | Consulta um assento da sala                 | `200`   |
| `PUT`    | `/salas/{salaId}/assentos/{id}` 🛡️ | Substitui a fileira e o número do assento   | `200`   |
| `DELETE` | `/salas/{salaId}/assentos/{id}` 🛡️ | Remove um assento nunca ocupado em sessão   | `204`   |
| `GET`    | `/sessoes`      | Lista as sessões com paginação e filtros opcionais          | `200`   |
| `POST`   | `/sessoes` 🛡️      | Programa uma sessão de um filme numa sala                   | `201`   |
| `GET`    | `/sessoes/{id}` | Consulta uma sessão                                         | `200`   |
| `PUT`    | `/sessoes/{id}` 🛡️ | Substitui a sala, o filme ou o início de uma sessão         | `200`   |
| `DELETE` | `/sessoes/{id}` 🛡️ | Remove uma sessão sem assentos ocupados                     | `204`   |
| `GET`    | `/sessoes/{id}/assentos` | Lista os assentos da sala com a disponibilidade na sessão | `200` |
| `POST`   | `/sessoes/{id}/assentos/{assentoId}` 🛡️ | Ocupa um assento sem compra          | `201`   |
| `POST`   | `/sessoes/{id}/compras` 🔒 | Compra um assento da sessão (`assentoId` no corpo) | `201`/`202` |
| `GET`    | `/compras/{id}` 🔒 | Consulta uma compra e o ingresso dela (só o titular)      | `200`   |
| `POST`   | `/auth/cadastro` | Cadastra um usuário (`nome`, `email`, `senha`)             | `201`   |
| `POST`   | `/auth/login`   | Autentica com e-mail e senha e devolve o token              | `200`   |
| `GET`    | `/auth/eu` 🔒   | Mostra o usuário dono do token                              | `200`   |

`POST` responde com o cabeçalho `Location` apontando para o recurso criado. `PUT` recebe o mesmo corpo do `POST` e é idempotente.

### Autenticação

As rotas com 🔒 exigem login, e as com 🛡️ exigem o papel `ADMIN`. O fluxo é:

1. `POST /auth/cadastro` com `{"nome", "email", "senha"}`. A senha tem de 8 a 72 caracteres e é guardada só como hash bcrypt. O e-mail é guardado em minúsculas e é único.
2. `POST /auth/login` com `{"email", "senha"}` devolve `{"token", "tipo": "Bearer", "expiraEm"}`. O token vale 1 hora (`bomfilme.auth.validade-token`).
3. Nas rotas protegidas, mande o cabeçalho `Authorization: Bearer <token>`.

Sem token, com token inválido ou expirado, ou com e-mail ou senha errados, a resposta é `401` em problem details, com `type` `urn:bomfilme:erro:nao-autenticado`. A mensagem é a mesma para e-mail desconhecido e para senha errada, para não revelar quem está cadastrado.

### Permissões

| Papel | Pode |
| --- | --- |
| sem login | consultar o catálogo e a programação, cadastrar-se e fazer login |
| `USUARIO` | o mesmo, mais comprar ingresso e consultar as próprias compras |
| `ADMIN` | o mesmo, mais gerenciar o catálogo: redes, cinemas, salas, assentos, sessões e filmes (importar, sincronizar e excluir) |

Sem login, uma rota 🔒 ou 🛡️ responde `401`; um `USUARIO` numa rota 🛡️ recebe `403`. A compra fica no nome de quem comprou: só o titular consulta `GET /compras/{id}`, e a compra de outra pessoa responde `404`, como se não existisse.

Todo cadastro nasce `USUARIO`. O primeiro administrador é promovido quando a API sobe: cadastre o usuário pela API, ponha o e-mail dele em `BOMFILME_ADMIN_EMAIL` e reinicie. O papel vai no token, então vale a partir do próximo login.

Toda rota que altera dados tem de declarar quem pode chamá-la (`@RolesAllowed`, `@Authenticated` ou `@PermitAll`); `RotasDeEscritaTest` falha se uma rota nova ficar sem essa decisão.

A senha tem no máximo 72 **bytes** em UTF-8, o limite do bcrypt: uma letra acentuada conta como 2.

O token é um JWT assinado com RS256. Em dev e nos testes, o Quarkus gera as chaves sozinho a cada subida. Em produção, as chaves vêm de arquivos PEM indicados por `BOMFILME_JWT_CHAVE_PRIVADA` e `BOMFILME_JWT_CHAVE_PUBLICA`. No `docker-compose`, `mise run up` gera esse par em `.chaves-jwt/` na primeira vez (ou rode `mise run gerar-chaves-jwt`); a pasta fica fora do Git.

### Política de edição de avaliações

Apenas contas com o papel `ADMIN` podem editar uma avaliação. O
`PUT /filmes/{id}/avaliacoes/{avaliacaoId}` recebe o campo `texto` e substitui
o texto da avaliação. A nota, o autor e a data de publicação são preservados.

A consulta pública mostra o texto atualizado com o nome do autor original, sem
indicação de que houve edição pela moderação. A substituição é feita sem guardar
versões anteriores, a data da edição ou a identidade de quem editou.

## Respostas de erro

Os corpos de `POST` e `PUT` e os parâmetros de consulta são validados com Hibernate Validator antes de chegar ao banco.

| Status | Quando acontece |
| ------ | --------------- |
| `400`  | Corpo ausente, campo obrigatório em branco, texto acima de 120 caracteres, `redeId` ausente ou não positivo, UF diferente de duas letras ou parâmetro de paginação fora dos limites |
| `404`  | Rede ou cinema inexistente, inclusive `redeId` inexistente ao criar ou atualizar um cinema; o corpo traz `{"mensagem": "..."}` |
| `409`  | Nome de rede repetido ou nome de cinema repetido dentro da mesma rede; remoção de rede que ainda tem cinemas; remoção de cinema que ainda tem salas; o corpo traz `{"mensagem": "..."}` |

Salas, assentos e sessões seguem as mesmas regras, com estes casos próprios:

| Status | Quando acontece |
| ------ | --------------- |
| `400`  | Nome de sala em branco ou acima de 60 caracteres; fileira diferente de uma ou duas letras; número de assento fora de `1` a `999`; sessão sem `salaId`, `filmeId` ou `inicio`, ou com `inicio` no passado |
| `404`  | Sala, assento, sessão, cinema ou filme inexistente; assento consultado por uma sala que não é a dele |
| `409`  | Nome de sala repetido no cinema; fileira e número repetidos na sala; sessão que se sobrepõe a outra da mesma sala; remoção de sala com assentos ou sessões, de assento já ocupado e de sessão com assentos ocupados |
| `422`  | Sessão de um filme sem duração cadastrada, pois o fim da sessão não pode ser calculado |

A unicidade é garantida pelas restrições da migração `V1`, e `ViolacoesDoBanco`, no adaptador de banco, converte a violação (SQLSTATE `23505`) em conflito de domínio, que o adaptador HTTP responde como `409`. Assim, duas requisições simultâneas com o mesmo nome também resultam em uma criação e um conflito. A UF é gravada em maiúsculas e os espaços nas bordas dos textos são removidos.

A especificação OpenAPI fica em `/q/openapi` e o Swagger UI em `/q/swagger-ui`.

### Remoção e vínculos

Uma rede só é removida quando não tem cinemas, e um cinema só é removido quando não tem salas. A API verifica o vínculo antes de remover e responde `409` com uma mensagem específica. As chaves estrangeiras do banco continuam como garantia final: se um vínculo surgir entre a verificação e a remoção, a violação (SQLSTATE `23503`) também vira `409`. Para remover uma rede, remova antes os cinemas dela.

O mesmo vale para a programação: uma sala só é removida sem assentos e sem sessões, um assento só é removido se nunca foi ocupado, e uma sessão só é removida sem assentos ocupados.

### Reserva de assentos durante o pagamento

`ServicoDeSessoes.reservarAssento(sessaoId, assentoId)` devolve um identificador de reserva.
Enquanto ela estiver pendente, o assento aparece indisponível e outra tentativa de reserva
recebe conflito. Uma reserva confirmada não pode ser liberada; uma reserva liberada não pode
ser confirmada.

A compra (`ServicoDeCompras`) usa essa mesma reserva pelas portas `RepositorioDeAssentos.reservar`,
`confirmarReserva` e `liberarReserva`, chamadas de dentro do repositório de compras para que a
compra e a reserva mudem na mesma transação: a aprovação confirma a reserva e a recusa a libera.
No timeout e na falha, a reserva continua `RESERVADO` junto com a compra pendente, até a
recuperação decidir a compra depois de 10 minutos: confirmada, recusada ou expirada. Nos dois
últimos casos, a reserva é liberada.

A migração `V7` guarda o estado e o identificador na tabela `assento_ocupado`. A restrição
única de `(sessao_id, assento_id)` já existente protege tanto a reserva quanto a ocupação
confirmada, inclusive entre várias instâncias da API. O endpoint atual de ocupação direta
continua representando uma ocupação confirmada; o fluxo de compra da issue #8 usa a
reserva e só confirma depois da resposta do pagamento.

### Conflito de horários

A sessão recebe `salaId`, `filmeId` e `inicio` (ISO 8601 com fuso, por exemplo `2026-11-20T19:00:00-03:00`). O `fim` é calculado pela duração do filme e devolvido na resposta. Duas sessões da mesma sala não podem ocupar o mesmo intervalo `[inicio, fim)`: uma sessão pode começar exatamente quando a anterior termina.

A API confere o conflito antes de gravar e responde `409` com uma mensagem específica. A migração `V6` cria a restrição de exclusão `sessao_sem_sobreposicao_na_sala` (extensão `btree_gist`), que garante a regra também para requisições simultâneas; a violação (SQLSTATE `23P01`) também vira `409`. Ao editar uma sessão, ela não conflita consigo mesma.

### Listagens

Todas as listagens paginam no banco (`LIMIT`/`OFFSET`) com ordenação estável: redes, cinemas e salas por `id`; assentos por fileira e número; sessões por início e `id`.

Toda listagem devolve o mesmo envelope, com o total para o cliente saber quantas páginas existem:

```json
{
  "itens": [],
  "pagina": 0,
  "tamanho": 20,
  "total": 0,
  "totalPaginas": 0
}
```

Uma página além do fim devolve `itens` vazio sem perder o `total`. O `total` vem de um `count` separado, não do tamanho da lista carregada.

Parâmetros comuns:

| Parâmetro | Padrão | Regra |
| --- | --- | --- |
| `pagina` | `0` | Índice da página, começando em zero |
| `tamanho` | `20` | Quantidade de itens por página, entre `1` e `100` |

Filtros de `GET /redes`:

| Parâmetro | Regra |
| --- | --- |
| `nome` | Busca parcial, sem diferenciar maiúsculas de minúsculas; até 120 caracteres |

Filtros de `GET /cinemas`, combináveis entre si:

| Parâmetro | Regra |
| --- | --- |
| `redeId` | Retorna apenas os cinemas da rede informada; deve ser positivo |
| `nome` | Busca parcial, sem diferenciar maiúsculas de minúsculas; até 120 caracteres |
| `cidade` | Busca parcial, sem diferenciar maiúsculas de minúsculas; até 120 caracteres |
| `uf` | Igualdade exata, sem diferenciar maiúsculas de minúsculas; duas letras |

Filtros de `GET /salas`, combináveis entre si:

| Parâmetro | Regra |
| --- | --- |
| `cinemaId` | Retorna apenas as salas do cinema informado; deve ser positivo |
| `nome` | Busca parcial, sem diferenciar maiúsculas de minúsculas; até 60 caracteres |

Filtro de `GET /salas/{salaId}/assentos`:

| Parâmetro | Regra |
| --- | --- |
| `fileira` | Igualdade exata, sem diferenciar maiúsculas de minúsculas; uma ou duas letras |

Filtros de `GET /sessoes`, combináveis entre si e todos positivos:

| Parâmetro | Regra |
| --- | --- |
| `cinemaId` | Retorna apenas as sessões das salas do cinema informado |
| `salaId` | Retorna apenas as sessões da sala informada |
| `filmeId` | Retorna apenas as sessões do filme informado |

Parâmetros fora dessas regras retornam `400`.
