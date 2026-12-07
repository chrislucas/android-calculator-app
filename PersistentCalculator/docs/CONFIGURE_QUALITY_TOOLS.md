# Ferramentas de qualidade: como estão configuradas

> Guia por ferramenta: o que faz, **onde** está configurada neste projeto, como mudar uma regra e as armadilhas
> já encontradas. A visão geral (plugins, tarefas, propriedades, hooks e CI) está em [`build-logic.md`](./build-logic.md).
> Nenhum `build.gradle.kts` de módulo configura ferramenta de qualidade: tudo vem dos convention plugins de `build-logic/`.

## Mapa

| Ferramenta | Versão (`gradle/libs.versions.toml`) | Aplicada por | Configuração | Reprova o build? |
|---|---|---|---|---|
| ktlint (estilo) | `ktlint` 1.8.0, plugin `ktlintGradle` 14.2.0 | `persistentcalculator.code.quality` | `.editorconfig` | Sim (`quality.ignoreFailures=false`) |
| Regras de Compose | `composeRules` 0.6.10 | idem, como `ktlintRuleset` | `.editorconfig` (`compose_*`) | Sim, pelo ktlint |
| detekt (análise estática) | `detekt` 2.0.0-alpha.7 | `persistentcalculator.code.quality` | `config/detekt/detekt.yml` | Sim |
| Avisos do Kotlin como erro | Kotlin 2.5.0 | `persistentcalculator.code.quality` | `quality.warningsAsErrors=true` | Sim |
| Android Lint | AGP 9.5.3 | `persistentcalculator.android.lint` | `config/lint/lint.xml`, `quality.lintWarningsAsErrors=true` | Sim |
| JaCoCo (cobertura) | `jacoco` 0.8.16 | `persistentcalculator.android.coverage` | `coverageRules { }` no módulo, `quality.minLineCoverage` | Sim, em `jacocoDebugCoverageVerification` |
| Hooks git | — | `scripts/setup-git-hooks.sh` | `.githooks/pre-commit`, `.githooks/pre-push` | Bloqueiam commit/push |
| CI | — | `../.github/workflows/ci-validation.yml` | só PR para a `main` | Bloqueia o PR da epic |

```text
gradle/libs.versions.toml            # versões (lidas também pelo build-logic)
gradle.properties                    # quality.* (travas ligadas desde a spec 01)
.editorconfig                        # ktlint + compose-rules
config/detekt/detekt.yml             # só as diferenças do padrão do detekt
config/lint/lint.xml                 # severidades do Android Lint
build-logic/convention/src/main/kotlin/
├── CodeQualityConventionPlugin.kt   # detekt + ktlint + allWarningsAsErrors + qualityCheck
├── AndroidLintConventionPlugin.kt   # bloco lint + lintDebug no qualityCheck
├── AndroidCoverageConventionPlugin.kt
└── com/br/persistentcalculator/buildlogic/{QualityProperties,CoverageExtension,ProjectExtensions}.kt
.githooks/{pre-commit,pre-push}
scripts/setup-git-hooks.sh
```

Uso diário:

```bash
./gradlew ktlintFormat                 # corrige o estilo
./gradlew qualityCheck                 # ktlint + detekt + lintDebug
./gradlew testDebugUnitTest jacocoDebugCoverageVerification :app:assembleDebug
```

---

## [ktlint](https://pinterest.github.io/ktlint/latest/)

Linter e formatador de Kotlin. Sem configuração, segue as
[Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html) e o
[Android Kotlin Style Guide](https://developer.android.com/kotlin/style-guide). A maioria das violações se corrige
sozinha com `ktlintFormat`.

### Como está ligado

O plugin Gradle [`org.jlleitschuh.gradle.ktlint`](https://github.com/JLLeitschuh/ktlint-gradle) é aplicado pelo
`CodeQualityConventionPlugin`, que fixa a versão do motor e adiciona as regras de Compose:

```kotlin
// build-logic/convention/src/main/kotlin/CodeQualityConventionPlugin.kt
pluginManager.apply("org.jlleitschuh.gradle.ktlint")
extensions.configure<KtlintExtension> {
    version.set(libs.version("ktlint"))  // motor 1.8.0, não o padrão do plugin
    android.set(true)
    this.ignoreFailures.set(ignoreFailures) // quality.ignoreFailures
    filter {
        exclude { element -> element.file.path.contains("${File.separator}build${File.separator}") }
    }
}
dependencies.add("ktlintRuleset", libs.findLibrary("compose-rules-ktlint").get())
```

Quem é verificado:
- **`:app`**: pelo convention plugin (via `persistentcalculator.android.application`).
- **Scripts da raiz** (`*.kts`): a raiz aplica `persistentcalculator.code.quality`.
- **`build-logic`**: aplica `alias(libs.plugins.ktlint)` direto (um convention plugin não pode aplicar a si mesmo).
  O `ktlintCheck`/`ktlintFormat` da raiz dependem dos do `build-logic`, então um comando cobre tudo.

### Regras: `.editorconfig`

```ini
[*.{kt,kts}]
max_line_length = 140
ij_kotlin_allow_trailing_comma = true
ij_kotlin_allow_trailing_comma_on_call_site = true
ktlint_code_style = android_studio
# No estilo android_studio esta regra vem desligada; ligada para pegar imports sem uso.
ktlint_standard_no-unused-imports = enabled
ktlint_function_naming_ignore_when_annotated_with = Composable
# compose-rules (io.nlopez.compose.rules)
compose_preview_public_only_if_multi_preview = true
```

Ligar ou desligar uma regra (a chave `disabled_rules` antiga não existe mais no ktlint 1.x):

```ini
[*.{kt,kts}]
ktlint_standard_<id-da-regra> = disabled   # regra padrão, ex.: ktlint_standard_filename
ktlint_compose_<id-da-regra> = disabled    # regra do compose-rules
```

Num ponto só do código: `@Suppress("ktlint:standard:<id>")`. Veja
[How do I enable or disable a rule?](https://pinterest.github.io/ktlint/latest/faq/#how-do-i-enable-or-disable-a-rule).

### Regras de Compose

[compose-rules](https://mrmans0n.github.io/compose-rules/ktlint/) (`io.nlopez.compose.rules:ktlint`) entra pelo
`ktlintRuleset`. Elas pegam, por exemplo, `Modifier` fora da posição certa, estado mutável como parâmetro,
`@Preview` pública e callbacks sem o padrão `onXxx` (na spec 00 os callbacks foram renomeados para `onXxxClick`).
O detekt **não** carrega o pacote de regras de Compose para não duplicar achados.

### Armadilhas

- O `ktlintFormat` do ktlint-gradle 14.x **ignora filtros de arquivo** e formata o projeto inteiro. Por isso o
  pre-commit tira as mudanças não staged da árvore antes de formatar (ver [Hooks](#hooks-git)).
- O estilo é só do ktlint: as regras equivalentes do detekt (`MaxLineLength`, `WildcardImport`,
  `NewLineAtEndOfFile`) estão desligadas no `detekt.yml`.

### Fontes
- https://pinterest.github.io/ktlint/latest/install/integrations/#gradle-integration
- https://pinterest.github.io/ktlint/latest/rules/configuration-ktlint/
- https://github.com/JLLeitschuh/ktlint-gradle
- https://mrmans0n.github.io/compose-rules/ktlint/
- https://arctouch.com/blog/static-analysis-ktlint-detekt
- https://medium.com/android-dev-br/introdu%C3%A7%C3%A3o-ktlint-876794faafb7

---

## [detekt](https://detekt.dev/)

Análise estática: complexidade, code smells, potenciais bugs, exceções e nomes.

### Por que a 2.0 alpha

O projeto usa **`dev.detekt` 2.0.0-alpha.7** (grupo e id de plugin novos; o antigo era
`io.gitlab.arturbosch.detekt`). A 1.23.x embute o compilador Kotlin 2.0 e não entende a sintaxe do Kotlin 2.x
atual. Alpha é exceção registrada no `design.md` da spec 00 (`fluxo-de-trabalho.md` §5).

### Como está ligado

```kotlin
// build-logic/convention/src/main/kotlin/CodeQualityConventionPlugin.kt
pluginManager.apply("dev.detekt")
extensions.configure<DetektExtension> {
    buildUponDefaultConfig.set(true)                        // o yml só traz diferenças
    rootProject.file("config/detekt/detekt.yml").takeIf(File::exists)?.let { config.setFrom(it) }
    baseline.set(rootProject.file("config/detekt/baseline.xml")) // lido só se existir
    source.setFrom(files("src"))                            // main, test e androidTest
    this.ignoreFailures.set(ignoreFailures)                 // quality.ignoreFailures
    autoCorrect.set(false)                                  // quem formata é o ktlint
    parallel.set(true)
}
tasks.withType<Detekt>().configureEach {
    include("**/*.kt", "**/*.kts")
    exclude("**/build/**", "**/generated/**")
    reports {
        html.required.set(true)
        sarif.required.set(true)
        checkstyle.required.set(true)
        markdown.required.set(false)
    }
}
```

Relatórios: `app/build/reports/detekt/`.

### Regras: `config/detekt/detekt.yml`

Só as diferenças em relação ao padrão. Resumo do que está ajustado:

| Grupo | Regra | Ajuste | Motivo |
|---|---|---|---|
| `config` | `validation` | `true` | Chave errada no yml reprova (pega typo e regra renomeada na 2.0) |
| `complexity` | `CyclomaticComplexMethod` | `allowedComplexity: 15`, ignora `@Composable` | `when` de teclas e tokens |
| `complexity` | `LongMethod` | `allowedLines: 80`, ignora `@Composable`/`@Preview` | Telas Compose são longas por natureza |
| `complexity` | `LongParameterList` | 8 em função, 10 em construtor, ignora `@Composable` | Composables recebem estado e callbacks |
| `complexity` | `TooManyFunctions` | ignora `@Preview` | |
| `exceptions` | `TooGenericExceptionCaught` | só nomes `_`, `ignore…`, `expected…`, `boundary…` | `catch` genérico só em fronteira e com intenção explícita |
| `naming` | `FunctionNaming` | ignora `@Composable` | Composables em PascalCase |
| `naming` | `TopLevelPropertyNaming` | constantes em PascalCase | Cores e dimensões do design system |
| `style` | `MagicNumber` | ativo; fora de testes, `designsystem` e `.kts` | Num app de matemática, número solto é constante sem nome |
| `style` | `UnusedPrivateFunction` | ignora `@Preview` | |
| `style` | `WildcardImport`, `NewLineAtEndOfFile`, `MaxLineLength` | desligadas | Cobertas pelo ktlint |

Os nomes de chave da 2.0 mudaram em relação à 1.23 (ex.: `threshold` → `allowedComplexity`,
`functionThreshold` → `allowedFunctionParameters`, `UnusedPrivateMember` → `UnusedPrivateFunction`). Com
`validation: true`, um nome antigo reprova o build em vez de ser ignorado em silêncio.

Suprimir num ponto só: `@Suppress("MagicNumber")` (nome da regra), com um comentário do porquê.

### Baseline

Não há baseline hoje. A spec 00 criou uma com 2 entradas (stubs legados), e a spec 01 apagou os stubs e o arquivo.
`./gradlew detektBaseline` regrava `config/detekt/baseline.xml`, mas **só para código legado a ser apagado**:
achado novo se corrige na causa.

### Fontes
- https://detekt.dev/docs/intro
- https://detekt.dev/docs/introduction/configurations/
- https://detekt.dev/docs/introduction/baseline/
- https://detekt.dev/docs/introduction/reporting/
- https://detekt.dev/docs/rules/complexity/
- https://detekt.dev/docs/rules/style/
- https://kt.academy/article/ak-static-analysis
- https://www.baeldung.com/kotlin/detekt-static-code-analysis
- https://medium.com/@ipek.birinci8/what-is-detekt-dc1df0e2cb61

---

## Avisos do compilador Kotlin como erro

```kotlin
// CodeQualityConventionPlugin.kt
tasks.withType<KotlinCompilationTask<*>>().configureEach {
    compilerOptions.allWarningsAsErrors.set(warningsAsErrors) // quality.warningsAsErrors
}
```

`quality.warningsAsErrors=true` no `gradle.properties` desde a spec 01. Vale para produção e testes.

Armadilhas encontradas:
- O compilador K2 **não** avisa variável local não usada. Para testar a trava, use uma API `@Deprecated`.
- Com a trava ligada, `Dispatchers.setMain`/`resetMain` exigem `@OptIn(ExperimentalCoroutinesApi::class)`, e o
  K2 avisa o retorno não usado de `runCatching`.

---

## [Android Lint](https://developer.android.com/studio/write/lint)

### Como está ligado

```kotlin
// build-logic/convention/src/main/kotlin/AndroidLintConventionPlugin.kt
lint {
    abortOnError = true
    checkDependencies = true
    warningsAsErrors = lintWarningsAsErrors      // quality.lintWarningsAsErrors
    htmlReport = true; xmlReport = true; sarifReport = true
    lintConfig = rootProject.file("config/lint/lint.xml")
    disable += setOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion", "OldTargetApi")
}
```

O plugin configura `com.android.application` e `com.android.library` (o que estiver aplicado) e põe o
`lintDebug` dentro do `qualityCheck`.

As quatro regras desligadas mudam de resultado com a **data e a rede**, não com o código: versões novas chegam
pelo Dependabot, e subir o `targetSdk` é decisão explícita (o `targetSdk` segue 36 com `compileSdk` 37).

### Severidades: `config/lint/lint.xml`

```xml
<lint>
  <!-- Strings visíveis precisam existir em en e pt-BR. -->
  <issue id="MissingTranslation" severity="error" />
  <issue id="HardcodedText" severity="error" />
</lint>
```

Para mudar uma regra, acrescente `<issue id="…" severity="error|warning|ignore" />`. Com
`lintWarningsAsErrors=true`, qualquer aviso já reprova; `ignore` só com motivo no comentário.

Relatório: `app/build/reports/lint-results-debug.html`. `:app:assembleDebug` continua obrigatório na verificação,
porque erros de merge de manifest e recursos só aparecem no assemble.

Armadilha: com a trava ligada, `UnusedResources` reprova resource morto (a spec 01 apagou o `colors.xml` do
template e o `locales_config.xml` manual; o `generateLocaleConfig = true` do `:app` gera o locale config).

---

## Cobertura com JaCoCo

### Como está ligado

`persistentcalculator.android.coverage` liga `enableUnitTestCoverage` no build type `debug` e registra duas tarefas:

| Tarefa | O que faz |
|---|---|
| `jacocoDebugUnitTestReport` | Roda `testDebugUnitTest` e gera HTML + XML em `app/build/reports/jacoco/jacocoDebugUnitTestReport/` |
| `jacocoDebugCoverageVerification` | Gera o relatório e reprova abaixo dos mínimos |

Classes lidas das saídas do AGP 9 (Kotlin embutido: `intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes`)
e das versões anteriores (`tmp/kotlin-classes/debug`). Ficam de fora as classes geradas, que não têm teste a
escrever: `R`, `BuildConfig`, `Manifest`, `*_Impl` (Room), `ComposableSingletons`, `*Preview*`, `$serializer`
(kotlinx.serialization) e módulos Koin (`*Module*Kt*`).

### Mínimos

Dois níveis, somados:

```properties
# gradle.properties: mínimo global de linhas (0.0 = só mede)
quality.minLineCoverage=0.0
```

```kotlin
// app/build.gradle.kts: mínimo por pacote (cada pacote que casar precisa do mínimo sozinho)
coverageRules {
    // Motor de expressões (spec 02): Kotlin puro, regra crítica.
    packageLineCoverage.put("com.br.persistentcalculator.core.expression*", 0.90)
}
```

O padrão é de nome de pacote do JaCoCo: `…expression*` cobre o pacote e os subpacotes. Spec nova com regra
crítica acrescenta a linha dela aqui (ex.: o motor de gráficos da spec 10).

### Fontes
- https://docs.gradle.org/current/userguide/jacoco_plugin.html
- https://proandroiddev.com/mastering-jacoco-with-agp-8-5-pursuit-of-code-coverage-d3f57c0587a3
- https://canopas.com/android-code-coverage-using-jacoco-6639a1fc4293
- https://gist.github.com/shubhendras11/d366717985ca5eae776bfbb153c5d1a0

---

## Hooks git

O projeto usa **hooks git versionados** em `.githooks/`, não o framework [pre-commit](https://pre-commit.com/)
(que exigiria Python e um `.pre-commit-config.yaml`). Ative uma vez por clone:

```bash
PersistentCalculator/scripts/setup-git-hooks.sh   # git config core.hooksPath PersistentCalculator/.githooks
```

| Hook | Quando roda | O que faz |
|---|---|---|
| `pre-commit` | Há `.kt`/`.kts` de `PersistentCalculator/` staged | Tira as mudanças não staged da árvore, roda `ktlintFormat` e `detekt`, re-adiciona os staged formatados e devolve as não staged. Funciona com `git add -p` |
| `pre-push` | Os commits enviados mexem em algo além de `.md`, `.kiro/` e `docs/` | Recusa se houver mudança não commitada; roda `ktlintFormat` (se corrigir algo, pede o commit `style: ktlintFormat`); roda `qualityCheck testDebugUnitTest jacocoDebugCoverageVerification :app:assembleDebug` |

Como a CI só roda no PR da epic para a `main`, **o pre-push é a verificação dos PRs das specs**: nunca use
`--no-verify`. Se o pre-commit não conseguir devolver as mudanças não staged, elas ficam em
`.git/pre-commit-unstaged.diff` (aplique com `git apply --3way`, resolva e apague o arquivo).

---

## CI

`.github/workflows/ci-validation.yml` (na raiz do repositório git) roda em PR para a `main` e manualmente
(`workflow_dispatch`), com JDK 21 e `gradle/actions/setup-gradle`:

| Job | Comando |
|---|---|
| `quality` | `./gradlew qualityCheck` |
| `build` | `./gradlew testDebugUnitTest jacocoDebugCoverageVerification :app:assembleDebug` |

Os dois publicam os relatórios como artefato mesmo em falha. O Dependabot (`.github/dependabot.yml`) atualiza
catálogo, wrapper e actions toda semana, em grupos (`kotlin`, `androidx`, `quality`, `test`), com PRs para a epic.

---

## Não adotado (registro de estudo)

| Ferramenta | Situação |
|---|---|
| [Compose Stability Analyzer](https://proandroiddev.com/compose-stability-analyzer-real-time-stability-insights-for-jetpack-compose-1399924a0a64) | Não aplicado. Candidato quando houver tela com recomposição a medir (marco M4, spec 11). |
| Framework [pre-commit](https://pre-commit.com/) | Substituído pelos hooks versionados em `.githooks/`, sem dependência de Python. |
| Pacote de regras de Compose no detekt (`io.nlopez.compose.rules:detekt`) | As mesmas regras rodam pelo ktlint; carregar nos dois duplicaria achados. |
| `detekt-formatting` / wrapper do ktlint no detekt | O estilo é só do ktlint. |
