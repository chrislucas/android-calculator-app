# 15 — Benchmarks e diagnóstico de desempenho — Tarefas

As tasks 1 a 12 rodam sem o aparelho de referência: o emulador serve no modo de verificação. As tasks 13 e 14 **exigem o aparelho físico** (R6.1). Sem ele, pare depois da 12 e consulte o autor.

- [ ] 1. Catálogo, plugins `androidx.benchmark` e `androidx.baselineprofile`, convention plugins `persistentcalculator.benchmark.micro` e `persistentcalculator.benchmark.macro`, e os módulos `:benchmark:micro` e `:benchmark:macro` **vazios** (um teste trivial em cada). `assembleDebug`, `:app:assembleBenchmarkRelease` e a compilação dos dois módulos ficam verdes com o AGP 9.5.3. Na CI e no pre-push, os módulos de benchmark e o `benchmarkRelease` passam a ser compilados (R1).
- [ ] 2. Instrumentação do app:
  - `PerfTrace` e as seções do design §4.2, conferindo a API do `androidx.tracing` 2.0;
  - `testTagsAsResourceId`;
  - `ReportDrawnWhen`;
  - `src/benchmark/` com o `BenchmarkSeedReceiver` e os cenários do §4.3, com testes Robolectric que confirmam o conteúdo de cada cenário;
  - prova de que o `release` não contém nada de `benchmark` (`apkanalyzer dex packages`).

  Os 925 testes continuam verdes (R2).
- [ ] 3. MB-E: `ExpressionCorpus` e `ExpressionEngineBenchmark` (E-1 a E-6) (R3.1).
- [ ] 4. MB-S: `PlotFixtures` (margem igual ao `GraphPlots`), `FunctionSamplerBenchmark` (S-1 a S-4) e passada de contagem de avaliações, conferida com o doc 03 §3.9 (R3.2).
- [ ] 5. MB-A: `FunctionAnalyzerBenchmark` (A-1 a A-4) e `AxisTicksBenchmark` (A-5) (R3.3).
- [ ] 6. MB-D: `OperationDaoBenchmark` (D-1 a D-6) com banco em arquivo e em memória, e fixtures de 1 000 e 10 000 operações (R3.4).
- [ ] 7. Macro, base comum:
  - `Selectors` (por `SemanticsTags`) e `Seeder` (broadcast e `pm clear`);
  - teste que compara o `PerfTrace` do macro com o do app;
  - `StartupBenchmark` (MC-1);
  - `--dry-run` no emulador provando que a semente, os seletores e as seções funcionam, inclusive a seção assíncrona (risco do design §11) (R4.1).
- [ ] 8. `CalculatorTypingBenchmark` (MC-2) (R4.2).
- [ ] 9. `GraphGestureBenchmark` e `GraphAnalysisBenchmark` (MC-3); toque duplo conferido ou trocado pelo botão de zoom, com registro (R4.3).
- [ ] 10. `HistoryBenchmark` e `LineageBenchmark` (MC-4) (R4.4).
- [ ] 11. Baseline Profile:
  - os 4 geradores (design §7);
  - `profileinstaller` no app;
  - perfis gerados (no emulador API 33, só para validar o caminho) (R5.1, R5.2).

  Os perfis de verdade saem da task 13.
- [ ] 12. Scripts e metas:
  - `scripts/benchmarks/run.sh`, com as checagens do §3.3;
  - `summarize.py`, com a taxa de *jank* e o ✅/❌/D;
  - `benchmark/metas.json`, com **todas** as metas do design;
  - `benchmark-results/` no `.gitignore`;
  - `--dry-run` completo verde no emulador (R6.2, R6.3, R6.5).
- [ ] 13. **Aparelho físico:**
  - ficha do aparelho (§3.1);
  - perfis regerados no aparelho e versionados;
  - duas rodadas completas (`--all`);
  - experimento R8 (`benchmarkMinified` temporário, removido depois);
  - validade V1 a V6 conferida (R5.3, R5.4, R6.1, R6.4).
- [ ] 14. Diagnóstico:
  - traces analisados pelo método do §8.1, com consultas SQL guardadas;
  - H1 a H8 decididas com número;
  - achados no formato do §8.3 (R7.2, R7.3).
- [ ] 15. `docs/tecnico/05-desempenho.md` (estrutura do §8.4); links no README, no `docs/tecnico/03` §8 e no `docs/build-logic.md` (comandos) (R7.1, R7.4).
- [ ] 16. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] `:benchmark:micro` e `:benchmark:macro` compilam na CI; `--dry-run` completo verde no emulador.
- [ ] Todos os benchmarks do design existem: E-1 a E-6, S-1 a S-4, A-1 a A-5, D-1 a D-6, MC-1 a MC-4. Cada um tem as métricas e os critérios listados, e cada meta do design está em `benchmark/metas.json`.
- [ ] A semente não existe no APK `release` (saída do `apkanalyzer` no PR).
- [ ] Os 925 testes anteriores verdes, mais os testes novos da semente e da conferência do `PerfTrace`.
- [ ] Duas rodadas válidas no aparelho físico (V1 a V6); números instáveis marcados, nunca usados em silêncio.
- [ ] Baseline Profile gerado no aparelho, versionado e instalado pelo `profileinstaller`; ST-3 e o critério de quadros do §7 avaliados e registrados, e o perfil só fica no app se for aceito.
- [ ] H1 a H8 decididas com número. Cada meta não atingida tem um achado com evidência do trace, causa, correção proposta e ganho esperado.
- [ ] `docs/tecnico/05-desempenho.md` completo, com instruções de reprodução que funcionam a partir de um clone limpo.
