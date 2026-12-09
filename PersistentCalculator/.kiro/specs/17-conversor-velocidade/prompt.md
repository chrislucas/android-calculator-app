# Prompt de execução — Spec 17-conversor-velocidade

Cole o texto abaixo no chat do Kiro:

---

Execute a spec **Conversor de unidades: velocidade e menu lateral** do projeto PersistentCalculator, localizada em `.kiro/specs/17-conversor-velocidade/`.

1. **Leia antes de qualquer código:**
   - o steering, em `.kiro/steering/*.md` (em especial `arquitetura.md` §4, §5 e §6);
   - `.kiro/specs/README.md` e `.kiro/specs/criterios-de-aceite.md`;
   - `requirements.md`, `design.md` e `tasks.md` desta spec;
   - a spec 13 (barra da calculadora), a spec 04 (`core.datastore`, painel ao lado na tela larga) e a spec 08 (regras de pilha no `AppNavHost`).

   Confira no `.kiro/specs/ordem-de-execucao.md` que a spec 14 está mergeada; se não estiver, pare e me avise.
2. **Prepare:**
   - crie a branch `feat/17-conversor-velocidade` a partir da `main` atualizada;
   - confira que os hooks estão ativos: `git config core.hooksPath` deve ser `PersistentCalculator/.githooks`.
3. **Execute `tasks.md` em ordem**, uma task por vez:
   - as tasks 1 e 2 são TDD: commit do teste antes ou junto do código;
   - marque `- [x]` só depois de verificar;
   - faça commits em conventional commits, em pt-BR, cada um compilando.
4. **Verifique ao final:**
   - `./gradlew ktlintFormat`;
   - depois, `./gradlew qualityCheck unitTests coverageVerification :app:assembleDebug`, com BUILD SUCCESSFUL e o total de testes anotado;
   - o roteiro no emulador da task 11.
5. **Atualize `.kiro/specs/ordem-de-execucao.md`** (status em §6, desvios, histórico).
6. **Abra UM PR contra a `main`** com `gh pr create --base main`, só com todos os critérios marcados. Push sem `--no-verify`. Não peça review do Copilot: pergunte antes.
7. **Relatório final:** o que mudou, verificação com o número de testes, o que ficou sem verificar e os desvios.

Observações: a regra de conversão é uma divisão única sobre frações exatas (design D3); não use `Double`. Os testes existentes que tocavam o botão de gráficos passam a abrir o menu lateral (o de histórico fica); se algum precisar mudar a asserção, e não só o caminho até a tela, pare e consulte o autor.

---
