# ADR 0001 — Microsserviço Go para simular pagamentos

## Status

Aceita.

## Contexto

O MVP do BomFilme precisa processar o pagamento de uma compra de ingresso sem
integrar um gateway real, já que a Sprint 2 avalia a arquitetura e a
concorrência do fluxo de compra, não uma integração financeira de verdade. O
fluxo de compra (`ServicoDeCompras`) já corre dentro de uma transação Java que
reserva o assento; a chamada de pagamento precisa acontecer fora dela, porque
uma dependência externa lenta ou indisponível não pode segurar uma transação
de banco aberta.

A disciplina pede um serviço com responsabilidade própria, justificada por
características do trabalho — não um segundo serviço por exigência formal.

## Decisão

Isolar a simulação de pagamento num serviço Go, exposto por gRPC, com
responsabilidade única: dado um valor e um identificador de compra, devolver
aprovado ou recusado, respeitando um cenário configurado (aprovação, recusa,
demora, falha). Ele não acessa o banco da aplicação, não confirma compras por
conta própria e não guarda estado entre chamadas.

A API Java chama esse serviço com um prazo (`deadline`) de 1 segundo, fora da
transação de reserva do assento. Qualquer falha de comunicação, timeout ou
resposta inesperada é convertida em `ErroDeDominio.ServicoExternoIndisponivel`
no adaptador. `ServicoDeCompras` trata esse erro, mantém a compra `PENDENTE` e
o endpoint responde HTTP 202 com a compra no corpo e `Location` para consultá-la.
A API continua respondendo mesmo com o serviço de pagamentos fora do ar; a
rotina de recuperação tenta decidir a compra depois.

Go foi escolhido por favorecer I/O concorrente leve (muitas chamadas gRPC
simultâneas, cada uma barata de manter) e por reforçar o limite de
responsabilidade: um binário pequeno e sem estado, que não compartilha
runtime nem dependências com a API Java.

## Alternativas consideradas

- **Simular o pagamento dentro da própria API Java**, como uma classe ou
  rota interna. Foi descartada porque não demonstra a integração entre
  serviços pedida pela disciplina, nem isola a falha de um componente externo
  do restante do fluxo de compra.
- **Usar um segundo serviço Java/Kotlin** para a simulação. Foi descartada
  porque não justifica uma linguagem diferente por características do
  trabalho — o objetivo da entrega é mostrar Go aplicado a um cenário em que
  ele se encaixa (I/O concorrente, processo leve), não reaproveitar a mesma
  stack.
- **Comunicação por HTTP/REST entre os serviços**, em vez de gRPC. Foi
  descartada porque a disciplina pede explicitamente um contrato Protobuf
  com stubs gerados e `buf lint` no CI, e porque gRPC dá um prazo
  (`deadline`) e um modelo de erro mais previsíveis para uma chamada
  síncrona e de baixa latência entre dois serviços no mesmo cluster.

## Consequências

- A API Java precisa tratar explicitamente a indisponibilidade do serviço Go
  (feito em `AdaptadorDePagamentosGrpc` e coberto pelos testes
  `PagamentosGrpcTimeoutTest` e `PagamentosGrpcFalhaTest`).
- O contrato gRPC em `protos/` passa a ser uma superfície versionada entre os
  dois serviços, exigindo `buf lint` verde no CI antes de qualquer mudança.
- A simulação de pagamento não serve para produção real: não há gateway, não
  há dados sensíveis de cartão, e os cenários são deterministas e
  configuráveis por variável de ambiente, só para fins de teste e
  demonstração.
- Subir o ambiente completo local (`docker compose up`) exige os dois
  serviços, o que aumenta o tempo de start-up em troca de testes de
  integração mais realistas.
