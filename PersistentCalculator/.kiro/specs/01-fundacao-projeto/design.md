# 01 — Fundação do projeto — Design

## Estrutura após a spec

```
com.br.persistentcalculator/
├── app/
│   ├── PersistentCalculatorApp.kt          # startKoin { androidContext(this); modules(appModules) }
│   ├── AppModules.kt                       # val appModules = coreModules + featureModules
│   └── AppNavHost.kt                       # NavHost(startDestination = CalculatorRoute()) { calculatorDestination(...) }
├── MainActivity.kt                         # enableEdgeToEdge; PersistentCalculatorTheme { AppNavHost() }
├── core/
│   ├── designsystem/
│   │   ├── theme/ Color.kt, Theme.kt, Type.kt            # movidos de ui/theme
│   │   └── component/ CalculatorButton.kt                # CalculatorButton, CalculatorIconButton
│   ├── ui/ CollectEffects.kt, SemanticsTags.kt
│   ├── navigation/ AppRoutes.kt
│   ├── common/ DispatcherNames.kt, TimeProvider.kt, IdProvider.kt
│   ├── di/ CoreModules.kt                        # dispatchersModule, providersModule; val coreModules
│   ├── expression/legacy/ ArithmeticEngine.kt, TrigonometricFunctions.kt   # até a spec 02
│   └── testing/  (src/test) MainDispatcherRule.kt, FakeTimeProvider.kt, FakeIdProvider.kt
│                 (src/test, pacote app) TestPersistentCalculatorApp.kt, KoinModulesVerificationTest.kt
└── feature/calculator/
    ├── presentation/screen/ CalculatorScreen.kt               # visual atual, stateless
    ├── presentation/component/ BasicCalculatorKeyboard.kt, ScientificCalculatorKeyboard.kt, CalculatorKeyboard.kt, DisplayOperation.kt
    └── navigation/ CalculatorNavigation.kt                     # NavGraphBuilder.calculatorDestination()
```

`core/testing` mora em `src/test/java/…/core/testing` (só testes o usam). Se testes instrumentados precisarem, criar um *test fixtures* depois.

## Convention plugins novos (`build-logic`)

```kotlin
class AndroidApplicationConventionPlugin : Plugin<Project> {   // persistentcalculator.android.application
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("persistentcalculator.code.quality")
        pluginManager.apply("persistentcalculator.android.lint")
        pluginManager.apply("persistentcalculator.android.coverage")
        extensions.configure<ApplicationExtension> {
            compileSdk = libs.version("compileSdk").toInt()
            defaultConfig { minSdk = libs.version("minSdk").toInt(); targetSdk = libs.version("targetSdk").toInt()
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
            compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
            testOptions.unitTests { isIncludeAndroidResources = true; isReturnDefaultValues = true }
        }
    }
}
```

- `compileSdk`, `minSdk`, `targetSdk` entram no `[versions]` do catálogo.
- O `compileSdk { version = release(36) { minorApiLevel = 1 } }` atual: manter a forma nova do AGP 9 se for preciso o *minor API level*; senão usar o inteiro.
- `persistentcalculator.android.compose`: aplica `org.jetbrains.kotlin.plugin.compose`, `buildFeatures.compose = true`, `implementation(platform(libs.androidx.compose.bom))` + ui, ui-graphics, tooling-preview, material3; `debugImplementation` tooling e ui-test-manifest; `testImplementation`/`androidTestImplementation` ui-test-junit4.
- **Sem convention plugin de DI**: o Koin é só biblioteca (sem plugin Gradle nem KSP). Entra no `app/build.gradle.kts` pelo BOM. O KSP e o convention `persistentcalculator.room` só chegam na spec 05.

App resultante:

```kotlin
plugins {
    alias(libs.plugins.persistentcalculator.android.application)
    alias(libs.plugins.persistentcalculator.android.compose)
    alias(libs.plugins.kotlin.serialization)
}
android {
    namespace = "com.br.persistentcalculator"
    defaultConfig { applicationId = "com.br.persistentcalculator"; versionCode = 1; versionName = "1.0" }
    androidResources { generateLocaleConfig = true }
}
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)              // koinViewModel()
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit); testImplementation(libs.mockk); testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric); testImplementation(libs.androidx.test.core)
    testImplementation(libs.koin.test); testImplementation(libs.koin.test.junit4)
}
```

## Contratos

```kotlin
// core/common — nomes de dispatcher como String constantes; o qualificador é named(...) do Koin (fica em di/)
object DispatcherNames {
    const val MAIN = "dispatcher.main"
    const val IO = "dispatcher.io"
    const val DEFAULT = "dispatcher.default"
}

fun interface TimeProvider { fun nowMillis(): Long }
fun interface IdProvider { fun newId(): String }

// core/di/CoreModules.kt
val dispatchersModule = module {
    single<CoroutineDispatcher>(named(DispatcherNames.MAIN)) { Dispatchers.Main.immediate }
    single<CoroutineDispatcher>(named(DispatcherNames.IO)) { Dispatchers.IO }
    single<CoroutineDispatcher>(named(DispatcherNames.DEFAULT)) { Dispatchers.Default }
}
val providersModule = module {
    single<TimeProvider> { TimeProvider(System::currentTimeMillis) }
    single<IdProvider> { IdProvider { UUID.randomUUID().toString() } }
}
val coreModules: List<Module> = listOf(dispatchersModule, providersModule)

// app/AppModules.kt — cada spec acrescenta o módulo da sua feature aqui
val appModules: List<Module> = coreModules /* + calculatorModule + historyModule + … */

// app/PersistentCalculatorApp.kt
class PersistentCalculatorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.ERROR else Level.NONE)
            androidContext(this@PersistentCalculatorApp)
            modules(appModules)
        }
    }
}
```

`core.common` não importa Koin (só `object` de `const val` e interfaces). Na tela, `koinViewModel()`; ViewModel declarado com `viewModel { … }` (ou `viewModelOf(::X)` quando não há `named`).

```kotlin
// core/ui/CollectEffects.kt
@Composable
fun <T> CollectEffects(effects: Flow<T>, onEffect: suspend (T) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEffect by rememberUpdatedState(onEffect)
    LaunchedEffect(effects, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { effects.collect { currentOnEffect(it) } }
    }
}
```

```kotlin
// core/navigation/AppRoutes.kt
@Serializable data class CalculatorRoute(val continueFromOperationId: String? = null)
@Serializable data object HistoryRoute
@Serializable data class OperationLineageRoute(val operationId: String)
@Serializable data object GraphRoute
```

```kotlin
// feature/calculator/navigation/CalculatorNavigation.kt
fun NavGraphBuilder.calculatorDestination(onNavigateToHistory: () -> Unit, onNavigateToGraph: () -> Unit) {
    composable<CalculatorRoute> { CalculatorScreen(onHistoryClicked = onNavigateToHistory, onGraphClicked = onNavigateToGraph) }
}
```

Nesta spec os lambdas do `AppNavHost` são `{}` (os destinos chegam nas specs 07 e 11). A spec 03 troca `CalculatorScreen` pela versão com ViewModel.

## Testes Robolectric + Koin

- O Robolectric cria uma `Application` nova por teste, mas o `GlobalContext` do Koin é estático: o segundo `startKoin` lança `KoinApplicationAlreadyStartedException`, e `single`s com `Context` (Room, DataStore, nas specs 04/05) apontariam para o `Context` do teste anterior. Solução (lição do AndroidEventScheduler):
```kotlin
// src/test/java/com/br/persistentcalculator/app/TestPersistentCalculatorApp.kt
class TestPersistentCalculatorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        stopKoin()
        startKoin { androidContext(this@TestPersistentCalculatorApp); modules(appModules) }
    }
}
```
- `app/src/test/resources/robolectric.properties`: `application=com.br.persistentcalculator.app.TestPersistentCalculatorApp` e `sdk=` do target suportado pelo Robolectric.
- Verificação do grafo (JVM puro, sem Robolectric):
```kotlin
class KoinModulesVerificationTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test fun `given app modules when verified then every definition resolves`() {
        module { includes(appModules) }.verify(extraTypes = listOf(Context::class, Application::class))
    }
}
```
  `checkModules` está deprecado no Koin 4: use `verify`. Tipos que só o framework fornece (`Context`, `SavedStateHandle` nas specs seguintes) entram em `extraTypes`.
- Smoke test:
```kotlin
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class MainActivitySmokeRobolectricTest {
    @get:Rule val composeRule = createAndroidComposeRule<MainActivity>()
    @Test fun `given app launch when main activity starts then calculator screen is shown`() {
        composeRule.waitUntil { composeRule.onAllNodesWithTag(SemanticsTags.CALCULATOR_SCREEN).fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag(SemanticsTags.CALCULATOR_SCREEN).assertIsDisplayed()
    }
}
```
- Use as APIs de Compose UI Test não deprecadas da versão do BOM (ex.: `junit4.v2`, se o BOM atual deprecar as antigas).

## Desvios esperados / decisões

| # | Decisão | Motivo |
|---|---|---|
| D1 | **Koin** (BOM, `koin-android`, `koin-androidx-compose`), nunca Hilt/Dagger | Decisão do autor (a imagem foi editada de Hilt para Koin). Sem processamento de anotação: elimina o risco KSP × AGP 9 nesta spec (ele passa para a 05, com o Room). Verifique a versão estável atual do Koin compatível com o Kotlin do AGP 9 |
| D2 | Stubs do WIP apagados | Conceitos renascem testados nas specs 02 (motor) e 05 (Operation/Room); mantê-los geraria avisos e código morto |
| D3 | Comentário de requisitos da `MainActivity` vira link | Conteúdo migrado para `produto.md` §2; o código não é lugar de backlog |
| D4 | `ArithmeticEngine`/`TrigonometricFunctions` ficam até a 02 | Têm testes verdes; a 02 os substitui com TDD e migra os casos úteis |

## Decisões de UseCase
Nenhum UseCase nesta spec.

## Testes mínimos
- `MainDispatcherRuleTest` (o `Dispatchers.Main` é trocado e restaurado), `FakeTimeProviderTest`, `FakeIdProviderTest`.
- `CollectEffectsRobolectricTest`.
- `KoinModulesVerificationTest` (`verify` de `appModules`) e `CoreModulesTest` (com `KoinTestRule`: resolve os três dispatchers por `named`, `TimeProvider`, `IdProvider`).
- `MainActivitySmokeRobolectricTest`.
- Testes existentes de `ArithmeticEngine`/`TrigonometricFunctions` continuam verdes.

## Riscos
- Koin + Navigation Compose + kotlinx-serialization × AGP 9 (Kotlin embutido): validar na task 1, antes de qualquer outra coisa.
- Koin × Robolectric (`GlobalContext` estático): `TestPersistentCalculatorApp` com `stopKoin()` antes de `startKoin`.
- Robolectric × `targetSdk` 36: fixar `sdk` suportado no `robolectric.properties`.
