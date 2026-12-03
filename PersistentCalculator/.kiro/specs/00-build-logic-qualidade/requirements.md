# 00 — Build-logic e fundamentos de qualidade — Requisitos

## Introdução

Antes de qualquer funcionalidade, o projeto ganha os **fundamentos de qualidade**: um build incluído `build-logic` com *convention plugins* que aplicam, de forma padronizada a qualquer módulo, **análise estática** (detekt), **estilo e formatação** (ktlint + regras de Compose), **Android Lint** e **cobertura de testes**, além de `.editorconfig`, baseline único, hook de pre-commit e CI no GitHub Actions.

Hoje a configuração está espalhada no `app/build.gradle.kts` (detekt 1.23 com plugins 2.0-alpha misturados, `detekt-formatting` duplicando o ktlint, dois arquivos de baseline, um deles com caminho quebrado `${rootProject.layout.projectDirectory}config/…`) e no `build.gradle.kts` raiz (plugins com versão literal). Esta spec centraliza tudo no `build-logic`, tendo como modelo o [`CodeQualityConventionPlugin`](https://github.com/chrislucas/android-event-scheduler/blob/main/AndroidEventScheduler/build-logic/convention/src/main/kotlin/CodeQualityConventionPlugin.kt) do AndroidEventScheduler.

Nenhuma funcionalidade do app muda. O código existente só é **formatado e limpo** para passar nos verificadores.

## Requisitos

### R1 — Build incluído `build-logic`
**User story:** como dev, quero as regras de build num só lugar para que todo módulo, atual ou futuro, herde a mesma configuração.
1. O projeto SHALL ter `build-logic/` incluído em `settings.gradle.kts` por `pluginManagement { includeBuild("build-logic") }`.
2. `build-logic/settings.gradle.kts` SHALL reutilizar o catálogo `../gradle/libs.versions.toml` (fonte única de versões).
3. O módulo `build-logic/convention` SHALL usar `kotlin-dsl`, alvo JVM compatível com o JDK do daemon (21), e declarar os plugins no bloco `gradlePlugin { plugins { … } }` com ids prefixados por `persistentcalculator.`.
4. Nenhuma versão de plugin de qualidade SHALL ficar literal em `build.gradle.kts`; todas vêm do catálogo.

### R2 — Convention plugin de qualidade de código (`persistentcalculator.code.quality`)
1. SHALL aplicar o **detekt** com `buildUponDefaultConfig = true`, `config/detekt/detekt.yml` compartilhado, baseline opcional em `config/detekt/baseline.xml`, fontes `src/` (main, test, androidTest), exclusão de `build/` e `generated/`, relatórios HTML, SARIF e checkstyle.
2. SHALL aplicar o **ktlint** (plugin `org.jlleitschuh.gradle.ktlint`) com a versão do motor lida do catálogo (`ktlint`), modo Android, exclusão de `build/`, e o conjunto de regras de Compose (`io.nlopez.compose.rules:ktlint`) via `ktlintRuleset`.
3. SHALL configurar o compilador Kotlin com `allWarningsAsErrors` controlado pela propriedade Gradle `quality.warningsAsErrors` (nesta spec, `false`; a spec 01 liga).
4. SHALL respeitar `-Pquality.ignoreFailures=true` (relata sem reprovar; só para adoção gradual). O padrão é reprovar.
5. O ktlint SHALL cobrir também os scripts `.kts` da raiz e o `build-logic`: a raiz aplica o plugin de qualidade, e o `ktlintCheck`/`ktlintFormat` da raiz dependem dos do `build-logic`. Não há filtro por arquivo: o `ktlintFormat` do ktlint-gradle 14.x ignora filtros (`KTLINT_STAGED_FILES` e `-PinternalKtlintGitFilter` testados, sem efeito).
6. SHALL registrar a tarefa agregadora `qualityCheck` (grupo `verification`) que depende de `ktlintCheck` e `detekt`.

### R3 — Convention plugin de Android Lint (`persistentcalculator.android.lint`)
1. SHALL configurar o bloco `lint` de módulos `com.android.application` e `com.android.library`: `abortOnError = true`, `checkDependencies = true`, relatórios HTML, XML e SARIF, `lintConfig = config/lint/lint.xml` se existir.
2. `warningsAsErrors` SHALL ser controlado pela propriedade `quality.lintWarningsAsErrors` (nesta spec, `false`; a spec 01 liga).
3. As regras que dependem da data/rede SHALL ficar desligadas: `NewerVersionAvailable`, `GradleDependency`, `AndroidGradlePluginVersion` (as atualizações chegam pelo Dependabot, R7.4).
4. SHALL ligar `:app:lintDebug` à tarefa `qualityCheck` do módulo.

### R4 — Convention plugin de cobertura (`persistentcalculator.android.coverage`)
1. SHALL habilitar `enableUnitTestCoverage` no build type `debug` e registrar `jacocoDebugUnitTestReport` (HTML + XML) que depende de `testDebugUnitTest`, excluindo classes geradas (`R`, `BuildConfig`, `Manifest`, `*ComposableSingletons*`, `*Preview*`, `*_Impl` do Room, `*$serializer` do kotlinx-serialization).
2. SHALL registrar `jacocoDebugCoverageVerification` com cobertura mínima de linhas lida de `quality.minLineCoverage` (padrão `0.0`: só relatório nesta spec). Specs seguintes podem subir o mínimo por pacote.

### R5 — Configuração compartilhada e limpeza
1. `config/detekt/detekt.yml` SHALL ser reescrito para a versão do detekt adotada (nomes de propriedades válidos, `config.validation: true`), **sem** a seção `formatting` (estilo é do ktlint) e com limites sensatos (`CyclomaticComplexMethod` 15, não 1), regras ajustadas para Compose (`FunctionNaming` e `LongParameterList` ignorando `@Composable`, `UnusedPrivateFunction` ignorando `@Preview`).
2. `.editorconfig` SHALL existir na raiz do projeto Gradle com as regras do ktlint e das regras de Compose (`max_line_length = 140`, `ktlint_function_naming_ignore_when_annotated_with = Composable`, vírgula final permitida, indentação 2 em YAML/TOML/XML/MD).
3. SHALL existir **um único** baseline do detekt (`config/detekt/baseline.xml`), e só se houver achados legados que não convém corrigir agora. `app/detekt-baseline.xml` e `app/config/detekt/baseline.xml` SHALL ser removidos.
4. O `app/build.gradle.kts` SHALL perder todo bloco `detekt {}`, `detektProjectBaseline`, `tasks.withType<Detekt>` e as dependências `detektPlugins(...)`; o `build.gradle.kts` raiz SHALL perder os plugins detekt/ktlint com versão literal.
5. O código existente SHALL ser normalizado com `ktlintFormat`. Achados do detekt e do Lint SHALL ser corrigidos quando a correção for mecânica (imports curinga, imports não usados, nomes); o que depender de reescrever código legado que a spec 01 vai apagar pode ir para o baseline, com a lista no PR.

### R6 — Pre-commit
1. SHALL existir `.githooks/pre-commit` que, para os `.kt`/`.kts` staged dentro de `PersistentCalculator/`, tira temporariamente as mudanças não staged (diff reverso), roda `ktlintFormat` e `detekt`, re-adiciona os arquivos staged e devolve as mudanças não staged, como o hook oficial do ktlint-gradle; assim só o conteúdo staged é formatado e commitado (funciona com `git add -p`); aborta o commit se algo falhar.
2. SHALL existir `scripts/setup-git-hooks.sh` que ativa o hook com `git config core.hooksPath PersistentCalculator/.githooks` (a raiz do git é o diretório pai). O hook é opcional por dev.
3. O hook SHALL ser rápido quando nada Kotlin está staged (sai com 0 sem chamar o Gradle).

### R7 — CI
1. SHALL existir `../.github/workflows/ci-validation.yml` (raiz do repositório git) com `defaults.run.working-directory: PersistentCalculator`, disparado **só** em PR para `main` (o PR da `epic/calculadora-final`) e `workflow_dispatch`, para economizar CI, com `concurrency` que cancela execuções antigas do mesmo ref.
2. Job `quality`: `./gradlew qualityCheck` (ktlint, detekt, `lintDebug`), com upload dos relatórios como artefato mesmo em falha.
3. Job `build`: `./gradlew testDebugUnitTest jacocoDebugUnitTestReport :app:assembleDebug`, com upload dos relatórios de teste e cobertura. Não gera APK assinado.
4. SHALL existir `../.github/dependabot.yml` para o ecossistema `gradle` (diretório `/PersistentCalculator`, cobrindo o catálogo e o `build-logic`) e `github-actions`, semanal, com grupos `kotlin`, `androidx`, `quality`, `test`.
5. Ambos os jobs SHALL usar JDK 21 (Temurin) e `gradle/actions/setup-gradle` (cache e validação do wrapper).

### R7.1 — Pre-push (verificação local no lugar da CI)
1. SHALL existir `.githooks/pre-push` que roda `ktlintFormat` e, se algo mudou, aborta o push pedindo o commit da correção. Em seguida SHALL rodar `qualityCheck testDebugUnitTest jacocoDebugUnitTestReport :app:assembleDebug` e abortar se falhar.
2. SHALL pular a verificação quando os commits enviados só alteram `.md`, `.kiro/` ou `docs/`, e SHALL recusar o push com mudanças não commitadas em `PersistentCalculator/`.
3. O Dependabot SHALL abrir PRs na `epic/calculadora-final` (`target-branch`).

### R8 — Documentação
1. `docs/CONFIGURE_QUALITY_TOOLS.md` SHALL ser atualizado (ou substituído por `docs/build-logic.md` referenciado por ele) explicando: os convention plugins e o que cada um aplica, as tarefas (`qualityCheck`, `ktlintFormat`, `detekt`, `detektBaseline`, `lintDebug`, `jacocoDebugUnitTestReport`), as propriedades `quality.*`, como ativar o hook e como adicionar um módulo novo.
