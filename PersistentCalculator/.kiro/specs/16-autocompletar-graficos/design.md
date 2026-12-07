# 16 — Autocompletar no campo de função do gráfico — Design

## 1. Onde fica cada parte

| Parte | Pacote (depois da spec 14) | Android? |
|---|---|---|
| `SuggestionCandidate`, `FunctionSuggester` (R1, R2, R5.1) | `feature.graph.domain.autocomplete`, no módulo `:feature:graph:domain` | não |
| Candidatos com textos dos resources | `feature.graph.presentation.component.SuggestionCandidates` | sim (`stringResource`) |
| Linha de sugestões | `feature.graph.presentation.component.SuggestionRow` | sim |
| Troca do fragmento | `TextFieldValue.replacingFragment` em `TextInsertion.kt` | sim (`TextFieldValue`) |

O estado das sugestões é **estado de UI**, derivado do `TextFieldValue` do campo em foco, que já vive no `FunctionInputList` (spec 11). Não passa pelo ViewModel nem pelo `GraphUiState`: o ViewModel continua recebendo só o `TextChanged`.

## 2. Domínio

```kotlin
/** Um nome que pode ser sugerido: [id] estável, [text] inserido (já no idioma) e as [keys] que casam com o fragmento. */
data class SuggestionCandidate(val id: String, val text: String, val primaryKey: String, val otherKeys: List<String>)

data class Fragment(val start: Int, val end: Int, val text: String)

object FunctionSuggester {
    const val MAX_SUGGESTIONS = 5

    /** Letras (`[a-zA-Z]`) imediatamente antes de [cursor]; null se não houver. */
    fun fragmentBefore(text: String, cursor: Int): Fragment?

    /** R1.2–R2.3: prefixo próprio, sem diferenciar maiúsculas; primário antes de outras chaves; ordem dos candidatos; limite. */
    fun suggest(fragment: Fragment, candidates: List<SuggestionCandidate>): List<SuggestionCandidate>
}
```

- **Letras do fragmento:** só `[a-zA-Z]`. `π`, `√` e `⁻¹` não fazem parte, então `sen⁻¹|` não tem fragmento e nada é sugerido depois de um nome já completo.
- **Prefixo próprio:** `key.startsWith(fragment, ignoreCase = true) && key.length > fragment.length`.
- **Chaves:** `primaryKey` é o texto sem o `(` final, no idioma (`sen`, `sen⁻¹`); `otherKeys` são todas as grafias do motor (`MathFunction.spellings`, `MathConstant.spellings`: `sin`, `asin`, `sin⁻¹`, `sqrt`, `pi`). A comparação usa a chave inteira, então `se` casa `sen` e `sen⁻¹`.
- **Ordem (R2.2):** dois grupos estáveis, os que casam pela `primaryKey` e depois os que só casam por `otherKeys`; dentro de cada grupo, a ordem de `candidates`. Depois, `take(MAX_SUGGESTIONS)`.

## 3. Candidatos

Construídos na apresentação a partir dos atalhos existentes (`InsertSnippets`, PR #26), excluindo `x` e os símbolos sem letras (`^`, `(`, `)`), e acrescentando as inversas, que não têm chip:

| id | texto en / pt-BR | origem das outras chaves |
|---|---|---|
| `sin(` | `sin(` / `sen(` | `MathFunction.SIN` |
| `cos(` | `cos(` | `MathFunction.COS` |
| `tan(` | `tan(` / `tg(` | `MathFunction.TAN` |
| `asin(` | `sin⁻¹(` / `sen⁻¹(` | `MathFunction.ASIN` |
| `acos(` | `cos⁻¹(` | `MathFunction.ACOS` |
| `atan(` | `tan⁻¹(` / `tg⁻¹(` | `MathFunction.ATAN` |
| `√(` | `√(` | `MathFunction.SQRT` |
| `ln(` | `ln(` | `MathFunction.LN` |
| `log(` | `log(` | `MathFunction.LOG` |
| `abs(` | `abs(` | `MathFunction.ABS` |
| `exp(` | `exp(` | `MathFunction.EXP` |
| `π` | `π` | `MathConstant.PI` |
| `e` | `e` | `MathConstant.E` |

- Os textos novos (`graph_chip_asin`, `graph_chip_acos`, `graph_chip_atan`, `graph_chip_log`, `graph_chip_exp`) seguem o padrão do PR #26: traduzíveis só os que mudam em pt-BR.
- As outras chaves vêm do `MathFunction`/`MathConstant`, para o autocompletar aceitar o que o motor aceita sem lista duplicada.
- `rememberSuggestionCandidates()` lê os resources uma vez por idioma (`remember(locale, textos)`).

## 4. UI

- `FunctionInputList`: para o campo em foco, `fragment = fragmentBefore(value.text, value.selection.start)` quando `value.selection.collapsed`; `suggestions = fragment?.let { suggest(it, candidates) }.orEmpty()`.
- `suggestions.isNotEmpty()` → `SuggestionRow`; senão → `InsertChips` (R2.4). Os dois usam `SuggestionChip` com a mesma altura.
- Aceitar: `change(focused, valueOf(focused).replacingFragment(fragment, suggestion.text))`, que troca `[fragment.start, fragment.end)` pelo texto e põe o cursor em `fragment.start + text.length`. Depois disso o cursor não tem letras antes dele (`(` ou `π`), então as sugestões somem sozinhas (R3.3).
- Acessibilidade: `contentDescription` do chip correspondente (`cd_sin`…, novos `cd_asin`… já existem no teclado científico); a linha tem `liveRegion = Polite` e `stateDescription` com `pluralStringResource(R.plurals.cd_graph_suggestions, n, n)`.
- Strings novas: `graph_chip_asin`, `graph_chip_acos`, `graph_chip_atan`, `graph_chip_log`, `graph_chip_exp`, plural `cd_graph_suggestions` (en/pt-BR). Tag nova: `SemanticsTags.GRAPH_SUGGESTION_PREFIX`, `GRAPH_SUGGESTIONS`.

## 5. Decisões

| # | Decisão | Alternativa | Motivo |
|---|---|---|---|
| D1 | Sugestões **no lugar** dos chips | Linha extra acima dos chips | Com o teclado aberto sobra pouca altura; uma linha só não empurra o campo. |
| D2 | Estado só na UI | Fragmento e sugestões no `GraphUiState` | É derivado do cursor, que já é estado de UI (spec 11); o ViewModel não ganharia regra. |
| D3 | Regra no domínio, pura | Tudo no Composable | TDD e cobertura no módulo `:feature:graph:domain`. |
| D4 | Sem popup (`DropdownMenu`) | Menu sobre o campo | O popup tira o foco do campo e briga com o teclado em telas baixas. |

## 6. Testes mínimos

- `FunctionSuggesterTest` (TDD): fragmento no meio, no fim, depois de dígito e de `(`; sem letras antes; prefixo próprio (`sen` sugere `sen⁻¹(` e não `sen(`); maiúsculas; ordem primária × outras chaves (pt-BR: `se` casa `sen(` e `sen⁻¹(` pela chave primária; `si` só casa pelas outras chaves, `sin` e `sin⁻¹`, e sugere os mesmos dois); dedupe; limite 5; `x` nunca sugerido; `p` sugere `π`.
- `TextInsertionTest`: `replacingFragment` no meio do texto e no fim.
- `FunctionInputListRobolectricTest`: digitar `se` em pt-BR mostra `sen(` e `sen⁻¹(` no lugar dos chips; tocar em `sen(` produz `sen(` com cursor depois do `(` e um `TextChanged`; em en, `si` mostra `sin(` e `sin⁻¹(`; sem fragmento, os chips voltam.
