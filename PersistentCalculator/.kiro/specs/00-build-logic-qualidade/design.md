# 00 — Build-logic e fundamentos de qualidade — Design

## Estrutura criada

```
PersistentCalculator/
├── build-logic/
│   ├── settings.gradle.kts            # repositórios + versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }
│   ├── gradle.properties              # org.gradle.parallel=true, org.gradle.caching=true, org.gradle.configuration-cache=true
│   └── convention/
│       ├── build.gradle.kts           # `kotlin-dsl`; implementation(detekt, ktlint-gradle); compileOnly(AGP, kotlin-gradle-plugin-api)
│       └── src/main/kotlin/
│           ├── CodeQualityConventionPlugin.kt       # persistentcalculator.code.quality
│           ├── AndroidLintConventionPlugin.kt       # persistentcalculator.android.lint
│           ├── AndroidCoverageConventionPlugin.kt   # persistentcalculator.android.coverage
│           └── com/br/persistentcalculator/buildlogic/
│               ├── ProjectExtensions.kt             # val Project.libs; fun Project.booleanProperty(name, default)
│               └── QualityProperties.kt             # const val das propriedades quality.*
├── config/
│   ├── detekt/detekt.yml              # reescrito (R5.1)
│   ├── detekt/baseline.xml            # só se necessário (R5.3)
│   └── lint/lint.xml                  # severidades do Lint (opcional, começa mínimo)
├── .editorconfig
├── .githooks/pre-commit
├── scripts/setup-git-hooks.sh
└── docs/build-logic.md                # R8
../.github/
├── workflows/ci-validation.yml
└── dependabot.yml
```

## Decisões

| # | Decisão | Motivo |
|---|---|---|
| D1 | **detekt 2.0 alpha** (`dev.detekt`, mesma linha do AndroidEventScheduler) | API baseada em `Property`, suporte ao Kotlin 2.2+ e ao AGP 9. O detekt 1.23.x embute o compilador Kotlin 2.0 e não entende sintaxe nova. **Plano B**: se a alpha do momento quebrar com o AGP/Kotlin do projeto, usar `io.gitlab.arturbosch.detekt` 1.23.8 (o JDK 21 do projeto o suporta) e registrar no PR |
| D2 | Regras de Compose pelo **ktlint** (`io.nlopez.compose.rules:ktlint` via `ktlintRuleset`), não pelo detekt | Evita depender da compatibilidade do plugin de detekt das regras Compose com a alpha; estilo inteiro num só verificador |
| D3 | `detekt-formatting` e `detekt-rules-ktlint-wrapper` **removidos** | Duplicavam o ktlint; achados em dobro |
| D4 | Cada módulo aplica os plugins **explicitamente** (`plugins { id("persistentcalculator.code.quality") }`), não `subprojects {}` na raiz | Compatível com *configuration cache* e *isolated projects*; na spec 01, o plugin `persistentcalculator.android.application` aplica os três automaticamente, então módulo novo já nasce verificado (desvio do AndroidEventScheduler, que usa `subprojects`) |
| D5 | Travas de aviso (`quality.warningsAsErrors`, `quality.lintWarningsAsErrors`) criadas **desligadas** em `gradle.properties` | O código legado tem stubs (`TODO()`, expressão sem uso em `InfixToPostfixConverter`) que a spec 01 apaga; ligar agora obrigaria reescrever código que vai sumir. A 01 liga as duas |
| D6 | Cobertura com **JaCoCo** (o que `docs/CONFIGURE_QUALITY_TOOLS.md` já previa) sobre o `enableUnitTestCoverage` do AGP | Sem plugin extra; exclusões explícitas. Kover fica como alternativa se as exclusões ficarem frágeis |
| D7 | Hook de git nativo (`.githooks`) em vez do framework pre-commit.com | Sem dependência de Python; mesmo padrão do AndroidEventScheduler |
| D8 | Compose Stability Analyzer fica **fora** desta spec | Útil, mas é análise de desempenho; candidato a spec própria quando houver telas reais |

## Catálogo (`gradle/libs.versions.toml`)

Acrescentar (versões estáveis atuais, conferidas na execução):

```toml
[versions]
detekt = "2.0.0-alpha.x"        # D1
ktlint = "1.x.x"                # motor
ktlintGradle = "14.x.x"         # plugin org.jlleitschuh.gradle.ktlint
composeRules = "0.x.x"          # io.nlopez.compose.rules
jacoco = "0.8.x"

[libraries]
detekt-gradlePlugin = { group = "dev.detekt", name = "detekt-gradle-plugin", version.ref = "detekt" }
ktlint-gradlePlugin = { group = "org.jlleitschuh.gradle", name = "ktlint-gradle", version.ref = "ktlintGradle" }
android-gradlePlugin = { group = "com.android.tools.build", name = "gradle", version.ref = "agp" }
kotlin-gradlePluginApi = { group = "org.jetbrains.kotlin", name = "kotlin-gradle-plugin-api", version.ref = "kotlin" }
compose-rules-ktlint = { group = "io.nlopez.compose.rules", name = "ktlint", version.ref = "composeRules" }

[plugins]
persistentcalculator-code-quality = { id = "persistentcalculator.code.quality" }
persistentcalculator-android-lint = { id = "persistentcalculator.android.lint" }
persistentcalculator-android-coverage = { id = "persistentcalculator.android.coverage" }
```

Os aliases de plugins sem versão permitem `alias(libs.plugins.persistentcalculator.code.quality)` no `app/build.gradle.kts`.

## `build-logic/convention/build.gradle.kts`

```kotlin
plugins { `kotlin-dsl` }
group = "com.br.persistentcalculator.buildlogic"
kotlin { jvmToolchain(21) }   // ou compilerOptions.jvmTarget alinhado ao daemon
dependencies {
    implementation(libs.detekt.gradlePlugin)       // aplicados por pluginManager.apply → precisam estar no runtime
    implementation(libs.ktlint.gradlePlugin)
    compileOnly(libs.android.gradlePlugin)         // o AGP real vem do projeto
    compileOnly(libs.kotlin.gradlePluginApi)       // KotlinCompilationTask
}
gradlePlugin {
    plugins {
        register("codeQuality") { id = "persistentcalculator.code.quality"; implementationClass = "CodeQualityConventionPlugin" }
        register("androidLint") { id = "persistentcalculator.android.lint"; implementationClass = "AndroidLintConventionPlugin" }
        register("androidCoverage") { id = "persistentcalculator.android.coverage"; implementationClass = "AndroidCoverageConventionPlugin" }
    }
}
```

## `CodeQualityConventionPlugin` (esqueleto)

Baseado no plugin do AndroidEventScheduler, com três mudanças: regras Compose no ktlint (D2), `allWarningsAsErrors` por propriedade (D5) e a tarefa `qualityCheck`.

```kotlin
class CodeQualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        val ignoreFailures = booleanProperty(QualityProperties.IGNORE_FAILURES, default = false)
        val warningsAsErrors = booleanProperty(QualityProperties.WARNINGS_AS_ERRORS, default = false)

        pluginManager.apply("dev.detekt")
        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            rootProject.file("config/detekt/detekt.yml").takeIf(File::exists)?.let { config.setFrom(it) }
            rootProject.file("config/detekt/baseline.xml").takeIf(File::exists)?.let { baseline.set(it) }
            source.setFrom(files("src"))
            this.ignoreFailures.set(ignoreFailures)
            parallel.set(true)
        }
        tasks.withType<Detekt>().configureEach {
            exclude("**/build/**", "**/generated/**")
            reports { html.required.set(true); sarif.required.set(true); checkstyle.required.set(true) }
        }

        pluginManager.apply("org.jlleitschuh.gradle.ktlint")
        extensions.configure<KtlintExtension> {
            version.set(libs.findVersion("ktlint").get().requiredVersion)
            android.set(true)
            this.ignoreFailures.set(ignoreFailures)
            filter { exclude { it.file.path.contains("/build/") }; stagedFilesFilter()?.let { staged -> include { it.file.canonicalPath in staged } } }
        }
        dependencies.add("ktlintRuleset", libs.findLibrary("compose-rules-ktlint").get())

        tasks.withType<KotlinCompilationTask<*>>().configureEach {
            compilerOptions.allWarningsAsErrors.set(warningsAsErrors)
        }

        tasks.register("qualityCheck") {
            group = "verification"
            description = "Roda ktlint, detekt e (em módulos Android) o Lint."
            dependsOn("ktlintCheck", "detekt")
        }
    }
}
```

> Nomes exatos de classes/pacotes do detekt 2.0 (`dev.detekt.gradle.Detekt`, `dev.detekt.gradle.extensions.DetektExtension`) mudam entre alphas: confira na versão adotada.

## `AndroidLintConventionPlugin`

```kotlin
class AndroidLintConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        val configureLint: Lint.() -> Unit = {
            abortOnError = true
            checkDependencies = true
            warningsAsErrors = booleanProperty(QualityProperties.LINT_WARNINGS_AS_ERRORS, default = false)
            htmlReport = true; xmlReport = true; sarifReport = true
            rootProject.file("config/lint/lint.xml").takeIf(File::exists)?.let { lintConfig = it }
            disable += setOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
        }
        pluginManager.withPlugin("com.android.application") {
            extensions.configure<ApplicationExtension> { lint(configureLint) }
            tasks.named("qualityCheck") { dependsOn("lintDebug") }   // se o code.quality estiver aplicado
        }
        pluginManager.withPlugin("com.android.library") {
            extensions.configure<LibraryExtension> { lint(configureLint) }
        }
    }
}
```

A ligação com `qualityCheck` usa `tasks.matching { it.name == "qualityCheck" }.configureEach { … }` para não depender da ordem de aplicação dos plugins.

## `AndroidCoverageConventionPlugin`

- `extensions.configure<ApplicationExtension> { buildTypes.getByName("debug").enableUnitTestCoverage = true }`.
- `pluginManager.apply("jacoco")`; `jacoco { toolVersion = libs.versions.jacoco }`.
- `tasks.register<JacocoReport>("jacocoDebugUnitTestReport")`: `dependsOn("testDebugUnitTest")`; `executionData` = `build/outputs/unit_test_code_coverage/debugUnitTest/*.exec`; `classDirectories` = `build/intermediates/built_in_kotlinc/debug/**` e `build/intermediates/javac/debug/**` filtrados pela lista de exclusões (R4.1); `sourceDirectories` = `src/main/java`, `src/main/kotlin`. **Confira os caminhos de intermediários na versão do AGP** (mudam entre versões): o teste da task 6 valida que o relatório não sai vazio.
- `tasks.register<JacocoCoverageVerification>("jacocoDebugCoverageVerification")` com `limit { counter = "LINE"; minimum = quality.minLineCoverage }`.

## `.editorconfig`

```ini
root = true

[*]
charset = utf-8
end_of_line = lf
insert_final_newline = true
trim_trailing_whitespace = true
indent_style = space
indent_size = 4

[*.{kt,kts}]
max_line_length = 140
ij_kotlin_allow_trailing_comma = true
ij_kotlin_allow_trailing_comma_on_call_site = true
ktlint_code_style = android_studio
ktlint_function_naming_ignore_when_annotated_with = Composable
# compose-rules: modificadores e previews
compose_allowed_composition_locals = LocalSpacing
compose_preview_public_only_if_multi_preview = true

[*.{yml,yaml,json,xml,md,toml}]
indent_size = 2
```

## `config/detekt/detekt.yml` (pontos principais)

Partir do arquivo do AndroidEventScheduler (já em nomes 2.x) e ajustar:
- `complexity.CyclomaticComplexMethod.allowedComplexity: 15`, `ignoreAnnotated: ['Composable']` (o valor atual, `threshold: 1`, reprova qualquer `if`).
- `complexity.LongMethod.allowedLines: 80` ignorando `Composable`/`Preview`.
- `complexity.LongParameterList`: funções 8, construtores 10, ignorando `Composable`.
- `style.MagicNumber`: **ativo**, com `ignorePropertyDeclaration`, `ignoreCompanionObjectPropertyDeclaration`, `ignoreAnnotated: ['Preview', 'Composable']` e `excludes: ['**/test/**', '**/androidTest/**', '**/designsystem/**']`. Num app de matemática, número solto em regra é sinal de constante sem nome.
- `style.WildcardImport`, `style.NewLineAtEndOfFile`, `style.MaxLineLength`: **desligados** (são do ktlint).
- `naming.FunctionNaming`: `ignoreAnnotated: ['Composable']`, `excludes` de teste (nomes com crase).
- `exceptions.TooGenericExceptionCaught`: permitido só em fronteiras (`allowedExceptionNameRegex`).
- Remover `formatting:` e `build: maxIssues` (o gate é o próprio detekt).

## Pre-commit (`.githooks/pre-commit`)

```bash
#!/usr/bin/env bash
set -euo pipefail
repo_root="$(git rev-parse --show-toplevel)"
project_dir="$repo_root/PersistentCalculator"
staged=$(git diff --cached --name-only --diff-filter=ACMR -- 'PersistentCalculator/*.kt' 'PersistentCalculator/*.kts' || true)
[ -z "$staged" ] && exit 0
list_file="$(mktemp)"; trap 'rm -f "$list_file"' EXIT
while IFS= read -r path; do echo "$repo_root/$path"; done <<< "$staged" > "$list_file"
(cd "$project_dir" && KTLINT_STAGED_FILES="$list_file" ./gradlew --quiet ktlintFormat && ./gradlew --quiet detekt)
while IFS= read -r path; do git add "$repo_root/$path"; done <<< "$staged"
```

Observação: o `git add` após formatar re-adiciona o arquivo inteiro. Quem usa *staging* parcial (`git add -p`) deve saber disso; está documentado em `docs/build-logic.md`.

## CI (`../.github/workflows/ci-validation.yml`)

```yaml
name: ci-validation
on:
  pull_request: { branches: [main] }   # só o PR da epic/calculadora-final
  workflow_dispatch:
concurrency: { group: ci-${{ github.ref }}, cancel-in-progress: true }
defaults: { run: { working-directory: PersistentCalculator } }
jobs:
  quality:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '21' }
      - uses: gradle/actions/setup-gradle@v4
      - run: ./gradlew qualityCheck
      - if: always()
        uses: actions/upload-artifact@v4
        with: { name: quality-reports, path: PersistentCalculator/**/build/reports/ }
  build:
    runs-on: ubuntu-latest
    steps:
      - (mesmos passos de setup)
      - run: ./gradlew testDebugUnitTest jacocoDebugUnitTestReport :app:assembleDebug
      - if: always()
        uses: actions/upload-artifact@v4
        with: { name: test-and-coverage-reports, path: PersistentCalculator/app/build/reports/ }
```

Fixe as actions na versão principal estável do momento (o Dependabot mantém).

## Decisões de UseCase
Nenhuma: spec de build.

## Testes / verificações mínimas
- `./gradlew qualityCheck` verde no código atual (após `ktlintFormat` e correções).
- Teste da trava: introduzir de propósito um import curinga e um `fun` com complexidade > 15 numa branch descartável → `ktlintCheck`/`detekt` reprovam (registrar no PR e desfazer).
- `-Pquality.ignoreFailures=true` relata e não reprova (registrar saída no PR).
- `-Pquality.warningsAsErrors=true` faz um aviso conhecido reprovar a compilação (registrar e desfazer).
- `jacocoDebugUnitTestReport` gera HTML com as classes de `core` (não vazio) e sem `R`/`BuildConfig`/`ComposableSingletons`.
- Hook: commit com um `.kt` mal formatado é formatado e entra formatado; commit só de `.md` não chama o Gradle.
- CI rodou verde no PR desta spec antes da mudança de política. A partir daí, pre-push testado em 5 cenários: só `.md` pulado; árvore suja recusada; formatação corrigida e push parado; push verde; detekt bloqueia.

## Riscos
- detekt 2.0 alpha mudar nomes de API/propriedades: fixar a versão exata, `config.validation: true` acusa propriedade inválida.
- Caminhos de classes compiladas do AGP 9 para o JaCoCo: validar que o relatório não sai vazio.
- O working tree atual tem WIP sem commit: ver `ordem-de-execucao.md` §0 antes de começar.
