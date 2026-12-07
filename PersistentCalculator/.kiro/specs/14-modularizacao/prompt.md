# Prompt de execução — Spec 14-modularizacao

Cole o texto abaixo no chat do Kiro:

---

Execute a spec **Modularização para medição** do projeto PersistentCalculator, localizada em `.kiro/specs/14-modularizacao/`.

1. **Leia antes de qualquer código:**
   - os três arquivos de steering: `.kiro/steering/produto.md`, `.kiro/steering/arquitetura.md` e `.kiro/steering/fluxo-de-trabalho.md`;
   - `.kiro/specs/README.md` e `.kiro/specs/criterios-de-aceite.md`;
   - `requirements.md`, `design.md` e `tasks.md` desta spec, e também os da spec 15 (`.kiro/specs/15-benchmarks-desempenho/`), que é o motivo desta;
   - `.kiro/specs/ordem-de-execucao.md`, para conferir que as specs 00 a 13 estão mergeadas.
2. **Prepare:**
   - crie a branch `refactor/14-modularizacao` a partir da `main` atualizada. A epic já foi encerrada; esta spec mira a `main` direto, e o PR roda a CI.
   - confira que os hooks estão ativos: `git config core.hooksPath` deve ser `PersistentCalculator/.githooks`; se não for, rode `PersistentCalculator/scripts/setup-git-hooks.sh`.
3. **Execute `tasks.md` em ordem**, uma task por vez:
   - mova arquivos com `git mv`, um módulo por commit, para preservar o histórico;
   - **não mude o conteúdo** de nenhum teste nem a visibilidade de nenhuma declaração;
   - rode a verificação completa ao fim de cada task e marque `- [x]` só depois disso;
   - faça commits em conventional commits, em pt-BR (`refactor(modulos): …`), cada um compilando.
4. **Arquitetura:**
   - mesmos nomes de pacote;
   - Koin continua no `:app`;
   - `graph.db` continua na feature;
   - os módulos de domínio são JVM puros.

   Qualquer desvio vai para a seção "Desvios" do PR e para o `ordem-de-execucao.md` §6.
5. **Verifique ao final:**
   - `./gradlew ktlintFormat`;
   - depois, `./gradlew qualityCheck unitTests coverageVerification :app:assembleDebug --rerun-tasks`, duas vezes, com BUILD SUCCESSFUL e **925 testes**;
   - a checagem por commit, com `git rebase --exec "cd PersistentCalculator && ./gradlew compileDebugUnitTestKotlin compileTestKotlin -q" origin/main`;
   - os dois roteiros no emulador da task 6.
6. **Atualize `.kiro/specs/ordem-de-execucao.md`:**
   - o status em §6;
   - os desvios;
   - o histórico.
7. **Abra UM PR contra a `main`**, só com todos os critérios marcados:
   - faça o push sem `--no-verify`;
   - abra com `gh pr create --base main`;
   - não peça review do Copilot por conta própria: pergunte ao autor antes.
8. **Relatório final:**
   - o que foi movido;
   - o resultado da verificação, com o número de testes por módulo;
   - os tempos de build antes e depois;
   - os desvios.

Observações específicas desta spec: é refatoração pura. Se algo exigir mudar comportamento, API pública ou schema, pare e consulte o autor.

---
