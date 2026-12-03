# build-logic: qualidade de código

O `build-logic/` é um *included build* (`settings.gradle.kts` → `pluginManagement { includeBuild("build-logic") }`)
com os **convention plugins** de qualidade. A configuração de ferramenta fica num lugar só, e cada módulo apenas aplica os plugins pelo catálogo:

```kotlin
// app/build.gradle.kts (e todo módulo novo)
plugins {
    alias(libs.plugins.persistentcalculator.code.quality)
    alias(libs.plugins.persistentcalculator.android.lint)     // só em módulo Android
    alias(libs.plugins.persistentcalculator.android.coverage) // só em módulo Android
}
```

As versões vêm de `gradle/libs.versions.toml`, que o `build-logic` também lê. Nenhum `build.gradle.kts` tem versão literal de ferramenta de qualidade.

## Plugins

| Plugin | O que aplica |
|---|---|
| `persistentcalculator.code.quality` | **detekt** (`dev.detekt`, 2.0 alpha: a 1.23.x não entende Kotlin 2.2) com `config/detekt/detekt.yml` sobre o padrão, e `config/detekt/baseline.xml` se existir. Analisa `src/` inteiro (main, test e androidTest). **ktlint** (`org.jlleitschuh.gradle.ktlint`) no estilo `android_studio`, com as regras de Compose (`io.nlopez.compose.rules:ktlint`). **Avisos do Kotlin como erro** por propriedade. Registra a tarefa `qualityCheck`. |
| `persistentcalculator.android.lint` | Bloco `lint` dos módulos Android: `abortOnError`, `checkDependencies`, relatórios HTML/XML/SARIF, `config/lint/lint.xml` e `warningsAsErrors` por propriedade. Desliga as regras que dependem da data/rede (`NewerVersionAvailable`, `GradleDependency`, `AndroidGradlePluginVersion`), porque as atualizações chegam pelo Dependabot. Liga `lintDebug` ao `qualityCheck`. |
| `persistentcalculator.android.coverage` | JaCoCo nos testes unitários `debug` (`enableUnitTestCoverage`). Registra `jacocoDebugUnitTestReport` (HTML + XML, sem classes geradas: `R`, `BuildConfig`, `ComposableSingletons`, `*Preview*`, `*_Impl` do Room, `$serializer`, módulos Koin) e `jacocoDebugCoverageVerification`. |

O estilo (indentação, imports, vírgula final, tamanho de linha de 140) é do **ktlint**, configurado no `.editorconfig`. As regras equivalentes do detekt ficam desligadas para não haver duplicação.

## Tarefas

| Comando | Para quê |
|---|---|
| `./gradlew qualityCheck` | ktlint + detekt + `lintDebug`: o mesmo que o job `quality` da CI. |
| `./gradlew ktlintFormat` | Corrige o estilo automaticamente. Rode antes de `qualityCheck`. |
| `./gradlew detekt` | Só a análise estática. Relatórios em `app/build/reports/detekt/`. |
| `./gradlew detektBaseline` | Regrava `config/detekt/baseline.xml` com os achados atuais. **Só para código legado** a ser apagado; achado novo se corrige. |
| `./gradlew :app:lintDebug` | Android Lint. Relatório em `app/build/reports/lint-results-debug.html`. |
| `./gradlew jacocoDebugUnitTestReport` | Roda `testDebugUnitTest` e gera `app/build/reports/jacoco/jacocoDebugUnitTestReport/html/index.html`. |
| `./gradlew jacocoDebugCoverageVerification` | Reprova se a cobertura de linhas ficar abaixo de `quality.minLineCoverage`. |

Verificação completa antes de um PR: `./gradlew ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug`.

## Propriedades (`gradle.properties` ou `-P`)

| Propriedade | Padrão | Efeito |
|---|---|---|
| `quality.ignoreFailures` | `false` | `true`: ktlint e detekt relatam, mas não reprovam. Só para adoção gradual ou investigação. |
| `quality.warningsAsErrors` | `false` (a spec 01 liga) | `true`: qualquer aviso do compilador Kotlin reprova (`allWarningsAsErrors`). |
| `quality.lintWarningsAsErrors` | `false` (a spec 01 liga) | `true`: qualquer aviso do Android Lint reprova. |
| `quality.minLineCoverage` | `0.0` | Cobertura mínima de linhas (0.0 a 1.0) para `jacocoDebugCoverageVerification`. |

## Baseline do detekt

`config/detekt/baseline.xml` é o **único** baseline. Hoje ele lista 2 achados em stubs do WIP (`domain/model/Operation.kt` e `data/storage/OperationKeyValueStorage.kt`) que a spec 01 apaga. Quando ela apagar os stubs, o baseline deve ficar vazio e ser removido.

## Pre-commit (opcional, por dev)

```bash
PersistentCalculator/scripts/setup-git-hooks.sh   # git config core.hooksPath PersistentCalculator/.githooks
```

O hook `.githooks/pre-commit` faz o seguinte:
- Se nenhum `.kt`/`.kts` de `PersistentCalculator/` estiver staged, sai na hora, sem chamar o Gradle.
- Caso contrário, roda `ktlintFormat` **só nesses arquivos**: a lista vai pela variável `KTLINT_STAGED_FILES`, que o plugin de qualidade lê.
- Depois roda `detekt`. Se falhar, aborta o commit.
- Por fim, re-adiciona os arquivos formatados.

Quem usa *staging* parcial (`git add -p`) precisa saber que o arquivo formatado volta a ser adicionado **inteiro**. Para pular o hook uma vez, use `git commit --no-verify`.

## CI e Dependabot

- `.github/workflows/ci-validation.yml`, na raiz do repositório git, roda em push e PR para `main` e manualmente.
  - Job `quality`: `qualityCheck`.
  - Job `build`: `testDebugUnitTest jacocoDebugUnitTestReport :app:assembleDebug`.
  - Os dois usam JDK 21 e `gradle/actions/setup-gradle`, e publicam os relatórios como artefato mesmo em falha.
- `.github/dependabot.yml` faz atualização semanal do catálogo, do wrapper e das actions, com grupos `kotlin`, `androidx`, `quality` e `test`.

## Adicionar um módulo novo

1. `include(":novo")` em `settings.gradle.kts`.
2. No `build.gradle.kts` do módulo, aplicar `persistentcalculator.code.quality`. Se for Android, aplicar também `.android.lint` e `.android.coverage`.
3. Nada mais: config do detekt, `.editorconfig`, `lint.xml` e propriedades são compartilhados. O `qualityCheck` da raiz (`./gradlew qualityCheck`) roda em todos os módulos que aplicam o plugin.

## Arquivos

```text
build-logic/
├── settings.gradle.kts            # lê ../gradle/libs.versions.toml
└── convention/
    ├── build.gradle.kts           # registra os três plugins
    └── src/main/kotlin/
        ├── CodeQualityConventionPlugin.kt
        ├── AndroidLintConventionPlugin.kt
        ├── AndroidCoverageConventionPlugin.kt
        └── com/br/persistentcalculator/buildlogic/{QualityProperties,ProjectExtensions}.kt
config/detekt/{detekt.yml,baseline.xml}
config/lint/lint.xml
.editorconfig
.githooks/pre-commit
scripts/setup-git-hooks.sh
```
