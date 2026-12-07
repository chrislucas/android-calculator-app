# 12 — Análise de funções — Tarefas

- [x] 1. `FunctionAnalyzer` (TDD) com truncamento (R1.1, R1.6).
- [x] 2. `ValueTableBuilder` (TDD) (R2).
- [x] 3. Persistência: `GraphDatabase` da feature, entidade, DAO, repositório, mapper, `graphDataModule` (Koin) em `AppModules` + testes; `KoinModulesVerificationTest` verde; preferências do gráfico no DataStore + testes (R3.1, R3.2).
- [x] 4. Fakes dos dois repositórios para os testes de ViewModel (sem UseCases: o ViewModel usa os repositórios direto).
- [x] 5. ViewModel: famílias `AnalysisEvent` e `TableEvent`; análise com `debounce(300)` + `mapLatest`; cartão do ponto; centralizar pelo item da lista; gravação com `debounce(500)`; restauração com prioridade do `SavedStateHandle`; limpar com confirmação + testes (R1.2, R1.4, R1.5, R3.3, R3.4).
- [x] 6. UI: marcadores com forma por tipo e animação de escala; cartão; lista de pontos; folha da tabela com início/passo editáveis; previews; strings en/pt-BR; tags e descrições (R1.3–R1.5, R2).
- [x] 7. Testes Robolectric + ponta a ponta do design.
- [ ] 8. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] Raízes, extremos e interseções dos exemplos do design corretos e marcados com forma por tipo (testes).
- [ ] Análise não roda durante o gesto (só após 300 ms parado) e descarta resultados obsoletos (teste com tempo virtual).
- [ ] Cartão do ponto e lista acessível funcionando; item da lista centraliza o viewport com animação.
- [ ] Tabela de valores com `x` exatos, limite de 200 linhas e validação do passo (teste).
- [ ] Funções, viewport, modo de ângulo e **Analisar** restaurados ao reabrir o app (ponta a ponta com armazenamento em arquivo temporário).
- [ ] Banco da feature (`graph.db`) com schema exportado; nenhuma classe de `feature.graph` importada por `core` (busca).
