# Revisão de segurança — issue #14

Esta revisão usa o [OWASP Top 10:2025](https://top10.owasp.org/) como roteiro de riscos, não como certificação. O escopo é a API Java, o serviço Go de pagamento simulado, o banco e a publicação descrita no PR #30. As evidências são testes automatizados e configuração versionada; a implantação precisa ser conferida novamente após o merge dos PRs.

| Risco | Tratamento e evidência | Limite ou verificação pendente |
| --- | --- | --- |
| A01 — Controle de acesso quebrado | Rotas que alteram catálogo exigem `ADMIN`; compra e consulta de compra exigem login e verificam o titular. `PermissoesTest`, `AutenticacaoTest` e `RotasDeEscritaTest` exercitam recusas `401`/`403`, acesso permitido e rotas novas sem decisão explícita. | Repetir os cenários com tokens reais no ambiente publicado após integrar #30. |
| A02 — Configuração incorreta | Segredos ficam fora do Git; imagem da API roda como usuário sem privilégios; Compose usa sistema de arquivos somente leitura. Adicionamos `X-Content-Type-Options: nosniff` e `Cache-Control: no-store` nas respostas de login e `/auth/eu`, verificados em `AutenticacaoTest`. | Conferir segredos e cabeçalhos no Render após o deploy da versão final. |
| A03 — Cadeia de suprimentos | CI executa lint, build e testes de Java, Go e contratos; as imagens são construídas a partir dos Dockerfiles versionados e o PR #30 publica no GHCR após push na `main`. | O pipeline não faz análise automática de vulnerabilidades de dependências nem fixa GitHub Actions por SHA. É uma melhoria futura, não evidência de ausência de vulnerabilidades. |
| A04 — Falhas criptográficas | Senhas são hash bcrypt com sal e limite de 72 bytes; JWT usa assinatura RS256, chave privada fora do Git e validade de uma hora. O PR #30 configura SSL na conexão com Neon e HTTPS público no Render. `AutenticacaoTest` verifica hash, limites de senha e token. | Conferir TLS e a carga das chaves no ambiente final. Rotação e revogação antecipada de JWT ainda não são automatizadas. |
| A05 — Injeção | Consultas HQL/SQL usam parâmetros para os valores externos; entradas HTTP têm Bean Validation. Os testes de recursos exercitam valores inválidos e erros em problem details. | Revisar novos repositórios e consultas quando forem adicionados. |
| A06 — Projeto inseguro | Reserva de assento tem restrição única no banco e testes de concorrência; pagamento que falha ou expira não confirma ingresso automaticamente. | O pagamento é simulado e o serviço Go não é publicado nesta implantação gratuita. |
| A07 — Falhas de autenticação | Credenciais erradas e e-mail inexistente recebem a mesma resposta; o caso de e-mail inexistente também executa bcrypt para reduzir diferença de tempo. JWT inválido ou expirado recebe `401`. `AutenticacaoTest` cobre os fluxos. | Não há limite de tentativas de login. Antes de uso com tráfego não controlado, aplicar limitação compartilhada entre instâncias ou proteção equivalente na borda. |
| A08 — Integridade de software e dados | Flyway versiona migrações; o banco impõe unicidade e vínculos; CI valida o código antes da publicação de imagens. | Confirmar a saída das migrações no Neon e a publicação das imagens após o merge de #30. |
| A09 — Logs e alertas | O PR #30 configura logs JSON em stdout e health checks para API e Go; erros de persistência são registrados no servidor sem retornar stack trace ao cliente. O log da promoção administrativa não inclui o e-mail configurado. | Não existe alerta automático para falhas de login ou indisponibilidade. Acompanhar os logs e checks no Render; definir alerta se o serviço passar a ter operação contínua. |
| A10 — Condições excepcionais | Mapeadores retornam códigos e problem details estáveis; indisponibilidade do pagamento preserva a compra pendente para recuperação. Testes de timeout, recusa e falha do Go cobrem esses caminhos. | Confirmar que a compra fica pendente na API publicada sem Go e evitar expor detalhes internos em novos mapeadores. |

## Verificação para encerrar a #14

- [ ] Integrar #30 e confirmar na `main` lint, build, testes e publicação das duas imagens.
- [ ] Integrar o PR de documentação #39 após a revisão da equipe.
- [ ] No deploy final, conferir `/q/health/ready`, `/q/openapi`, login, `/auth/eu`, `401` sem token, `403` para usuário comum em rota administrativa e `404` para compra de outro titular. Não registrar senhas nem tokens nas evidências.
- [ ] Registrar a decisão da equipe sobre limitação de tentativas de login e alertas, conforme o uso previsto para a API pública.
