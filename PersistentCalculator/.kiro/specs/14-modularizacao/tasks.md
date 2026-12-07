# 14 — Modularização para medição — Tarefas

- [ ] 1. `build-logic`:
  - `persistentcalculator.jvm.library` e `persistentcalculator.android.library`, com `configureAndroidCommon`;
  - tarefas `unitTests` e `coverageVerification`;
  - catálogo e raiz.

  Crie o `:core:expression` **vazio** e rode `assembleDebug` para validar AGP 9 + `kotlin.jvm` antes de mover código. Anote os testes por pacote e os tempos de build da `main` (R4.4).
- [ ] 2. `:core:expression`: `git mv` do código e dos testes; cobertura ≥ 90% no módulo; `:app` dependendo dele; verificação completa verde (R1).
- [ ] 3. `:feature:graph:domain`: `git mv`, `api(projects.core.expression)`, cobertura ≥ 90%, verificação completa verde (R2).
- [ ] 4. `:core:database`: `git mv` do banco, DAO, entidades e schema; `OperationDaoTest` junto; `OperationFixtures` nas `testFixtures`; `identityHash` conferido; verificação completa verde (R3).
- [ ] 5. CI (`ci-validation.yml`), `.githooks/pre-push`, `fluxo-de-trabalho.md`, `criterios-de-aceite.md` e `docs/build-logic.md` usando `qualityCheck unitTests coverageVerification :app:assembleDebug` (R4.2). A verificação por commit passa a ser `./gradlew compileDebugUnitTestKotlin compileTestKotlin -q`, cobrindo os módulos JVM.
- [ ] 6. Emulador:
  - atualização por cima de um banco da `main` (R5.3);
  - roteiro de fumaça (R5.4).
- [ ] 7. Documentação: steering `arquitetura.md` (§1, §3.2 e grafo), `README.md` da raiz (arquitetura e pastas), `docs/build-logic.md` (plugins, tarefas e tabela de tempos de build) (R6, R4.4).
- [ ] 8. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] Três módulos criados com os convention plugins novos; nenhum `build.gradle.kts` de módulo repete configuração que o plugin já faz.
- [ ] **909 testes**, 0 falhas, somados entre os módulos. O diff dos testes movidos é só de caminho (`git diff -M --stat` sem mudança de conteúdo).
- [ ] `:core:expression` e `:feature:graph:domain` sem `android.*`, Room, Koin nem corrotinas (busca); `internal` preservado; cobertura ≥ 90% verificada **no módulo**.
- [ ] `identityHash` do `CalculatorDatabase` igual ao da `main`; atualização por cima no emulador sem perda de histórico.
- [ ] CI e pre-push rodam `unitTests` e `coverageVerification` em **todos** os módulos. Prova: o log mostra `:core:expression:test` e `:core:database:testDebugUnitTest`.
- [ ] Steering, README e `docs/build-logic.md` atualizados; tempos de build antes e depois registrados.
