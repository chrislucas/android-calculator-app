# 14 — Modularização para medição — Requisitos

## Introdução

A spec 15 vai medir o desempenho no aparelho com o **Jetpack Microbenchmark**: o motor de expressões, o domínio dos gráficos (amostragem, análise e eixos) e o banco. A biblioteca exige que o código medido esteja num **módulo de biblioteca**, e um módulo de biblioteca não pode depender de um módulo de aplicativo. Hoje tudo está no `:app`.

O steering ([`arquitetura.md`](../../steering/arquitetura.md) §3.2) manda extrair um pacote para módulo "só quando houver dor real". A dor agora é essa: sem módulos, não dá para medir no aparelho as partes que mais pesam. O mesmo parágrafo já apontava o `core.expression` como primeiro candidato.

Esta spec é **só refatoração**: move código e testes para três módulos, sem mudar comportamento, API pública, schema do banco nem o conteúdo de nenhum teste. O que muda é onde cada arquivo mora e como o build é montado.

| Módulo | Tipo | Conteúdo | Tamanho hoje |
|---|---|---|---|
| `:core:expression` | Kotlin/JVM | `core.expression.*` (lexer, validação, Shunting Yard, avaliadores `BigDecimal` e `Double`) | 21 arquivos, ~980 linhas; 15 arquivos de teste, 139 testes |
| `:feature:graph:domain` | Kotlin/JVM | `feature.graph.domain.*` (viewport, amostragem, descontinuidades, eixos, análise, tabela de valores) | 25 arquivos, ~1 015 linhas; 19 arquivos de teste, 133 testes |
| `:core:database` | Biblioteca Android + Room | `CalculatorDatabase`, `OperationDao`, `OperationEntity`, `OperationWithChildCountRow` | 5 arquivos; `OperationDaoTest`, 10 testes |

## Requisitos

### R1 — `:core:expression`
1. O módulo SHALL conter todo o pacote `com.br.persistentcalculator.core.expression` e os testes dele, **com os mesmos nomes de pacote**. Nenhum `import` do resto do app muda.
2. O módulo SHALL ser Kotlin/JVM puro: nenhum `android.*`, Compose, Room, Koin nem corrotinas (confirmado por busca nos imports).
3. A API pública SHALL continuar a mesma. O que hoje é `internal` (`Lexer`, `ShuntingYardConverter`, `SyntaxValidator`, avaliadores, `FunctionMath`, `BigDecimalMath`, `ExpressionNormalizer`, `TokenPostProcessor`) continua `internal`. Nenhuma visibilidade é aberta para medir ou testar; a busca feita no planejamento não achou uso dessas classes fora do pacote.
4. A regra de cobertura de linhas ≥ 90% do pacote SHALL passar do `:app` para o módulo e continuar reprovando o build.

### R2 — `:feature:graph:domain`
1. O módulo SHALL conter todo o pacote `com.br.persistentcalculator.feature.graph.domain` e os testes dele, com os mesmos nomes de pacote.
2. A única dependência de projeto SHALL ser `:core:expression`, exposta como `api`, porque tipos do motor (`AngleMode`, `CompiledExpression`) aparecem na API pública do domínio.
3. Valem as regras R1.2 a R1.4 (Kotlin puro, `internal` preservado em `SampleGrid`, `GoldenSectionSearch` e `ShortestDecimal`, cobertura ≥ 90%).
4. As interfaces de repositório do domínio (`GraphFunctionRepository`, `GraphPreferencesRepository`) SHALL ir junto, porque são do domínio; as implementações ficam no `:app` (`feature.graph.data`).

### R3 — `:core:database`
1. O módulo SHALL ser uma biblioteca Android com a convention `persistentcalculator.room`, contendo `CalculatorDatabase` (pacote `core.database`) e `OperationDao`, `OperationEntity` e `OperationWithChildCountRow` (pacote `core.operation.data.local`), com os mesmos nomes de pacote.
2. O schema exportado SHALL passar de `app/schemas/` para `core/database/schemas/`, com **o mesmo `identityHash`** na versão 1. Nenhuma migração é criada nem necessária.
3. O `OperationDaoTest` SHALL ir junto (Robolectric e Room em memória). As fixtures que ele divide com os testes do repositório (`OperationFixtures`) SHALL ficar nas `testFixtures` do módulo, sem cópia.
4. Ficam no `:app`: o módulo Koin `databaseModule`, o `RoomOperationRepository`, o mapper, a fita da sessão e os testes deles. A ligação de dependências continua num lugar só.
5. O `GraphDatabase` (`graph.db`, decisão D1 da spec 12) SHALL ficar no `:app`, na feature: ele é da feature, tem uma tabela pequena e a spec 15 não o mede no micro.

### R4 — Build e qualidade
1. SHALL existir dois convention plugins novos no `build-logic`:
   - `persistentcalculator.jvm.library`: Kotlin/JVM com alvo Java 17, igual ao app;
   - `persistentcalculator.android.library`: biblioteca Android com `compileSdk`, `minSdk` e alvo Java iguais ao app.

   Os dois aplicam o que o `:app` já recebe: detekt, ktlint com as regras Compose, Android Lint, trava de avisos e JaCoCo com `coverageRules`.
2. Todo módulo SHALL responder às mesmas duas tarefas de ciclo de vida, registradas pelos convention plugins:
   - `unitTests`: `testDebugUnitTest` nos módulos Android, `test` nos JVM;
   - `coverageVerification`: a verificação de cobertura do JaCoCo de cada tipo.

   A CI, o `.githooks/pre-push`, o `fluxo-de-trabalho.md`, o `criterios-de-aceite.md` e o `docs/build-logic.md` SHALL passar a usar essas tarefas, para que nenhum módulo fique fora da verificação.
3. As dependências entre módulos SHALL usar os acessores tipados (`projects.core.expression`).
4. SHALL ser registrado o tempo de build antes e depois: limpo (`clean assembleDebug`) e incremental, depois de mudar uma linha do `ExpressionEngine`. É só informativo, não é meta.

### R5 — Comportamento intacto
1. O total de testes SHALL continuar **925**, somado entre os módulos, com 0 falhas. Nenhum teste muda de conteúdo, só de lugar.
2. O `KoinModulesVerificationTest` SHALL continuar verde.
3. Um banco gravado pela versão anterior SHALL abrir sem migração. Teste manual no emulador: instalar o APK da `main`, gravar operações, instalar o APK da branch por cima e conferir o histórico e a linhagem.
4. Roteiro de fumaça no emulador: calcular, ver o histórico e a linhagem, e plotar 3 funções com a análise ligada.

### R6 — Documentação
1. O [`arquitetura.md`](../../steering/arquitetura.md) SHALL registrar o estágio 2:
   - §1 e §3.2: quais módulos existem, por que existem e o grafo de dependências;
   - a regra de que módulos de domínio são JVM puros;
   - que as features continuam em pacotes do `:app` até haver nova necessidade.
2. O `README.md` da raiz SHALL mostrar os módulos na seção de arquitetura e na estrutura de pastas.
3. O [`docs/build-logic.md`](../../../docs/build-logic.md) SHALL descrever os plugins novos e as tarefas `unitTests` e `coverageVerification`.
