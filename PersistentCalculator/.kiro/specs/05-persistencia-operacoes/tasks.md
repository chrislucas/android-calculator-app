# 05 — Persistência de operações — Tarefas

- [x] 1. Build: convention `persistentcalculator.room` e aplicação no `:app`; validar `assembleDebug` com Room + KSP + AGP 9 antes de seguir; é o primeiro KSP do projeto e o maior risco desta spec; se falhar, parar e consultar o autor (R5).
- [ ] 2. Domínio: `Operation`, `NewOperation`, `OperationRepository` (R1, R3.1).
- [ ] 3. Dados: `OperationEntity`, `OperationDao` (com `WITH RECURSIVE`), `CalculatorDatabase`, `databaseModule`, `OperationMapper`, `RoomOperationRepository` (com `record`), `operationModule` (ambos em `coreModules`; `KoinModulesVerificationTest` verde) + `OperationMapperTest`, `OperationDaoTest`, `RoomOperationRepositoryTest` (R2, R3).
- [ ] 4. `FakeOperationRepository` em `core.testing` (atribui id/timestamp por `FakeIdProvider`/`FakeTimeProvider`) + teste (R4.1).
- [ ] 5. Calculadora: `CalculatorViewModel` recebe `OperationRepository` direto; `EditorState` com `lastOperationId`/`parentOperationId`, `NewOperation` com RPN no `=`, não duplicar, encadeamento, efeito `ShowMessage` + Snackbar na tela, ids no `SavedStateHandle` + testes de ViewModel (R4.2–R4.5).
- [ ] 6. Strings en/pt-BR (`operation_save_error`).
- [ ] 7. Teste ponta a ponta com banco em memória (override do `single<CalculatorDatabase>` no Koin).
- [ ] 8. Verificação final conforme `criterios-de-aceite.md`; marco M2 se houver emulador.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] Schema versão 1 exportado em `app/schemas/` e commitado; sem migração destrutiva (conferido por busca).
- [ ] `OperationDaoTest` cobre ordem, reemissão, filhos, linhagem raiz → folha e `ON DELETE SET NULL`.
- [ ] `BigDecimal` de 34 dígitos volta idêntico do banco.
- [ ] `=` grava exatamente uma operação por resultado novo; erro não grava; `=` repetido não grava.
- [ ] Encadeamento: operador depois do resultado gera filha; dígito ou **C** gera raiz (testes).
- [ ] Falha de gravação mostra Snackbar e mantém o resultado.
- [ ] `core.operation.domain` sem Android/Room (busca).
- [ ] Ponta a ponta: `2+3=` e `×4=` produzem duas linhas, a segunda com `parent_id` da primeira.
- [ ] Marco M2 executado ou marcado `(não verificado: motivo)`.
