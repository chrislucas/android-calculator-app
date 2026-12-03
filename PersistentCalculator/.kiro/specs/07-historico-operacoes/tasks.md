# 07 — Histórico de operações — Tarefas

- [ ] 1. `RoomOperationRepository.deleteAll` limpa banco e fita + teste (R3.3). Sem UseCases: o ViewModel usa o repositório direto.
- [ ] 2. `HistorySectionMapper` (TDD, `ZoneId`/`TimeProvider` injetados) (R1.1).
- [ ] 3. Escopo de aplicação (`named(ScopeNames.APPLICATION)`) em `core.di`; `historyModule` (Koin) em `AppModules`; `HistoryViewModel` com exclusão pendente, desfazer, limpar, copiar, detalhe + `HistoryViewModelTest` (R2, R3, R4.2).
- [ ] 4. UI: `HistoryContent` (seções, itens com `key`/`contentType`, deslizar para excluir), `OperationDetailSheet`, `ClearHistoryDialog`, `EmptyHistory`; previews (vazio, conteúdo, detalhe aberto, diálogo); strings en/pt-BR; tags e descrições (R1, R2, R3).
- [ ] 5. Navegação: `historyDestination` no `AppNavHost`; botão da calculadora navega (remove o lambda vazio da 03) (R4.1).
- [ ] 6. `HistoryContentRobolectricTest` + ponta a ponta.
- [ ] 7. Verificação de desempenho com 5 000 operações no emulador (R5) ou `(não verificado: motivo)`.
- [ ] 8. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] Lista agrupada por dia (Hoje/Ontem/data), mais recente primeiro, reativa ao banco (testes).
- [ ] Detalhe mostra resultado completo, RPN, modo de ângulo e data/hora.
- [ ] Excluir com desfazer: nada sai do banco antes do Snackbar sumir; desfazer não toca no banco (teste); pendentes confirmados ao sair da tela.
- [ ] Limpar histórico pede confirmação e esvazia banco e fita (teste).
- [ ] Filhas de operação excluída continuam na lista como raízes.
- [ ] Calculadora → histórico → voltar preserva a expressão da calculadora (ponta a ponta).
- [ ] Rolagem com 5 000 itens verificada ou marcada `(não verificado: motivo)`.
