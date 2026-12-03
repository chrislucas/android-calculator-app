# 04 — Modo científico — Requisitos

## Introdução

Liga o teclado científico (hoje só visual) ao motor: funções trigonométricas e suas **inversas**, logaritmos, potências, raízes, fatorial, valor absoluto e as constantes **π, e, eˣ** pedidas no comentário original. Acrescenta o modo de ângulo **DEG/RAD** e a tecla **2nd/INV**, ambos persistidos em DataStore, assim como a visibilidade do painel científico.

## Requisitos

### R1 — Teclas científicas
1. O painel científico SHALL ter: `2nd`, `DEG/RAD`, `sin`, `cos`, `tan`, `ln`, `log`, `√`, `x²`, `xʸ`, `1/x`, `|x|`, `n!`, `π`, `e`, `eˣ`.
2. Com `2nd` ativo, SHALL trocar: `sin → sin⁻¹`, `cos → cos⁻¹`, `tan → tan⁻¹`, `ln → eˣ`, `log → 10ˣ`, `√ → x²` e `x² → √`, com rótulo e descrição falada atualizados. `2nd` SHALL voltar a inativo depois de uma tecla de função (comportamento "uma vez"); tocar de novo em `2nd` também desliga.
3. Função SHALL inserir `nome(` (ex.: `sin(`), com multiplicação implícita quando vier depois de operando (`2` + `sin` → `2sin(`).
4. `x²` SHALL inserir `^2`; `xʸ` SHALL inserir `^`; `1/x` SHALL inserir `^(−1)` (aplica ao operando à esquerda); `|x|` SHALL inserir `abs(`; `n!` SHALL inserir `!`; `eˣ` SHALL inserir `e^(`; `10ˣ` SHALL inserir `10^(`. Teclas pós-fixas (`x²`, `1/x`, `n!`) SHALL ser ignoradas sem operando à esquerda.
5. **Apagar** SHALL remover um nome de função inteiro com seu parêntese (`sin(` sai de uma vez).

### R2 — Modo de ângulo
1. O modo (`DEG`/`RAD`) SHALL ser mostrado no visor e alternado pela tecla; a prévia SHALL ser recalculada na hora ao alternar.
2. O modo SHALL ser passado ao `ExpressionEngine` pelo ViewModel (`EvaluationContext(angleMode)`).
3. O padrão SHALL ser `DEG` (uso mais comum em calculadoras de bolso), registrado como decisão.

### R3 — Persistência de preferências
1. `core.datastore` SHALL prover um único `DataStore<Preferences>` (arquivo `calculator_settings`).
2. `CalculatorPreferencesRepository` (interface no domínio da feature, implementação em `data`), injetado **direto** no `CalculatorViewModel` (sem UseCase: só delegação), SHALL ler/gravar `angleMode` e `isScientificPanelVisible`, expondo `Flow<CalculatorPreferences>`.
3. Enquanto as preferências não forem lidas, a tela SHALL mostrar `CalculatorUiState.Loading` (sem piscar o modo errado).
4. Falha de leitura SHALL usar os padrões (`DEG`, painel fechado) e registrar no log, sem travar a calculadora.

### R4 — Layout
1. Em retrato, o painel científico SHALL aparecer acima do teclado básico com animação de expandir/recolher (`AnimatedVisibility`).
2. Em paisagem (ou largura ≥ 600 dp), o painel SHALL ficar **ao lado** do teclado básico, sempre visível (skill `adaptive`).
3. Todas as teclas com `testTag`, descrição falada (`sin⁻¹` = "arco seno"/"inverse sine") e alvo ≥ 48 dp.
