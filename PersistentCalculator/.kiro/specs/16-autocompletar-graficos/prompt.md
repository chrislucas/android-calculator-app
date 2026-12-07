# Prompt de execução — Spec 16-autocompletar-graficos

Cole o texto abaixo no chat do Kiro:

---

Execute a spec **Autocompletar no campo de função do gráfico** do projeto PersistentCalculator, localizada em `.kiro/specs/16-autocompletar-graficos/`.

1. **Leia antes de qualquer código:**
   - o steering, em `.kiro/steering/*.md` (em especial `arquitetura.md` §5.3, textos e notação das funções);
   - `.kiro/specs/README.md` e `.kiro/specs/criterios-de-aceite.md`;
   - `requirements.md`, `design.md` e `tasks.md` desta spec;
   - a spec 11 (R1.2, chips de inserção).

   Confira no `.kiro/specs/ordem-de-execucao.md` que a spec 14 e o PR #26 estão mergeados; se não estiverem, pare e me avise.
2. **Prepare:**
   - crie a branch `feat/16-autocompletar-graficos` a partir da `main` atualizada;
   - confira que os hooks estão ativos: `git config core.hooksPath` deve ser `PersistentCalculator/.githooks`.
3. **Execute `tasks.md` em ordem**, uma task por vez:
   - a task 1 é TDD: commit do teste antes ou junto do código;
   - marque `- [x]` só depois de verificar;
   - faça commits em conventional commits, em pt-BR, cada um compilando.
4. **Verifique ao final:**
   - `./gradlew ktlintFormat`;
   - depois, `./gradlew qualityCheck unitTests coverageVerification :app:assembleDebug`, com BUILD SUCCESSFUL e o total de testes anotado;
   - o roteiro no emulador da task 4.
5. **Atualize `.kiro/specs/ordem-de-execucao.md`** (status em §6, desvios, histórico).
6. **Abra UM PR contra a `main`** com `gh pr create --base main`, só com todos os critérios marcados. Push sem `--no-verify`. Não peça review do Copilot: pergunte antes.
7. **Relatório final:** o que mudou, verificação com o número de testes, o que ficou sem verificar e os desvios.

Observações: o estado das sugestões é de UI (design D2). Se algo pedir mudança no motor, no ViewModel ou no `GraphUiState`, pare e consulte o autor.

---
