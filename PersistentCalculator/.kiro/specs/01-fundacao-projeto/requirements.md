# 01 — Fundação do projeto — Requisitos

## Introdução

Prepara o `:app` para receber as features na arquitetura da imagem (MVVM + MVI, `core/` + `feature/`): limpa dependências e código mortos, move toda versão para o catálogo, cria os convention plugins Android no `build-logic`, configura **Koin** (DI; nunca Hilt) e Navigation Compose, organiza os pacotes, cria os utilitários de presentation e de teste e **liga as travas de aviso** criadas desligadas na spec 00. Nenhuma regra de negócio nova: a tela da calculadora continua só visual (a lógica vem na spec 03).

## Requisitos

### R1 — Limpeza de dependências e build
1. O `app/build.gradle.kts` SHALL declarar dependências **só pelo catálogo** (`libs.*`); nenhuma string literal `"grupo:nome:versão"`.
2. SHALL remover dependências sem uso: WorkManager (todas as variantes, incluindo `work-rxjava2`, `work-gcm`, `work-multiprocess`, `work-testing`), `protobuf-kotlin-lite`, `datastore-core`, `datastore-preferences-core` (a spec 04 traz o `datastore-preferences` Android), `junit-jupiter` e duplicatas (`lifecycle-runtime-ktx` e `kotlinx-coroutines-test` declarados duas vezes).
3. `viewBinding` SHALL ser desligado (app 100% Compose).
4. SHALL declarar no catálogo, em versões estáveis atuais: Koin (BOM `koin-bom`, `koin-android`, `koin-androidx-compose`, `koin-test`, `koin-test-junit4`), Navigation Compose, kotlinx-serialization (rotas tipadas), Lifecycle (viewmodel-compose, runtime-compose), Coroutines (android, test), MockK, Robolectric, Compose UI Test, DataStore Preferences, KSP e Room (usados nas specs 04 e 05; declarados aqui, aplicados lá).
5. `testOptions.unitTests.isIncludeAndroidResources = true` e `isReturnDefaultValues = true`.

### R2 — Convention plugins Android
1. `persistentcalculator.android.application` SHALL configurar `compileSdk`, `minSdk = 24`, `targetSdk`, Java/Kotlin 17, `testOptions` (R1.5) e aplicar os três plugins de qualidade da spec 00.
2. `persistentcalculator.android.compose` SHALL aplicar o plugin do compilador Compose, habilitar `buildFeatures.compose` e adicionar o BOM e as dependências base de UI/tooling/teste de Compose.
3. Não SHALL existir convention plugin de DI: o Koin é só biblioteca (sem KSP nem plugin Gradle) e entra pelo catálogo no `app/build.gradle.kts`.
4. O `app/build.gradle.kts` SHALL ficar curto: `plugins { … }`, `android { namespace; defaultConfig { applicationId; versionCode; versionName } ; androidResources { … } }` e `dependencies { … }` específicas.

### R3 — Travas de qualidade ligadas
1. `quality.warningsAsErrors` e `quality.lintWarningsAsErrors` SHALL passar a `true`.
2. O baseline do detekt criado na spec 00 SHALL ficar **vazio ou ser removido** (o código legado que o motivava sai nesta spec).
3. `./gradlew :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --rerun-tasks` SHALL terminar sem nenhuma linha `w:`.

### R4 — Limpeza de código legado
1. SHALL remover os stubs que a arquitetura nova substitui: `core/InfixToPostfixConverter.kt`, `domain/model/Operation.kt`, `domain/repository/CalculatorRepository.kt`, `domain/usecase/EvaluateExpressionUseCase.kt` (delegação pura; contraria a política de UseCase), `data/repository/LocalCalculatorRepository.kt`, `data/storage/*` e `feature/splashscreen/SplashScreen.kt` (vazio). O conceito de cada um renasce nas specs 02 e 05.
2. SHALL remover `Greeting`/`GreetingPreview` da `MainActivity` e `ExampleUnitTest`/`ExampleInstrumentedTest`.
3. O comentário de requisitos da `MainActivity` SHALL ser substituído por um KDoc curto que aponta para `.kiro/steering/produto.md`, onde o conteúdo já está registrado na íntegra (§2).
4. `ArithmeticEngine` e `TrigonometricFunctions` (e seus testes) SHALL permanecer até a spec 02 substituí-los, movidos para `core.expression.legacy` se a regra de pacotes exigir.

### R5 — Estrutura de pacotes
1. O código SHALL seguir `app`, `core.*` e `feature.*` sob `com.br.persistentcalculator` (`steering/arquitetura.md` §3).
2. `ui/theme` SHALL ser **movido** (sem duplicar) para `core/designsystem/theme`; `CalculatorButton`/`CalculatorIconButton` para `core/designsystem/component`; os teclados e a tela atual para `feature/calculator/presentation/component` e `…/screen`.
3. Pacotes SHALL ser criados só quando houver código (sem `.gitkeep`).

### R6 — Injeção de dependência (Koin)
1. `app.PersistentCalculatorApp` SHALL iniciar o Koin em `onCreate` (`startKoin { androidContext(this); modules(appModules) }`) e ser registrada no manifest. Nenhuma anotação de DI (`@Inject`, `@HiltAndroidApp`, `@AndroidEntryPoint`) SHALL existir no projeto.
2. `core.common` SHALL declarar `DispatcherNames` (`MAIN`, `IO`, `DEFAULT`) e as interfaces `TimeProvider` (`fun nowMillis(): Long`) e `IdProvider` (`fun newId(): String`).
3. `core.di` SHALL prover, como `single`, os três dispatchers por `named(...)` (`Main.immediate`, `IO`, `Default`), `TimeProvider` (relógio do sistema) e `IdProvider` (UUID v4). `app.AppModules` SHALL agregar `coreModules` e os módulos das features.
4. `KoinModulesVerificationTest` SHALL verificar todos os módulos de `appModules` (`Module.verify(extraTypes = …)`) e falhar se faltar definição; cada spec seguinte o mantém cobrindo os módulos novos.

### R7 — Presentation: utilitários
1. `core.ui.CollectEffects(effects) { … }` SHALL coletar efeitos uma única vez com `repeatOnLifecycle(STARTED)`.
2. `core.ui.SemanticsTags` SHALL existir como `object` de `const val` (as specs acrescentam suas tags).
3. **Não SHALL existir ViewModel base** nem helpers `setState`/`sendEffect` compartilhados.

### R8 — Navegação
1. `core.navigation` SHALL declarar rotas `@Serializable`: `CalculatorRoute(continueFromOperationId: String? = null)`, `HistoryRoute`, `OperationLineageRoute(operationId: String)`, `GraphRoute`.
2. `app.AppNavHost` SHALL montar o `NavHost` iniciando em `CalculatorRoute`; cada feature contribui com `NavGraphBuilder.<feature>Destination(...)` no pacote `navigation` dela.
3. Nesta spec só o destino da calculadora existe, exibindo a tela visual atual (stateless, sem lógica). Os botões de histórico e gráfico não navegam ainda.

### R9 — Textos e tema
1. Toda string usada SHALL existir em `values/strings.xml` (en) e `values-pt-rBR/strings.xml`; símbolos (`÷`, `√`, `π`) com `translatable="false"`.
2. Teclas de símbolo SHALL ter descrição falada em resource (`cd_divide` = "divide"/"dividir" etc.).
3. A identidade visual atual (cores `CalculatorPurple`, `CalculatorRed`, fundo) SHALL ser preservada; `enableEdgeToEdge()` com insets corretos.

### R10 — Testes
1. `core.testing` SHALL prover `MainDispatcherRule`, `FakeTimeProvider` (avançável) e `FakeIdProvider` (sequencial e previsível) + testes deles.
2. Testes Robolectric SHALL usar `TestPersistentCalculatorApp` (via `robolectric.properties`), que faz `stopKoin()` antes de `startKoin`: o Robolectric cria uma `Application` por teste e o `GlobalContext` do Koin é estático (`KoinApplicationAlreadyStartedException` no segundo teste; lição do AndroidEventScheduler).
3. SHALL existir um smoke test Robolectric: a `MainActivity` abre no destino da calculadora (tag `CALCULATOR_SCREEN`).
4. `CollectEffectsRobolectricTest`: efeito emitido com a tela parada é entregue uma vez ao voltar a `STARTED`.
