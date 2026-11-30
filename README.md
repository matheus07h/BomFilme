# BomFilme

[![CI](https://github.com/matheus07h/BomFilme/actions/workflows/ci.yml/badge.svg)](https://github.com/matheus07h/BomFilme/actions/workflows/ci.yml)

Projeto da disciplina DIM0547 — Desenvolvimento de Sistemas Web II, UFRN, período 2026.2.

API no ar: [bomfilme-api.onrender.com](https://bomfilme-api.onrender.com) (plano gratuito do Render; a primeira requisição após inatividade pode demorar cerca de um minuto).

O BomFilme reúne o planejamento de um sistema de ingressos e avaliações de filmes para espectadores e administradores de redes de cinema. O MVP inclui catálogo de filmes, sessões, assentos, compras com pagamento simulado e avaliações.

## Documentação

- [Proposta do produto](docs/proposta.md): visão, MVP, entidades e decisões de arquitetura.
- [Arquitetura do sistema](docs/arquitetura.md): serviços, responsabilidades, fluxo e infraestrutura local.
- [Arquitetura da API](api/ARCHITECTURE.md): as camadas em detalhe, as convenções de cada uma e o roteiro para adicionar um caso de uso.
- [Registro de decisões (ADRs)](docs/adr/): contexto, decisão, alternativas e consequências das escolhas de arquitetura e implantação.
- [Revisão de segurança](docs/seguranca.md): riscos OWASP, controles, evidências e verificações finais.
- [Publicação](docs/publicacao.md): infraestrutura, CI, banco gerenciado e verificações de saúde.
- [Backlog inicial](docs/backlog.md): histórias e tarefas organizadas por prioridade e sprint.
- [GitHub Project](https://github.com/users/matheus07h/projects/3): quadro com prioridades, estimativas, sprints e responsáveis.
- [Link para apresentação da Sprint 1](https://youtu.be/klJ6hjxVLYs?si=YuqccERRofqsbJz7): apresentação do que entregamos na Sprint, explicação sobre entidades, CRUD, Swagger, arquitetura e entre outros tópicos.

## Arquitetura

Definimos Java/Quarkus para o serviço principal e Go para o pagamento simulado. Java concentra as regras do negócio, a persistência, as compras e a exclusividade dos assentos. Os serviços se comunicam por gRPC. As decisões e os limites dos componentes estão detalhados em [docs/arquitetura.md](docs/arquitetura.md).

| Diretório | Responsabilidade |
| --- | --- |
| `api/` | Serviço principal Java/Quarkus |
| `services/` | Serviço Go de pagamento simulado |
| `protos/` | Contratos gRPC entre os serviços |
| `docs/` | Proposta, backlog e registro de IA |

## Equipe

| Integrante | Matrícula | GitHub | Responsabilidade principal |
| --- | --- | --- | --- |
| Fernando Simonetti Meira Pires de Araújo | 20240017897 | [@Nandosmpa](https://github.com/Nandosmpa) | Compras, usuários e testes; apoio à base Java na Sprint 0 |
| Gabriel Eugênio Vitalino da Silva | 20240061349 | [@geugenio](https://github.com/geugenio) | Microsserviço Go |
| Hugo José de Lima Nunes | 20240062319 | [@Hugojoseof](https://github.com/Hugojoseof) | Infraestrutura e processo |
| Matheus Henrique Ferreira da Silva | 20240009311 | [@matheus07h](https://github.com/matheus07h) | API Java/Quarkus |

Coorte B — apresentações online. Sem integração com outra disciplina.

## Execução local

Pré-requisitos: [mise](https://mise.jdx.dev/) e Docker Desktop.

```bash
mise install
mise run build
mise run test
```

Para construir as imagens e subir PostgreSQL, API e o serviço Go:

```bash
mise run up
```

A API fica disponível em `http://localhost:8080`. O serviço Go escuta gRPC na porta 50051 e disponibiliza saúde na porta 8081 dentro do Compose. Use `mise run down` para encerrar o ambiente. As portas e credenciais locais podem ser personalizadas copiando `.env.example` para `.env`.

A task `mise run ci` executa lint, build e testes, na mesma ordem usada pelo GitHub Actions.

## Referência da API

A especificação OpenAPI é gerada do código e fica acessível com o ambiente no ar:

| Recurso | Endereço |
| --- | --- |
| Especificação OpenAPI | <http://localhost:8080/q/openapi> |
| Swagger UI | <http://localhost:8080/q/swagger-ui> |

Os erros seguem o formato *problem details* da [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457), servidos como `application/problem+json`:

```json
{
  "type": "urn:bomfilme:erro:entrada-invalida",
  "title": "Entrada inválida",
  "status": 400,
  "detail": "a requisição tem campos inválidos",
  "violacoes": ["tamanho: tamanho deve ser menor ou igual a 100"]
}
```

O membro `type` identifica a classe do erro e é estável, então o cliente pode comparar com ele. O `detail` descreve a ocorrência e pode mudar de texto. O `violacoes` só aparece quando a falha vem da validação de entrada.

## Sprint 0

O escopo desta etapa é o planejamento e a base dos dois serviços compilando, com CI passando. As funcionalidades do MVP pertencem às próximas sprints.

- Finalizamos a proposta e organizamos o backlog inicial.
- Configuramos e validamos as bases Java e Go, o Docker Compose e as tasks de build, testes, lint, ambiente local e CI.
- Mantemos o pipeline do GitHub Actions passando para os dois serviços.
- Publicamos as histórias no [GitHub Project](https://github.com/users/matheus07h/projects/3), com prioridades, sprints, responsáveis e três estimativas iniciais.

## Referências da disciplina

- [Guia da Sprint 0](https://github.com/fmarquesfilho/web2-2026-2/blob/main/docs/SPRINT-0.md)
- [Rúbricas](https://github.com/fmarquesfilho/web2-2026-2/blob/main/docs/RUBRICAS.md)
