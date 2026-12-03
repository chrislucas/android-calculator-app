# 05 — Persistência de operações — Requisitos

## Introdução

Torna a calculadora **persistente**: toda expressão avaliada com sucesso pelo `=` vira uma **Operação** gravada num banco relacional local (Room/SQLite), com a estrutura pedida no comentário original (`id` UUID, `parentId?`, `timestamp`, `mathExpression`, `result`), acrescida da notação pós-fixa e do modo de ângulo. É a base de dados do histórico (07), das cadeias (08), da sessão (06) e da análise de funções (12). O domínio da operação vive em `core.operation` porque a calculadora grava e o histórico lê.

## Requisitos

### R1 — Modelo de domínio
1. `Operation` SHALL conter: `id: String` (UUID v4), `parentId: String?`, `timestamp: Long` (epoch ms), `expression: String` (canônica, como o usuário viu), `postfixNotation: String` (RPN do motor), `result: BigDecimal` (valor completo, até 34 dígitos), `angleMode: AngleMode`.
2. `core.operation.domain` SHALL ser Kotlin puro (sem Android, sem Room).

### R2 — Banco
1. O banco Room `persistent_calculator.db` (`CalculatorDatabase`, `core.database`) SHALL ter a tabela `operations` com: `id TEXT PK`, `parent_id TEXT NULL` com chave estrangeira para `operations(id)` **`ON DELETE SET NULL`**, `timestamp INTEGER`, `expression TEXT`, `postfix TEXT`, `result TEXT` (string do `BigDecimal`, para não perder precisão), `angle_mode TEXT`; índices em `parent_id` e `timestamp`.
2. O schema SHALL ser exportado (`app/schemas/`) e versionado; **sem** `fallbackToDestructiveMigration`.
3. O DAO SHALL oferecer: `insert`, `observeAll` (mais recente primeiro), `getById`, `observeById`, `getChildren(parentId)` (mais antiga primeiro), `getLineage(id)` (da raiz até a operação, por `WITH RECURSIVE`), `deleteById`, `deleteAll`.

### R3 — Repositório
1. `OperationRepository` (interface em `core.operation.domain.repository`) SHALL expor: `record(newOperation: NewOperation): Operation` (atribui `id` e `timestamp`, grava e devolve a operação completa), `observeAll(): Flow<List<Operation>>`, `getById(id)`, `observeById(id): Flow<Operation?>`, `getChildren(id)`, `getLineage(id): List<Operation>`, `delete(id)`, `deleteAll()`.
2. A implementação SHALL ser `internal` em `core.operation.data`, rodar no dispatcher `named(DispatcherNames.IO)`, receber `IdProvider` e `TimeProvider` injetados e mapear `Entity ↔ Domain` num mapper testado.
3. Os ViewModels (calculadora, histórico, cadeias) SHALL usar `OperationRepository` **direto**; nenhum UseCase de delegação (`Save…`, `Get…`).

### R4 — Gravar no `=`
1. No `=` bem-sucedido, o `CalculatorViewModel` SHALL montar `NewOperation(expression, postfixNotation, result, angleMode, parentId)`, com a RPN de `CompiledExpression.postfixNotation` (compilada no dispatcher `DEFAULT`), e chamar `OperationRepository.record`; o repositório atribui `id` (`IdProvider`) e `timestamp` (`TimeProvider`).
2. A calculadora SHALL gravar a operação a cada `=` **bem-sucedido**. Expressões com erro **não** são gravadas.
3. `=` repetido sobre o mesmo resultado exibido (sem edição no meio) SHALL **não** gravar de novo.
4. **Encadear após o `=`**: quando o usuário continua a partir do resultado com um operador (`14` → `14+2`) e aperta `=`, a nova operação SHALL ter `parentId` = id da operação que produziu `14`. Expressão nova (dígito depois do resultado, ou **C**) SHALL ter `parentId = null`.
5. Falha ao gravar SHALL manter o resultado na tela e emitir o efeito `ShowMessage(R.string.operation_save_error)` (Snackbar); não trava a calculadora.

### R5 — Build
1. O `build-logic` SHALL ganhar `persistentcalculator.room` (KSP + plugin Gradle do Room com `schemaDirectory`, `room-runtime`, `room-ktx`, `room-compiler`, `room-testing` no teste). É o **primeiro uso de KSP** do projeto (o Koin não usa): validar `assembleDebug` com Room + KSP + AGP 9 antes de qualquer outra task.
