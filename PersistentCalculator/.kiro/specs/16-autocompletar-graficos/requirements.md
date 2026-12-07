# 16 — Autocompletar no campo de função do gráfico — Requisitos

## Introdução

Hoje, para escrever `sen(x)` no campo de função do gráfico, a pessoa digita o nome inteiro ou procura o chip na linha rolável de atalhos (spec 11, R1.2). Esta spec acrescenta **sugestões de autocompletar**: ao digitar o começo de um nome (`s`, `se`, `ab`), o app oferece as funções e constantes que começam assim, no idioma da tela, e um toque completa o nome com o parêntese.

Parte do PR #26 (fix de textos): o motor já aceita `sen`/`tg` em qualquer idioma (`MathFunction.localSpellings`), e os textos dos atalhos já vêm dos resources (`graph_chip_*`, `InsertSnippet.id`).

Decisões do autor (2026-12-07): spec **enxuta**, só o campo do gráfico (a calculadora usa teclas, não texto).

## Requisitos

### R1 — Quando sugerir
1. Com um campo de função em foco e o cursor sem seleção, o **fragmento** é a sequência de letras imediatamente antes do cursor (`2+se|` → `se`; `sen(x|` → `x`). Sem fragmento, não há sugestão.
2. Uma sugestão SHALL aparecer quando o fragmento for **prefixo próprio** de um nome conhecido, comparando sem diferenciar maiúsculas:
   - funções: o nome do idioma (`sen`, `tg`, `sen⁻¹`, `ln`…) e as grafias aceitas pelo motor (`sin`, `asin`, `sqrt`);
   - constantes: `π` (também por `pi`) e `e`.
3. Fragmento igual a um nome completo SHALL continuar sugerindo os nomes mais longos que começam com ele (`sen` → `sen⁻¹(`), mas não o próprio nome.
4. A variável `x` nunca é sugerida (já está no teclado e nos chips).

### R2 — O que mostrar
1. Cada sugestão SHALL mostrar o texto que será inserido, no idioma da tela (`sen(`, `tg(`, `√(`, `π`), vindo dos mesmos resources dos chips.
2. Ordem: primeiro as que casam pelo nome do idioma, depois pelas outras grafias; dentro de cada grupo, a ordem dos chips (R1.2 da spec 11). Uma sugestão aparece uma vez só, mesmo que case por duas grafias.
3. No máximo **5** sugestões.
4. Enquanto houver sugestões, elas SHALL ocupar o lugar da linha de chips (mesma altura, sem empurrar o campo); sem sugestões, os chips voltam.

### R3 — Aceitar uma sugestão
1. Tocar numa sugestão SHALL trocar o fragmento pelo texto da sugestão e pôr o cursor logo depois dele (dentro do parêntese, para funções).
2. A troca SHALL gerar **um** `FunctionEvent.TextChanged` com o texto final, como o chip.
3. Depois de aceitar, as sugestões somem até a próxima letra digitada.

### R4 — Acessibilidade
1. Cada sugestão SHALL ter `testTag` (`SemanticsTags.GRAPH_SUGGESTION_PREFIX + id`), alvo ≥ 48 dp e a mesma descrição falada do chip (`seno`, `raiz quadrada`).
2. A linha de sugestões SHALL anunciar a quantidade de forma educada (`liveRegion` Polite, plural "%d sugestões"), sem roubar o foco do campo.

### R5 — Qualidade
1. A regra de casamento (fragmento, prefixo, ordem, limite) SHALL ser pura, no domínio do gráfico, feita com **TDD**.
2. Nenhum texto literal na UI; strings novas em en e pt-BR.
3. Sem mudança no motor, no banco nem nas preferências.
