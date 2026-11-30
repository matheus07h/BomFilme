# Arquitetura do BomFilme

Este documento registra a arquitetura definida na Sprint 0. Ele separa o que já funciona na base do projeto das integrações previstas para as próximas sprints.

## Visão geral

```mermaid
flowchart LR
    Cliente[Cliente web] -->|HTTP/JSON| API[API Java / Quarkus]
    API -->|JDBC| Banco[(PostgreSQL)]
    API -.->|gRPC — Sprint 2| Pagamentos[Serviço Go de pagamento simulado]
```

A API Java é o serviço principal e a única responsável por persistir dados do domínio. O serviço Go terá uma responsabilidade isolada: simular o processamento de pagamentos. Ele não acessará diretamente o banco da aplicação e não confirmará compras por conta própria.

## Responsabilidades

| Componente | Responsabilidades |
| --- | --- |
| API Java/Quarkus | Regras do negócio, API REST, autenticação, catálogo, sessões, assentos, compras, ingressos, avaliações, persistência e migrações |
| PostgreSQL | Dados do domínio e garantia de restrições, incluindo a exclusividade de assentos por sessão |
| Serviço Go | Cenários reproduzíveis de aprovação, recusa, demora e falha de pagamento simulado |
| Contratos em `protos/` | Mensagens e operações gRPC versionadas entre Java e Go, a partir da Sprint 2 |

## Camadas da API Java

A API é organizada em **um módulo Maven por camada**, com a seta de dependência apontando só para dentro. As convenções de cada camada e o roteiro para adicionar um caso de uso estão em [`api/ARCHITECTURE.md`](../api/ARCHITECTURE.md).

```mermaid
flowchart LR
    subgraph adaptadores
        HTTP[adaptadores/http]
        Banco[adaptadores/banco]
        TMDB[adaptadores/tmdb]
    end
    HTTP --> Aplicacao[aplicacao]
    Aplicacao --> Dominio[dominio]
    Banco --> Dominio
    TMDB --> Dominio
```

A direção da dependência é garantida pelo build, não por convenção: o módulo `dominio`
não declara dependência nenhuma, então um `import jakarta.persistence` ali não compila.
O que o Maven não cobre é a regra *entre pacotes* dentro de `adaptadores` — que `http`
não fale com `banco`, por exemplo — e isso fica no teste de arquitetura.

Essa escolha custa um pouco de cerimônia no build e paga em duas coisas: o núcleo do
negócio sobrevive a uma troca de framework, e a regra não depende de ninguém lembrar
dela.

## Fluxo de compra

Implementado em `ServicoDeCompras` (issue #8) e exposto em `POST /sessoes/{id}/compras`, com `assentoId` no corpo:

1. A venda fecha no início da sessão. Depois dele, a compra é recusada com `422` antes de reservar qualquer coisa.
2. A API cria a compra `PENDENTE` e reserva o assento (estado `RESERVADO` em `assento_ocupado`, da issue #7) na mesma transação. A unicidade de (sessão, assento) no banco recusa uma segunda reserva do mesmo assento.
3. A API chama o serviço Go com prazo de 1 segundo, fora de qualquer transação.
4. Uma aprovação muda a compra para `CONFIRMADA`, confirma a reserva e emite o ingresso, na mesma transação. A troca de status é condicional, então uma compra nunca recebe dois ingressos.
5. Uma recusa muda a compra para `RECUSADA`, libera a reserva e não emite ingresso.
6. Timeout ou falha de comunicação deixam a compra `PENDENTE`, com a reserva em `RESERVADO` e sem ingresso. Sem resposta não sabemos se houve cobrança, então a compra não é confirmada nem liberada na hora.
7. Uma compra pendente há mais de 10 minutos é recuperada. Se a sessão já começou, a compra vira `EXPIRADA` e o assento é liberado, sem nova tentativa de pagamento. Senão, a API pede o pagamento de novo ao serviço Go. Aprovação confirma e emite o ingresso; recusa libera o assento; sem resposta outra vez, a compra vira `EXPIRADA` e o assento é liberado. Assim nenhum assento fica preso sem prazo, e nenhuma compra é confirmada sem aprovação.

A rota responde `201` quando o pagamento foi decidido (`CONFIRMADA` com o ingresso, ou `RECUSADA` sem ingresso) e `202` quando a compra ficou `PENDENTE`. Nos dois casos, o cabeçalho `Location` aponta para `GET /compras/{id}`, onde o cliente acompanha a compra.

A recuperação roda a cada minuto, numa tarefa agendada do Quarkus (`RecuperacaoDeComprasPendentes`). O prazo e o intervalo ficam em `bomfilme.compras.prazo-pendente` e `bomfilme.compras.recuperacao.intervalo`. Se duas instâncias da API recuperarem a mesma compra ao mesmo tempo, a troca de status condicional deixa só uma decidir.

Os testes em `api/adaptadores/src/test/java/br/ufrn/bomfilme/compras/` sobem o serviço Go em cada cenário (aprovação, recusa, demora e falha) e verificam, pelo caso de uso e pela rota HTTP, a compra, o ingresso e a reserva gravados no banco, inclusive depois da recuperação.

## Autenticação

Implementada em `ServicoDeAutenticacao` (issue #15). O usuário se cadastra e faz login com e-mail e senha, e a API devolve um JWT assinado com RS256 que vale 1 hora. A senha é guardada só como hash bcrypt. O token leva o id do usuário, o e-mail e o papel (`USUARIO` ou `ADMIN`).

As consultas são abertas; a compra exige login e guarda o usuário que comprou, e só ele consulta a compra e o ingresso. Toda alteração do catálogo (redes, cinemas, salas, assentos, sessões e filmes) é restrita a `ADMIN` (issue #17). O primeiro administrador é promovido na subida da API pela variável `BOMFILME_ADMIN_EMAIL`. Um token ausente, inválido ou expirado recebe `401`, e um papel sem permissão recebe `403`, ambos em problem details como os outros erros da API.

O hash e o token ficam atrás de portas do domínio (`CifradorDeSenhas` e `EmissorDeTokens`), implementadas no pacote `adaptadores.seguranca`. O caso de uso não conhece bcrypt nem JWT.

## Infraestrutura local

O `mise.toml` fixa Java 25 e Go 1.27.1 e fornece uma interface única para build, testes, lint, execução e CI. O `docker-compose.yml` cria uma rede isolada automaticamente e sobe PostgreSQL, API e a imagem do serviço Go. A API aguarda o banco ficar saudável; o serviço Go aguarda a API aceitar conexões.

As imagens usam build multiestágio. Maven e o compilador Go ficam apenas nos estágios de compilação. Os processos finais executam com usuários sem privilégios, sistema de arquivos somente leitura e permissão impedida de obter novos privilégios. Portas e credenciais locais podem ser alteradas pelas variáveis documentadas em `.env.example`; os valores padrão servem apenas ao desenvolvimento local. As chaves que assinam os tokens ficam em `.chaves-jwt/`, fora do Git, e são geradas por `mise run up` na primeira vez.

## Verificações automatizadas

O comando `mise run ci` executa, em ordem:

1. validação Maven e `go vet`;
2. build Java e Go;
3. testes Java e Go.

O workflow `.github/workflows/ci.yml` executa esse mesmo comando em todo push e pull request. Assim, a verificação local e a verificação do GitHub usam as mesmas versões e tarefas.

## Evolução planejada

- Sprint 1: o serviço de CRUD, com as camadas separadas, migrações, validação, *problem details* e OpenAPI.
- Sprint 2, que é a entrega final (ajuste de 03/10 na disciplina, que substituiu a Sprint 3 e o bloco final): contratos em `protos/`, servidor gRPC em Go, testes de pagamento e concorrência, publicação com banco gerenciado, e a suíte de testes unitários, de integração e de arquitetura verde local e no CI.
