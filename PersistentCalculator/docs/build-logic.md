# build-logic: qualidade de código

> Detalhe por ferramenta (regras, trechos de configuração, armadilhas): [`CONFIGURE_QUALITY_TOOLS.md`](./CONFIGURE_QUALITY_TOOLS.md). Room + KSP: [`room-convention-plugin.md`](./room-convention-plugin.md).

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
| `persistentcalculator.android.application` | `com.android.application` + os três plugins de qualidade abaixo. `compileSdk`/`minSdk`/`targetSdk` do catálogo (`[versions]`), Java 17, `testOptions.unitTests` com recursos Android e valores padrão (Robolectric). *Core library desugaring* (`desugar_jdk_libs`, spec 07) para usar `java.time` com `minSdk` 24. |
| `persistentcalculator.android.compose` | Compilador Compose (`org.jetbrains.kotlin.plugin.compose`), `buildFeatures.compose`, BOM e as dependências base de UI, tooling e teste de Compose. |
| `persistentcalculator.code.quality` | **detekt** (`dev.detekt`, 2.0 alpha: a 1.23.x não entende o Kotlin 2.x atual) com `config/detekt/detekt.yml` sobre o padrão, e `config/detekt/baseline.xml` se existir. Analisa `src/` inteiro (main, test e androidTest). **ktlint** (`org.jlleitschuh.gradle.ktlint`) no estilo `android_studio`, com as regras de Compose (`io.nlopez.compose.rules:ktlint`). **Avisos do Kotlin como erro** por propriedade. Registra a tarefa `qualityCheck`. |
| `persistentcalculator.android.lint` | Bloco `lint` dos módulos Android: `abortOnError`, `checkDependencies`, relatórios HTML/XML/SARIF, `config/lint/lint.xml` e `warningsAsErrors` por propriedade. Desliga as regras que dependem da data/rede (`NewerVersionAvailable`, `GradleDependency`, `AndroidGradlePluginVersion`, `OldTargetApi`), porque as atualizações chegam pelo Dependabot e subir o `targetSdk` é decisão explícita, não algo que quebra o build quando sai SDK novo. Liga `lintDebug` ao `qualityCheck`. |
| `persistentcalculator.room` | KSP (`com.google.devtools.ksp`) e plugin Gradle do Room (`androidx.room`) com `schemaDirectory("$projectDir/schemas")` (schema versionado no git, base dos testes de migração), mais `room-runtime`, `room-ktx`, `room-compiler` (via `ksp`) e `room-testing` nos testes. Os plugins entram na raiz com `apply false` (versão do catálogo) e o `build-logic` os tem como `compileOnly`. Primeiro KSP do projeto (spec 05): o Koin não usa. Desde a spec 06, `ksp.incremental=false` no `gradle.properties`: com KSP 2.3.15 e AGP 9.5.3 o incremental falhava com `Number of loaded files in snapshots differs`. Funcionamento detalhado: [`room-convention-plugin.md`](./room-convention-plugin.md). |
| `persistentcalculator.android.coverage` | JaCoCo nos testes unitários `debug` (`enableUnitTestCoverage`). Registra `jacocoDebugUnitTestReport` (HTML + XML, sem classes geradas: `R`, `BuildConfig`, `ComposableSingletons`, `*Preview*`, `*_Impl` do Room, `$serializer`, módulos Koin) e `jacocoDebugCoverageVerification`. Regras por pacote na extensão `coverageRules { packageLineCoverage.put("pacote*", 0.90) }` (cada pacote que casar precisa do mínimo sozinho). |

O estilo (indentação, imports, vírgula final, tamanho de linha de 140, imports sem uso) é do **ktlint**, configurado no `.editorconfig`. Ele cobre o `app`, os `.kts` da raiz (a raiz aplica `persistentcalculator.code.quality`) e o `build-logic` (plugin ktlint aplicado direto; o `ktlintCheck`/`ktlintFormat` da raiz dependem dos dele). As regras equivalentes do detekt ficam desligadas para não haver duplicação.

## Tarefas

| Comando | Para quê |
|---|---|
| `./gradlew qualityCheck` | ktlint + detekt + `lintDebug`: o mesmo que o job `quality` da CI. |
| `./gradlew ktlintFormat` | Corrige o estilo automaticamente. Rode antes de `qualityCheck`. |
| `./gradlew detekt` | Só a análise estática. Relatórios em `app/build/reports/detekt/`. |
| `./gradlew detektBaseline` | Regrava `config/detekt/baseline.xml` com os achados atuais. **Só para código legado** a ser apagado; achado novo se corrige. |
| `./gradlew :app:lintDebug` | Android Lint. Relatório em `app/build/reports/lint-results-debug.html`. |
| `./gradlew jacocoDebugUnitTestReport` | Roda `testDebugUnitTest` e gera `app/build/reports/jacoco/jacocoDebugUnitTestReport/html/index.html`. |
| `./gradlew jacocoDebugCoverageVerification` | Gera o relatório e reprova se a cobertura de linhas ficar abaixo de `quality.minLineCoverage` ou do mínimo de algum pacote em `coverageRules` (hoje: `core.expression*` ≥ 90%, spec 02). Roda no pre-push e na CI. |

Verificação completa antes de um PR: `./gradlew ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug`.

## Propriedades (`gradle.properties` ou `-P`)

| Propriedade | Padrão | Efeito |
|---|---|---|
| `quality.ignoreFailures` | `false` | `true`: ktlint e detekt relatam, mas não reprovam. Só para adoção gradual ou investigação. |
| `quality.warningsAsErrors` | `false` no plugin; `true` no projeto desde a spec 01 | `true`: qualquer aviso do compilador Kotlin reprova (`allWarningsAsErrors`). |
| `quality.lintWarningsAsErrors` | `false` no plugin; `true` no projeto desde a spec 01 | `true`: qualquer aviso do Android Lint reprova. |
| `quality.minLineCoverage` | `0.0` | Cobertura mínima de linhas (0.0 a 1.0) para `jacocoDebugCoverageVerification`. |

## Baseline do detekt

Não há baseline: a spec 01 apagou os stubs que o motivavam e removeu `config/detekt/baseline.xml`. O plugin só lê esse arquivo se ele existir; achado novo se corrige na causa, não vai para baseline.

## Hooks (obrigatórios neste projeto)

```bash
PersistentCalculator/scripts/setup-git-hooks.sh   # git config core.hooksPath PersistentCalculator/.githooks
```

Como a CI só roda em PR para a `main` (ver abaixo), **os hooks são a verificação de todo PR que mira outra branch**, como foram os das specs. Não use `--no-verify`.

**`.githooks/pre-commit`**: verificação rápida a cada commit.
- Se nenhum `.kt`/`.kts` de `PersistentCalculator/` estiver staged, sai na hora, sem chamar o Gradle.
- Caso contrário, tira temporariamente as mudanças **não staged** da árvore, roda `ktlintFormat` e `detekt`, re-adiciona os arquivos staged (formatados) e devolve as mudanças não staged. Assim só o conteúdo staged é formatado e commitado, inclusive com `git add -p`. Se falhar, aborta o commit.
- Se a devolução das mudanças não staged conflitar com a formatação, o diff fica salvo em `.git/pre-commit-unstaged.diff`; aplique com `git apply --3way`, resolva e apague o arquivo. Enquanto ele existir, o hook recusa novos commits, para não sobrescrever esse trabalho.
- Não há filtro por arquivo: o `ktlintFormat` do ktlint-gradle 14.x ignora filtros e formata o projeto inteiro.

**`.githooks/pre-push`**: a mesma verificação da CI, antes de qualquer push.
1. Pula se os commits enviados só mexem em `.md`, `.kiro/` ou `docs/`.
2. Recusa se houver mudança não commitada em `PersistentCalculator/`: a verificação rodaria em código diferente do enviado.
3. Roda `ktlintFormat`. Se algum arquivo mudar, para o push e pede o commit da correção (`git commit -am "style: ktlintFormat"`).
4. Roda `qualityCheck testDebugUnitTest jacocoDebugCoverageVerification :app:assembleDebug`. Se falhar, o push não acontece; relatórios em `app/build/reports/`.

## Branches, CI e Dependabot

- **Branches:** na construção do app, cada spec saiu de `epic/calculadora-final` e abriu PR **contra ela**; a epic entrou na `main` pelos PRs #16 e #21.
- **CI:** `.github/workflows/ci-validation.yml`, na raiz do repositório git, roda **só** em PR para a `main` e manualmente (`workflow_dispatch`). É um projeto de estudo, então a ideia é economizar CI.
  - Job `quality`: `qualityCheck`.
  - Job `build`: `testDebugUnitTest jacocoDebugCoverageVerification :app:assembleDebug`.
  - Os dois usam JDK 21 e `gradle/actions/setup-gradle`, e publicam os relatórios como artefato mesmo em falha.
- **Dependabot:** `.github/dependabot.yml` faz atualização semanal do catálogo, do wrapper e das actions, com grupos `kotlin`, `androidx`, `quality` e `test`. Sem `target-branch`, os PRs vão para a branch padrão (`main`) e passam pela CI. Até o PR #18 eles iam para a epic e entravam sem CI; foi assim que o Compose BOM 2026.12 quebrou o build da epic (corrigido no PR #20). O Dependabot só lê esse arquivo quando ele estiver na branch padrão.

## Adicionar um módulo novo

1. `include(":novo")` em `settings.gradle.kts`.
2. No `build.gradle.kts` do módulo, aplicar `persistentcalculator.code.quality`. Se for Android, aplicar também `.android.lint` e `.android.coverage`.
3. Nada mais: config do detekt, `.editorconfig`, `lint.xml` e propriedades são compartilhados. O `qualityCheck` da raiz (`./gradlew qualityCheck`) roda em todos os módulos que aplicam o plugin.

## Arquivos

```text
build-logic/
├── settings.gradle.kts            # lê ../gradle/libs.versions.toml
└── convention/
    ├── build.gradle.kts           # registra os seis plugins
    └── src/main/kotlin/
        ├── AndroidApplicationConventionPlugin.kt
        ├── AndroidComposeConventionPlugin.kt
        ├── CodeQualityConventionPlugin.kt
        ├── AndroidLintConventionPlugin.kt
        ├── AndroidCoverageConventionPlugin.kt
        ├── AndroidRoomConventionPlugin.kt
        └── com/br/persistentcalculator/buildlogic/{QualityProperties,CoverageExtension,ProjectExtensions}.kt
config/detekt/detekt.yml           # baseline.xml só se gerada (hoje não existe)
config/lint/lint.xml
.editorconfig
.githooks/{pre-commit,pre-push}
scripts/setup-git-hooks.sh
```
