# Prompt de execução — Spec 18-conversor-armazenamento-dados

Cole o texto abaixo no chat do Kiro:

---

Execute a spec **Conversor de unidades: armazenamento de dados** do projeto PersistentCalculator, localizada em `.kiro/specs/18-conversor-armazenamento-dados/`.

1. **Leia antes de qualquer código:**
   - o steering, em `.kiro/steering/*.md`;
   - `.kiro/specs/README.md` e `.kiro/specs/criterios-de-aceite.md`;
   - `requirements.md`, `design.md` e `tasks.md` desta spec;
   - a spec 17 inteira (esta só acrescenta uma categoria sobre ela, com o item no menu lateral).

   Confira no `.kiro/specs/ordem-de-execucao.md` que a spec 17 está mergeada; se não estiver, pare e me avise.
2. **Prepare:**
   - crie a branch `feat/18-conversor-armazenamento-dados` a partir da `main` atualizada;
   - confira que os hooks estão ativos: `git config core.hooksPath` deve ser `PersistentCalculator/.githooks`.
3. **Execute `tasks.md` em ordem**, uma task por vez:
   - a task 1 é TDD: commit do teste antes ou junto do código;
   - marque `- [x]` só depois de verificar;
   - faça commits em conventional commits, em pt-BR, cada um compilando.
4. **Verifique ao final:**
   - `./gradlew ktlintFormat`;
   - depois, `./gradlew qualityCheck unitTests coverageVerification :app:assembleDebug`, com BUILD SUCCESSFUL e o total de testes anotado;
   - o roteiro no emulador da task 6.
5. **Atualize `.kiro/specs/ordem-de-execucao.md`** (status em §6, desvios, histórico).
6. **Abra UM PR contra a `main`** com `gh pr create --base main`, só com todos os critérios marcados. Push sem `--no-verify`. Não peça review do Copilot: pergunte antes.
7. **Relatório final:** o que mudou, verificação com o número de testes, o que ficou sem verificar e os desvios.

Observações: esta spec não deve mudar `UnitConverter` nem `ConverterViewModel` (R2). Se a categoria nova exigir mudança em algum dos dois, pare e consulte o autor: é sinal de que a base da spec 17 precisa de ajuste, e isso vira um fix separado.

---
