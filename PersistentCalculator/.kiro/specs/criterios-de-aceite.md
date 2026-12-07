# Critérios de aceite gerais: quando uma spec está bem implementada

> Valem para **toda** spec e somam-se à seção `## Critérios de aceite` do `tasks.md` de cada uma. Cada item é marcado `[x]` só **depois de verificado** (rodando o comando/teste ou lendo o código), nunca presumido. Item que não puder ser verificado fica `[ ]` com `(não verificado: motivo)` e é declarado no PR; só é aceitável quando a ressalva faz sentido (ex.: fluidez de gesto em aparelho real).

Copie este checklist para o corpo do PR, na seção "Critérios gerais".

## 1. Escopo
- [ ] Todo requisito `Rn.m` do `requirements.md` está implementado **e** coberto por pelo menos um teste. O PR traz o mapeamento requisito → teste.
- [ ] Todas as tasks e todos os critérios específicos do `tasks.md` estão `[x]`.
- [ ] As dependências da spec (`ordem-de-execucao.md` §1/§3) estavam mergeadas antes de começar.
- [ ] Desvios do `design.md` listados no PR, cada um com o motivo. Nenhum requisito cortado sem aviso.
- [ ] Nada fora do escopo foi acrescentado "enquanto estava ali".

## 2. Arquitetura (`steering/arquitetura.md`)
- [ ] Pacotes no lugar certo (`app`, `core.*`, `feature.<nome>.{data,domain,presentation,navigation,di}`); nenhuma feature importa outra; `core` não importa `feature`/`app`.
- [ ] `domain` e `core.expression` sem `android.*`, `R`, Compose, Room ou Koin (conferido por busca: `grep -rn "import android" app/src/main/java/com/br/persistentcalculator/core/expression`).
- [ ] Fluxo `ViewModel → Repository`; repositório por interface no domínio, implementação `internal` em `data`. UseCase só quando a regra é compartilhada por 2+ ViewModels (justificado no `design.md`); nenhum UseCase de delegação pura.
- [ ] Módulo Koin novo registrado em `app.AppModules` e coberto pelo `KoinModulesVerificationTest` (`verify`); tipos do framework nas `extraTypes`. Nenhum Hilt/Dagger no projeto (busca por `hilt`/`dagger` vazia).
- [ ] Destino novo de navegação registrado **só** no `AppNavHost`.

## 3. Presentation (MVVM + MVI)
- [ ] ViewModel estende `ViewModel` direto, sem base nem helpers compartilhados.
- [ ] `UiState` é `sealed class` em `StateFlow`; `UiEvent` é `sealed interface`; `UiEffect` é `sealed interface` one-shot via `Channel(BUFFERED).receiveAsFlow()`; efeito nunca vai no estado.
- [ ] Telas grandes usam famílias `sealed` aninhadas com handler exaustivo; sem `else ->` sobre `sealed` e sem `@Suppress` de complexidade.
- [ ] Dispatcher, `TimeProvider` e `IdProvider` injetados; nada de `Dispatchers.*`, `System.currentTimeMillis()` ou `UUID.randomUUID()` dentro de regra.
- [ ] Estado que precisa sobreviver à morte do processo está no `SavedStateHandle` (testado).
- [ ] Conteúdo Compose stateless `(uiState, onEvent)`; efeitos coletados uma vez com `CollectEffects`.

## 4. UI, textos e acessibilidade
- [ ] Todo `@Composable` visual novo tem `@Preview` privada por estado relevante, dentro do `PersistentCalculatorTheme`, nos dois temas (`@PreviewLightDark`).
- [ ] Nenhuma cor fixa fora de `core.designsystem`: cores por `CalculatorTheme.colors` (busca de `steering/arquitetura.md` §5.4 vazia); papel novo com contraste testado nas duas paletas.
- [ ] Nenhum texto literal na UI; strings novas em `values/strings.xml` (en) **e** `values-pt-rBR/strings.xml`; texto com variável por resource formatado/`plurals`.
- [ ] Erros de domínio viram `@StringRes`; nenhum `e.message` na tela.
- [ ] Todo elemento interativo tem `testTag` (constante em `SemanticsTags`) e, quando aplicável, `contentDescription` falado e `role`.
- [ ] Alvos de toque ≥ 48 dp; cor nunca é a única pista.
- [ ] Layout funciona com fonte grande (200%) e em paisagem (rolagem, `maxLines`, `autoSize`/redução do texto do visor).

## 5. Testes
- [ ] Testes mínimos do `design.md` existem, com nomes ``given … when … then …`` em inglês, sem Turbine.
- [ ] Regras puras feitas com TDD quando a task pede (histórico de commits mostra teste antes ou junto).
- [ ] Testes de tela Robolectric com tela alta (`w411dp-h891dp`) e espera (`waitUntil`) antes da primeira asserção quando há I/O.
- [ ] Pelo menos um teste ponta a ponta com a `MainActivity` cobrindo a integração da spec com o app real (a partir da spec 03).
- [ ] Nenhum teste existente enfraquecido para passar; se mudou, o PR explica.
- [ ] Testes determinísticos: rodam verdes duas vezes seguidas.

## 6. Qualidade e build
- [ ] `./gradlew ktlintFormat` e depois `./gradlew ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug --rerun-tasks` → **BUILD SUCCESSFUL**. O PR traz o número total de testes e de falhas.
- [ ] Nenhum `@Suppress` novo sem justificativa no código e no PR; nenhuma regra do detekt/Lint desligada e nenhuma entrada nova no baseline para a spec passar.
- [ ] Todo commit compila (`git rebase --exec "cd PersistentCalculator && ./gradlew :app:compileDebugUnitTestKotlin -q" origin/epic/calculadora-final`).
- [ ] Dependência nova com versão exata no `libs.versions.toml`, estável quando existir, justificada no PR.

## 7. Documentação
- [ ] `ordem-de-execucao.md` §6 atualizado (status, data, branch/PR, desvios); dependências diferentes corrigidas em §1–§4 e no `README.md` das specs.
- [ ] Decisão de arquitetura nova registrada no steering.

## 8. PR
- [ ] Uma branch → **um** PR contra `epic/calculadora-final`; sem push em `main` nem na epic, sem merge.
- [ ] Antes do PR: `git fetch && git rebase origin/epic/calculadora-final`; nenhum marcador de conflito em nenhum commit; nenhuma string/tag duplicada.
- [ ] Pre-push verde no **último** push (hooks ativos, sem `--no-verify`). A CI só roda no PR da epic para a `main`.
- [ ] Review do Copilot pedido **somente se o autor autorizou**, e apontamentos tratados na seção "Revisão e correções" (ou registro de que não houve revisão).

## Modelo de corpo de PR

```markdown
## Resumo (por requisito)
- R1 … → arquivos/testes
## Critérios de aceite da spec
(checklist do tasks.md, marcado)
## Critérios gerais
(checklist deste documento, marcado; itens não verificados com o motivo)
## Verificação
- ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug --rerun-tasks: verde, N testes, 0 falhas
- Checagem por commit: K commits compilam isoladamente
## Desvios do design
## Não verificado (aparelho) + roteiro manual
## Revisão e correções
```
