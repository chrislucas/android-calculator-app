# 07 — Histórico de operações — Tarefas

- [x] 1. `RoomOperationRepository.deleteAll` limpa banco e fita + teste (R3.3). Sem UseCases: o ViewModel usa o repositório direto.
- [x] 2. `HistorySectionMapper` (TDD, `ZoneId`/`TimeProvider` injetados) (R1.1).
- [x] 3. Escopo de aplicação (`named(ScopeNames.APPLICATION)`) em `core.di`; `historyModule` (Koin) em `AppModules`; `HistoryViewModel` com exclusão pendente, desfazer, limpar, copiar, detalhe + `HistoryViewModelTest` (R2, R3, R4.2).
- [x] 4. UI: `HistoryContent` (seções, itens com `key`/`contentType`, deslizar para excluir), `OperationDetailSheet`, `ClearHistoryDialog`, `EmptyHistory`; previews (vazio, conteúdo, detalhe aberto, diálogo); strings en/pt-BR; tags e descrições (R1, R2, R3).
- [x] 5. Navegação: `historyDestination` no `AppNavHost`; botão da calculadora navega (remove o lambda vazio da 03) (R4.1).
- [x] 6. `HistoryContentRobolectricTest` + ponta a ponta.
- [x] 7. Verificação de desempenho com 5 000 operações no emulador (R5) ou `(não verificado: motivo)`.
  - AVD `Pixel_Tablet_Google_Api` com GPU do host, 5 000 operações em 61 dias (1 583 continuações) gravadas por `sqlite3`, 40 flings para baixo e 20 para cima, `dumpsys gfxinfo`:

    | Build | Itens | Quadros | Jank | p50 / p90 / p99 |
    |---|---|---|---|---|
    | release (não *debuggable*) | 5 000 | 419 e 416 | 0,72% | 17–18 / 17–21 / 19–24 ms |
    | release | 30 | 417 | 0,48% | 19 / 20 / 24 ms |
    | debug | 5 000 | 404 | 2,97% | 17 / 22 / 73 ms |

  - Com 5 000 itens, a rolagem fica igual à de 30: a `LazyColumn` só compõe o que aparece. Sem Paging 3.
  - Com o renderizador por software padrão desse AVD (`swangle`), qualquer lista janka, inclusive a de 30 itens (p50 de 65 a 150 ms). Por isso as medições foram feitas com `-gpu host`.
  - Método, problemas encontrados e soluções, passo a passo: [`docs/desempenho-historico.md`](../../../docs/desempenho-historico.md).
  - O agrupamento por dia, única parte que cresce com o total, leva ~0,4 ms para 5 000 operações na JVM (`HistorySectionMapperPerformanceTest`, limite de 50 ms).
- [x] 8. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [x] Lista agrupada por dia (Hoje/Ontem/data), mais recente primeiro, reativa ao banco (testes).
- [x] Detalhe mostra resultado completo, RPN, modo de ângulo e data/hora.
- [x] Excluir com desfazer: nada sai do banco antes do Snackbar sumir; desfazer não toca no banco (teste); pendentes confirmados ao sair da tela.
- [x] Limpar histórico pede confirmação e esvazia banco e fita (teste).
- [x] Filhas de operação excluída continuam na lista como raízes.
- [x] Calculadora → histórico → voltar preserva a expressão da calculadora (ponta a ponta).
- [x] Rolagem com 5 000 itens verificada ou marcada `(não verificado: motivo)`.
