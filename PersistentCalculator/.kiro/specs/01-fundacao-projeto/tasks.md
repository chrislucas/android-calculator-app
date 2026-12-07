# 01 — Fundação do projeto — Tarefas

- [x] 1. **Validar o risco antes de tudo**: numa branch, aplicar Koin (BOM) + Navigation Compose + serialization com versões estáveis atuais e rodar `./gradlew :app:assembleDebug testDebugUnitTest`. Se algo não funcionar com o AGP 9 do projeto, parar e consultar o autor (design D1). Nada de Hilt/Dagger.
- [x] 2. Catálogo completo (R1.4) e limpeza de dependências (R1.1–R1.3): remover WorkManager, protobuf, datastore-core, JUnit5 e duplicatas; desligar `viewBinding`.
- [x] 3. Convention plugins `persistentcalculator.android.application`, e `.android.compose` (R2; sem convention de DI); reduzir o `app/build.gradle.kts` ao formato do design.
- [x] 4. Limpeza de código legado (R4): apagar stubs, `Greeting`, exemplos; trocar o comentário da `MainActivity` pelo KDoc com link; mover `ArithmeticEngine`/`TrigonometricFunctions` se necessário.
- [x] 5. Mover `ui/theme` → `core/designsystem/theme` e botões → `core/designsystem/component`; teclados e tela → `feature/calculator/presentation` (R5). Ajustar imports; nenhuma duplicação.
- [x] 6. `core.common` (`DispatcherNames`, `TimeProvider`, `IdProvider`) + `core.di` (`dispatchersModule`, `providersModule`, `coreModules`) + `app.AppModules` + `PersistentCalculatorApp` com `startKoin` (R6) + `KoinModulesVerificationTest` + `CoreModulesTest`.
- [x] 7. `core.ui.CollectEffects` + `SemanticsTags` (com `CALCULATOR_SCREEN`) + `CollectEffectsRobolectricTest` (R7).
- [x] 8. `core.testing`: `MainDispatcherRule`, `FakeTimeProvider`, `FakeIdProvider` + testes (R10.1).
- [x] 9. `core.navigation.AppRoutes` + `app.AppNavHost` + `calculatorDestination` (R8); `MainActivity` usa `AppNavHost`.
- [x] 10. Strings em en e pt-BR, símbolos `translatable="false"`, descrições faladas das teclas (R9); tela com `testTag` e semântica.
- [x] 11. `TestPersistentCalculatorApp` (`stopKoin()` + `startKoin`) + `robolectric.properties` apontando para ela + `MainActivitySmokeRobolectricTest` (R10.2–R10.3).
- [x] 12. Ligar as travas (R3): `quality.warningsAsErrors=true`, `quality.lintWarningsAsErrors=true`; zerar avisos na causa; esvaziar/remover o baseline do detekt.
- [x] 13. Verificação final conforme `criterios-de-aceite.md`, incluindo a checagem por commit.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [x] `./gradlew ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL com as travas **ligadas**.
- [x] Compilação do zero sem nenhuma linha `w:`; `:app:lintDebug` sem aviso; baseline do detekt vazio ou inexistente.
- [x] `app/build.gradle.kts` sem string literal de dependência; WorkManager, protobuf, datastore-core, JUnit5 e `viewBinding` removidos (conferido por busca).
- [x] Koin funcionando: `PersistentCalculatorApp` com `startKoin` no manifest mesclado, `KoinModulesVerificationTest` e `CoreModulesTest` verdes, dois testes Robolectric seguidos sem `KoinApplicationAlreadyStartedException`; busca por `hilt`/`dagger`/`javax.inject` no projeto vazia.
- [x] `MainActivity` abre na calculadora pelo `AppNavHost` (smoke test verde); rotas `@Serializable` declaradas em `core.navigation`.
- [x] Pacotes conforme o design; `ui/theme` e `ui/components` não existem mais; nenhuma duplicação de tema/botão.
- [x] `CollectEffects` entrega cada efeito uma vez só em `STARTED` (teste); `MainDispatcherRule`, `FakeTimeProvider`, `FakeIdProvider` testados; **nenhum** ViewModel base criado.
- [x] Strings da tela em en **e** pt-BR; teclas de símbolo com descrição falada.
- [x] Visual da calculadora igual ao de antes (conferido pelas previews ou por captura antes/depois no PR).
