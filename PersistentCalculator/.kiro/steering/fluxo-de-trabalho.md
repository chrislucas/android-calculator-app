---
inclusion: always
---

# Fluxo de trabalho: specs, branches, PRs e verificação

> Regras de **processo**. As regras de código ficam em [`arquitetura.md`](./arquitetura.md); o escopo do produto, em [`produto.md`](./produto.md); o plano, em [`.kiro/specs/`](../specs/README.md).

## 0. Uma spec → uma branch → um PR

- Cada spec tem `requirements.md` (o quê), `design.md` (como), `tasks.md` (checklist) e `prompt.md` (prompt pronto para colar no Kiro).
- A spec só termina quando **todas** as tasks e os **critérios de aceite** do `tasks.md` estão `[x]`, somados aos critérios gerais de [`criterios-de-aceite.md`](../specs/criterios-de-aceite.md). Marque `[x]` só **depois de verificar** (rodar o teste/comando ou ler o código). O que não puder ser verificado fica `[ ]` com `(não verificado: motivo)` e vai para o PR.
- Branch `feat/<nn-nome-da-spec>` (ou `chore/…` para a 00) a partir de `origin/epic/calculadora-final` → commits por camada (conventional commits em pt-BR: `feat`, `fix`, `test`, `docs`, `chore`, `build`, `refactor` + escopo) → **um** PR contra `epic/calculadora-final`.
- **Branches:** `main` recebe só o PR final da `epic/calculadora-final`. As specs são mergeadas na epic.
- Push da branch da spec e abertura do PR da spec (contra a epic) estão autorizados. Push em `main` ou na epic, `--force`, merge, PRs extras e review do Copilot exigem confirmação do autor.

## 0.1 CI só no PR para a `main` (projeto de estudo: economizar CI)

- O workflow `ci-validation` roda **só** em PR para a `main` (o PR da `epic/calculadora-final`) e manualmente (`workflow_dispatch`). Os PRs das specs **não** rodam CI.
- Por isso, a verificação é **local e obrigatória**, feita pelo hook `.githooks/pre-push`. Ative com `PersistentCalculator/scripts/setup-git-hooks.sh` (configura `core.hooksPath`). **Nunca** use `git push --no-verify`.
- O pre-push roda `ktlintFormat`. Se ele corrigir algo, o push para e pede o commit `style: ktlintFormat`. Depois roda `qualityCheck testDebugUnitTest jacocoDebugUnitTestReport :app:assembleDebug`, que é o mesmo que a CI.
- O hook pula a verificação quando os commits enviados só mexem em `.md`, `.kiro/` ou `docs/`. Ele recusa o push se houver mudança não commitada em `PersistentCalculator/`.
- Uma spec dependente só começa com as dependências **mergeadas** (`ordem-de-execucao.md`).

## 1. Verificação antes do PR

O repositório git tem raiz **um nível acima** do projeto Gradle (`android-calculator-app/`). Os comandos Gradle rodam em `PersistentCalculator/`:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug
```

→ **BUILD SUCCESSFUL**. O projeto não tem flavors. ktlint, detekt, a trava de avisos e o Lint vêm dos convention plugins do `build-logic` (spec 00) e **reprovam** o build. `:app:assembleDebug` é obrigatório porque o merge de manifest/recursos só aparece no assemble.

Formatar antes: `./gradlew ktlintFormat`. Relatórios: `app/build/reports/{detekt,ktlint,lint-results-debug.html}`.

### 1.1 Todo commit compila
Cada commit compila produção e testes (para `git bisect`, `revert` e `cherry-pick` funcionarem). Camada que só compila junto da seguinte vai no mesmo commit (membro novo de `sealed` + ramo no `when`; parâmetro novo + chamadas; string nova + código que a usa). Antes do PR, da raiz do git:

```bash
git rebase --exec "cd PersistentCalculator && ./gradlew :app:compileDebugUnitTestKotlin -q" origin/epic/calculadora-final
```

## 2. TDD onde há regra

Motor de expressões (02, 09), motor de gráficos (10), helpers de domínio e UseCases (quando existirem): **teste primeiro**, depois o código. A task diz quando.

## 3. Review do PR

- Review do Copilot **só com autorização do autor**: perguntar antes de pedir, a cada PR (a autorização não vale para o PR seguinte). Avaliar cada apontamento; corrigir os procedentes (com teste quando couber) e registrar na seção "Revisão e correções" do PR, inclusive os recusados com o motivo.
- PR de **bug** traz: Sintoma, Causa raiz, Correção, Verificação.

## 4. Paralelização

Specs de correntes diferentes (`ordem-de-execucao.md` §2) podem rodar em paralelo em **git worktrees** isoladas (`git worktree add ../pc-<spec> -b feat/<spec> origin/epic/calculadora-final`). Conflitos esperados são triviais (pontos de agregação: `AppNavHost`, `SemanticsTags`, `strings.xml` ×2, `libs.versions.toml`): resolva mantendo os dois lados. Specs da mesma corrente (mesmo ViewModel/tela) são sempre sequenciais.

## 5. Dependências

- Versões **exatas** e estáveis no `libs.versions.toml` (alpha/beta só com motivo registrado no `design.md`). Verifique a versão estável atual na data da execução em vez de assumir.
- Atualizações chegam pelo Dependabot (`../.github/dependabot.yml`, criado na spec 00). PR do Dependabot segue o fluxo normal; depreciação nova é corrigida no próprio PR.
- Kotlin, KSP e plugins do Kotlin sobem juntos.

## 6. Manter o plano vivo

Ao concluir cada spec, atualizar `.kiro/specs/ordem-de-execucao.md` §6 (status, data, branch/PR, desvios) e, se uma dependência real diferiu do previsto, corrigir §1–§4 e a tabela do `README.md` das specs.
