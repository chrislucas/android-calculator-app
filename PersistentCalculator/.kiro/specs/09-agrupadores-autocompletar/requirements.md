# 09 — Agrupadores e autocompletar — Requisitos

## Introdução

Atende aos itens "futuros" do comentário original: **autocompletar parênteses, chaves e colchetes** e **possibilitar chaves e colchetes**. O motor passa a aceitar `[ ]` e `{ }` como agrupadores (com a mesma semântica dos parênteses, mas exigindo o fechamento do mesmo tipo), e a calculadora mostra os fechamentos que faltam como **fantasmas**, completando-os no `=`.

## Requisitos

### R1 — Motor
1. O lexer SHALL reconhecer `[`, `]`, `{`, `}` como agrupadores (`GroupingKind.BRACKET`, `GroupingKind.BRACE`).
2. Cada fechamento SHALL corresponder ao último agrupador aberto **do mesmo tipo**; `(2+3]` SHALL gerar `SyntaxError.MismatchedGrouping(position, expected = PARENTHESIS, found = BRACKET)` (não incompleto).
3. Funções continuam exigindo `(`; `sin[30]` SHALL gerar `FunctionWithoutParenthesis`.
4. Multiplicação implícita SHALL valer para os novos agrupadores (`2[3+1]`, `{1+1}(2)`).
5. `ExpressionEngine.missingClosings(expression): List<GroupingKind>` SHALL devolver, em ordem, os fechamentos que faltam para a expressão ficar balanceada (pilha de abertos), sem avaliar.

### R2 — Autocompletar
1. O visor SHALL mostrar os fechamentos faltantes depois da expressão, em cor atenuada (fantasmas), por exemplo `2×(3+[4−1` seguido de `])` atenuado.
2. A **prévia** ao vivo SHALL avaliar a expressão com os fechamentos fantasmas acrescentados (ex.: `2×(3+4` já mostra `14`).
3. O `=` SHALL acrescentar os fantasmas à expressão (eles deixam de ser fantasmas), avaliar e gravar a expressão completa.
4. O botão `( )` inteligente (spec 03) SHALL fechar o agrupador aberto mais recente com o tipo certo (`]` quando o último aberto for `[`).

### R3 — Teclas
1. Um seletor de agrupador SHALL permitir abrir `(`, `[` ou `{` (toque longo no `( )` abre as opções; toque simples mantém o comportamento inteligente).
2. Ao digitar um fechamento, o par correspondente SHALL ser destacado brevemente no visor (realce de 600 ms; com animações desligadas, sem animação).
3. O apagar SHALL remover um fechamento digitado; fantasmas não são apagáveis (somem quando o aberto correspondente é apagado).
