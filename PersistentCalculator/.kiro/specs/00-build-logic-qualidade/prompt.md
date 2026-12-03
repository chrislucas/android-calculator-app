# Prompt de execução — Spec 00-build-logic-qualidade

Cole o texto abaixo no chat do Kiro:

---

Execute a spec **Build-logic e fundamentos de qualidade** do projeto PersistentCalculator, localizada em `.kiro/specs/00-build-logic-qualidade/`.

1. **Leia antes de qualquer código**: `.kiro/steering/produto.md`, `.kiro/steering/arquitetura.md`, `.kiro/steering/fluxo-de-trabalho.md`, `.kiro/specs/README.md`, `.kiro/specs/ordem-de-execucao.md` (em especial a §0, sobre o trabalho sem commit) e `requirements.md`, `design.md` e `tasks.md` desta spec. Use como modelo o `build-logic` do AndroidEventScheduler: https://github.com/chrislucas/android-event-scheduler/tree/main/AndroidEventScheduler/build-logic.
2. **Prepare**: se o working tree tiver mudanças sem commit, **pare e me pergunte** o que fazer com elas. Depois crie a branch `chore/00-build-logic-qualidade` a partir de `epic/calculadora-final` atualizada e confira que os hooks estão ativos (`git config core.hooksPath` = `PersistentCalculator/.githooks`; senão rode `PersistentCalculator/scripts/setup-git-hooks.sh`). A raiz do git é o diretório pai (`android-calculator-app/`); os comandos Gradle rodam em `PersistentCalculator/`.
3. **Execute `tasks.md` em ordem**, uma task por vez. Para cada uma: implemente, rode o que a task manda verificar e só então marque `- [x]` no próprio `tasks.md`. Commits por assunto (conventional commits em pt-BR: `build(build-logic): …`, `chore(qualidade): …`, `ci: …`, `docs: …`), cada commit compilando.
4. **Não mude comportamento do app**: nesta spec o código de `src/` só recebe formatação, imports e correções mecânicas. O que for reescrita de código legado fica para a spec 01 (use o baseline do detekt e liste as entradas no PR).
5. **Versões**: pesquise as versões estáveis atuais (web) de detekt, ktlint, ktlint-gradle, compose-rules e JaCoCo em vez de assumir; siga a decisão D1 do design para o detekt e registre a versão escolhida e o motivo.
6. **Verifique** ao final: `./gradlew qualityCheck testDebugUnitTest jacocoDebugUnitTestReport :app:assembleDebug --rerun-tasks` → BUILD SUCCESSFUL, duas vezes. Não diga que terminou sem ter rodado.
7. **Atualize `.kiro/specs/ordem-de-execucao.md`** §6 (status, data, branch/PR, desvios) e o histórico, se algo diferiu.
8. **Abra UM PR** (push da branch — o **pre-push** roda a verificação completa; nunca use `--no-verify` — + `gh pr create --base epic/calculadora-final`) só com todos os critérios de aceite marcados e o pre-push verde (a CI só roda no PR da epic para a `main`). O corpo segue o modelo de `criterios-de-aceite.md` e traz as saídas dos testes da trava (task 12). **Não** peça o review do Copilot por conta própria: pergunte ao autor antes.
9. **Relatório final** (curto): o que foi feito por requisito, versões escolhidas, resultado da verificação, entradas do baseline, o que não pôde ser verificado e desvios do design.

Observações específicas desta spec: os nomes de classes do detekt 2.0 mudam entre alphas, confira a API da versão escolhida. Valide que o relatório do JaCoCo não sai vazio (os caminhos de intermediários do AGP 9 mudam). Use a skill `agp-9-upgrade` se o AGP 9 atrapalhar algum plugin.

---
