# Prompt de execução — Spec 15-benchmarks-desempenho

Cole o texto abaixo no chat do Kiro:

---

Execute a spec **Benchmarks e diagnóstico de desempenho** do projeto PersistentCalculator, localizada em `.kiro/specs/15-benchmarks-desempenho/`.

1. **Leia antes de qualquer código:**
   - o steering, em `.kiro/steering/*.md`;
   - `.kiro/specs/README.md` e `.kiro/specs/criterios-de-aceite.md`;
   - `requirements.md`, `design.md` (inteiro: ele define como cada benchmark mede e com quais critérios) e `tasks.md` desta spec;
   - a spec 14;
   - `docs/tecnico/03-desenho-dos-graficos.md` §3.9 e §8, e `docs/tecnico/04-analise-de-funcoes.md` §6.

   Confira no `.kiro/specs/ordem-de-execucao.md` que a spec 14 está mergeada; se não estiver, pare e me avise.
2. **Prepare:**
   - crie a branch `feat/15-benchmarks-desempenho` a partir da `main` atualizada;
   - confira que os hooks estão ativos;
   - confira se há aparelho físico conectado (`adb devices`). Sem ele, execute só as tasks 1 a 12 e me consulte antes da 13.
3. **Execute `tasks.md` em ordem**, uma task por vez:
   - teste a instrumentação do app (seções, semente) com Robolectric antes de usá-la nos benchmarks;
   - marque `- [x]` só o que foi verificado;
   - faça commits em conventional commits, em pt-BR (`feat(benchmark): …`, `perf(app): …`), cada um compilando.
4. **Regras de medição** (design §3), sem exceção:
   - nenhum número de emulador vai para documento;
   - número que falha a validade (V1 a V6) é repetido ou marcado como instável;
   - metas não são afrouxadas: meta não atingida vira achado;
   - entradas determinísticas;
   - benchmark só pela API pública, sem abrir visibilidade.
5. **Não corrija os gargalos nesta spec.** Documente cada um como achado, com proposta e ganho esperado. As correções serão specs ou PRs próprios, medidos com esta infraestrutura.
6. **Verifique ao final:**
   - `./gradlew ktlintFormat`;
   - depois, `./gradlew qualityCheck unitTests coverageVerification :app:assembleDebug --rerun-tasks`, duas vezes, com BUILD SUCCESSFUL;
   - `run.sh --dry-run` no emulador;
   - as duas rodadas no aparelho.
7. **Atualize** o `.kiro/specs/ordem-de-execucao.md`:
   - o status em §6;
   - os desvios (versões, toque duplo, aparelho);
   - o histórico.
8. **Abra UM PR contra a `main`**, só com todos os critérios marcados:
   - faça o push sem `--no-verify`;
   - abra com `gh pr create --base main`;
   - não peça review do Copilot por conta própria: pergunte ao autor antes.

   O corpo do PR traz:
   - a ficha do aparelho;
   - o resumo das metas (atingidas e não atingidas);
   - os 3 principais achados.
9. **Relatório final:**
   - a infraestrutura criada;
   - o aparelho;
   - os números principais;
   - H1 a H8, confirmadas ou descartadas;
   - os achados por impacto;
   - o que não foi possível medir e por quê.

Observações específicas desta spec:
- A semente de dados só pode existir nos tipos de build de benchmark: prove com o `apkanalyzer`.
- O `release` continua sem R8. O R8 é medido como experimento, e ligá-lo é decisão do autor.
- Os traces do Perfetto ficam em `benchmark-results/`, fora do git.

---
