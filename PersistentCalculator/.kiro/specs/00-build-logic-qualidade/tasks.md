# 00 — Build-logic e fundamentos de qualidade — Tarefas

- [x] 1. Pré-condição: confirmar com o autor o destino do WIP sem commit (`ordem-de-execucao.md` §0) e partir de `main` limpa. Rodar `./gradlew :app:assembleDebug testDebugUnitTest` e anotar o estado inicial (sucesso/falha, número de testes) para comparar no fim.
- [x] 2. Catálogo: acrescentar ao `libs.versions.toml` as versões e bibliotecas do design (detekt, ktlint, ktlintGradle, composeRules, jacoco, AGP e kotlin-gradle-plugin-api como bibliotecas, aliases `persistentcalculator-*`). Pesquisar as versões estáveis atuais (D1: alpha do detekt só se a estável não suportar Kotlin 2.2/AGP 9) (R1.4).
- [x] 3. Criar `build-logic/` (`settings.gradle.kts` lendo o catálogo, `gradle.properties`, `convention/build.gradle.kts`, `ProjectExtensions.kt`, `QualityProperties.kt`) e incluí-lo em `settings.gradle.kts` (R1.1–R1.3). Verificar: `./gradlew help` configura sem erro.
- [x] 4. `CodeQualityConventionPlugin` (detekt + ktlint + regras Compose + `allWarningsAsErrors` por propriedade + `KTLINT_STAGED_FILES` + `qualityCheck`) (R2). Reescrever `config/detekt/detekt.yml` (R5.1) e criar `.editorconfig` (R5.2). Adicionar `quality.warningsAsErrors=false` e `quality.lintWarningsAsErrors=false` ao `gradle.properties` com comentário apontando para a spec 01.
- [x] 5. `AndroidLintConventionPlugin` (R3) + `config/lint/lint.xml` mínimo.
- [x] 6. `AndroidCoverageConventionPlugin` (R4). Verificar que `jacocoDebugUnitTestReport` gera relatório **não vazio** com `ArithmeticEngine`/`TrigonometricFunctions` e sem classes geradas.
- [x] 7. Limpar o build antigo: remover do `app/build.gradle.kts` o bloco `detekt {}`, `detektProjectBaseline`, `tasks.withType<Detekt>`, os `detektPlugins(...)` e os imports do detekt; remover do `build.gradle.kts` raiz os plugins com versão literal; aplicar no `app` os três plugins pelo catálogo; apagar `app/detekt-baseline.xml` e `app/config/detekt/` (R5.3, R5.4).
- [x] 8. Normalizar o código: `./gradlew ktlintFormat`; corrigir à mão o que o ktlint não corrige; rodar `detekt` e `lintDebug` e corrigir o mecânico. O que restar de código legado que a spec 01 apaga vai para `config/detekt/baseline.xml` (`./gradlew detektBaseline`), com a lista no PR (R5.5). **Nenhuma mudança de comportamento.**
- [x] 9. Pre-commit: `.githooks/pre-commit` (executável) e `scripts/setup-git-hooks.sh` (R6). Testar os três cenários do design.
- [x] 10. CI e Dependabot em `../.github/` (R7). Validar o YAML (`actionlint` se disponível, ou leitura contra a documentação).
- [x] 11. Documentação: `docs/build-logic.md` + ponteiro em `docs/CONFIGURE_QUALITY_TOOLS.md`; `.gitignore` com `build-logic/build`, `build-logic/.gradle`, `.kotlin/` (R8).
- [x] 12. Testes da trava (design, "Testes / verificações mínimas") numa branch descartável; registrar as saídas no PR.
- [x] 13. Verificação final: `./gradlew qualityCheck testDebugUnitTest jacocoDebugUnitTestReport :app:assembleDebug --rerun-tasks` duas vezes; comparar com o estado inicial da task 1 (mesmo número de testes, todos verdes).

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md) (os itens de UI/ViewModel não se aplicam a esta spec; marcar como "n/a").

- [x] `build-logic` incluído; os três plugins (`persistentcalculator.code.quality`, `.android.lint`, `.android.coverage`) aplicados no `:app` pelo catálogo; nenhuma versão literal de plugin de qualidade nos `build.gradle.kts`.
- [x] `./gradlew qualityCheck` roda ktlint (com regras Compose ativas: comprovar com um achado de exemplo removido em seguida), detekt e `lintDebug`, e fica verde.
- [x] `app/build.gradle.kts` sem nenhuma configuração de detekt/ktlint; um único baseline do detekt (ou nenhum); entradas do baseline listadas no PR e todas em arquivos que a spec 01 apaga ou reescreve.
- [x] Travas testadas: violação de estilo e de complexidade reprovam; `-Pquality.ignoreFailures=true` não reprova; `-Pquality.warningsAsErrors=true` reprova com um aviso real.
- [x] `jacocoDebugUnitTestReport` gera HTML/XML não vazios, sem classes geradas.
- [x] Hook de pre-commit testado nos três cenários (formatação aplicada, falha de detekt aborta, commit sem Kotlin não chama o Gradle).
- [x] CI `ci-validation` verde no último commit do PR, com os artefatos de relatório publicados; `dependabot.yml` presente.
- [x] Mesmo número de testes antes e depois, todos verdes; nenhum comportamento do app mudou (diff de `src/main` só de formatação/imports, conferido no PR).
- [x] `docs/build-logic.md` explica plugins, tarefas, propriedades, hook e como adicionar módulo.
