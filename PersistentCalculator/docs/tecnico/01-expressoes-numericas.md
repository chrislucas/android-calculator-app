# Expressões numéricas: do texto digitado ao resultado

> Como o motor `core.expression` do PersistentCalculator transforma uma string como `2(3+4)×sin(30)` em um número: algoritmos, estruturas de dados, precisão e alternativas. Aprofunda o documento introdutório [algoritmos-calculadora.md](../algoritmos-calculadora.md).

## Sumário

1. [Visão geral do pipeline](#1-visão-geral-do-pipeline)
2. [Modelo de dados: tokens, erros e resultados](#2-modelo-de-dados-tokens-erros-e-resultados)
3. [Normalização](#3-normalização)
4. [Tokenização com Regex](#4-tokenização-com-regex)
5. [Pós-processamento: unários e multiplicação implícita](#5-pós-processamento-unários-e-multiplicação-implícita)
6. [Validação sintática](#6-validação-sintática)
7. [Shunting Yard](#7-shunting-yard)
8. [Avaliação da RPN](#8-avaliação-da-rpn)
9. [Precisão numérica](#9-precisão-numérica)
10. [Alternativas consideradas](#10-alternativas-consideradas)
11. [Outras discussões](#11-outras-discussões)
12. [Como o motor é testado](#12-como-o-motor-é-testado)
13. [Referências](#referências)
14. [Veja também](#veja-também)

## 1. Visão geral do pipeline

O motor é Kotlin/JVM puro (sem `android.*`, requisito R1.4 da [spec 02][req02]) e nunca lança exceção para entrada inválida ou erro matemático: tudo volta como `ExpressionResult.Success` ou `ExpressionResult.Failure`. A fachada é o [ExpressionEngine.kt][engine]:

```kotlin
fun compile(expression: String, allowedVariables: Set<String> = emptySet()): ExpressionResult<CompiledExpression> =
    Lexer.tokenize(ExpressionNormalizer.normalize(expression), allowedVariables).flatMap { lexed ->
        val tokens = TokenPostProcessor.process(lexed)
        SyntaxValidator.validate(tokens, endPosition = expression.length)
            ?.let { ExpressionResult.Failure(it) }
            ?: ExpressionResult.Success(CompiledExpression(ShuntingYardConverter.convert(tokens)))
    }
```

```mermaid
flowchart TD
    A["Texto digitado: 2(3+4)×sin(30)"] --> N["ExpressionNormalizer: × ÷ − viram * / -"]
    N --> L["Lexer (uma Regex): tokens com posição"]
    L -->|"UnexpectedCharacter, MalformedNumber, UnknownIdentifier"| E["SyntaxError com posição"]
    L --> P["TokenPostProcessor: unários e multiplicação implícita"]
    P --> V["SyntaxValidator: 2 estados + pilha de agrupadores"]
    V -->|"MissingOperand, UnbalancedParentheses, MismatchedGrouping..."| E
    V --> S["ShuntingYardConverter: infixa para RPN"]
    S --> C["CompiledExpression: RPN imutável"]
    C --> B["BigDecimalRpnEvaluator (calculadora, DECIMAL128)"]
    C --> D["DoubleRpnEvaluator (gráficos, opcodes em IntArray)"]
    B --> R1["Success(BigDecimal) ou MathError"]
    D --> R2["Double: NaN ou ±∞ em erro"]
    F["FunctionMath: sin, ln, sqrt... em Double"] -.-> B
    F -.-> D
    L -.->|"só lexer + pilha"| M["missingClosings: fechamentos fantasmas"]
```

A compilação produz uma `CompiledExpression`, que guarda a RPN e oferece dois avaliadores:

| Avaliador | Quem usa | Aritmética | Erro vira |
|---|---|---|---|
| [BigDecimalRpnEvaluator][bdeval] | calculadora (prévia ao vivo, `=`) | `BigDecimal` com `MathContext.DECIMAL128` | `MathError` tipado |
| [DoubleRpnEvaluator][deval] | gráficos e análise de funções | `Double` (IEEE 754 binary64) | `NaN` ou ±∞ |

Por que dois: a calculadora precisa que `0.1+0.2` dê `0.3` e que o erro seja uma mensagem ("Não é possível dividir por zero"); o gráfico avalia `f(x)` milhares de vezes por quadro e precisa de algo barato que nunca interrompa a amostragem, onde `NaN` simplesmente quebra o traço. As duas exigências são incompatíveis em um único avaliador, então o design (R6 e R7 da [spec 02][req02]) separou os dois sobre a **mesma RPN**. A paridade semântica é garantida de dois jeitos: por construção, porque todas as funções de uma variável passam pelo mesmo [FunctionMath.kt][fmath] (seção 8.3), e por teste, em [BigDecimalDoubleParityTest.kt][parity] (seção 12).

Complexidade do pipeline inteiro: **O(n)** em tempo e espaço no número de caracteres, com uma constante extra no lexer para resolver identificadores (seção 4). Cada etapa é uma única passada.

## 2. Modelo de dados: tokens, erros e resultados

Os tipos ficam em [model/](../../app/src/main/java/com/br/persistentcalculator/core/expression/model/). O token é uma `sealed interface` e **todo token carrega a posição** (índice do caractere na entrada original), o que permite que qualquer etapa posterior aponte o erro no texto ([Token.kt][token]):

```kotlin
sealed interface Token {
    val position: Int
    data class Number(val value: BigDecimal, override val position: Int) : Token
    data class Constant(val constant: MathConstant, override val position: Int) : Token
    data class Variable(val name: String, override val position: Int) : Token
    /** [isImplicit]: multiplicação inserida pelo pós-processador (`2(3)`, `2π`). */
    data class Binary(val operator: BinaryOperator, val isImplicit: Boolean, override val position: Int) : Token
    data class UnaryMinus(override val position: Int) : Token
    data class UnaryPlus(override val position: Int) : Token
    data class Postfix(val operator: PostfixOperator, override val position: Int) : Token
    data class Function(val function: MathFunction, override val position: Int) : Token
    data class OpenGroup(val kind: GroupingKind, override val position: Int) : Token
    data class CloseGroup(val kind: GroupingKind, override val position: Int) : Token
}
```

Por ser `sealed`, todo `when (token)` nos avaliadores e no conversor é exaustivo: acrescentar um tipo de token quebra a compilação em cada lugar que precisa tratá-lo. `Token.Number` guarda `BigDecimal` construído a partir do **texto** (`BigDecimal("0.1")`), nunca de um `Double`, e por isso não carrega erro de representação binária.

Operadores e funções são `enum`s com os metadados que o parser precisa ([BinaryOperator.kt][binop]):

```kotlin
enum class BinaryOperator(val symbol: Char, val displaySymbol: String, val precedence: Int, val isRightAssociative: Boolean = false) {
    ADD('+', "+", precedence = 1),
    SUBTRACT('-', "-", precedence = 1),
    MULTIPLY('*', "×", precedence = 2),
    DIVIDE('/', "÷", precedence = 2),
    POWER('^', "^", precedence = 4, isRightAssociative = true),
    ;
    companion object {
        /** `-` e `+` unários: abaixo de `^` e acima de `*`/`/` (`-2^2 = -4`). */
        const val UNARY_PRECEDENCE = 3
        // ...
    }
}
```

`MathFunction` tem 11 funções de um argumento (`sin cos tan asin acos atan ln log sqrt abs exp`) e sinônimos de tecla (`sin⁻¹ cos⁻¹ tan⁻¹ √`); `MathConstant` tem `π` (grafias `π` e `pi`) e `e`, cada uma com 34 dígitos em `BigDecimal` e o `Double` correspondente; `PostfixOperator` tem `!` e `%`; `GroupingKind` tem `( )`, `[ ]` e `{ }`.

Os erros também são hierarquias seladas ([ExpressionError.kt][error]): `SyntaxError` (com posição) e `MathError` (sem posição, porque acontece durante a avaliação). Todo erro expõe `isIncomplete`, verdadeiro quando a expressão pode ficar válida **só acrescentando caracteres no fim** (`2+`, `(2+3`, `sin(`). A calculadora usa isso para não mostrar erro enquanto o usuário digita (R2.3 da [spec 03][req03]).

## 3. Normalização

**Problema.** O teclado insere os símbolos de exibição `×`, `÷` e `−` (U+2212), mas o lexer trabalha com `*`, `/` e `-`.

**Algoritmo.** Uma troca caractere a caractere ([ExpressionNormalizer.kt][normalizer]):

```kotlin
private val REPLACEMENTS = mapOf('×' to '*', '÷' to '/', '−' to '-')

fun normalize(input: String): String = buildString(input.length) {
    input.forEach { append(REPLACEMENTS[it] ?: it) }
}
```

O ponto importante é a restrição: **só trocas de um caractere por um**. Assim o índice `i` da string normalizada corresponde ao índice `i` do texto digitado, e as posições de erro continuam valendo para o que o usuário vê. Sinônimos de tamanho diferente (`sin⁻¹` → `asin`, `√` → `sqrt`, `pi` → `π`) **não** são resolvidos aqui, e sim no lexer, que os reconhece como grafias alternativas. O [design da spec 02][design02] previa essas trocas no normalizador; a mudança foi registrada como desvio na tabela §6 de [ordem-de-execucao.md][ordem]. O teste [ExpressionNormalizerTest.kt][t-normalizer] confere que `"2×3÷4−1"` vira `"2*3/4-1"` com o mesmo comprimento.

Complexidade: O(n) tempo, O(n) espaço.

## 4. Tokenização com Regex

**Problema.** Quebrar a string em números, identificadores, operadores e agrupadores, guardando a posição de cada um e reportando o primeiro caractere inválido.

**Algoritmo.** Uma única expressão regular com seis grupos alternativos, aplicada em `index` com `matchAt` (âncora na posição atual, sem procurar adiante), em um laço que pula espaços ([Lexer.kt][lexer]):

```kotlin
private const val NUMBER = """\d+(?:\.\d*)?(?:E[+-]?\d+)?|\.\d+(?:E[+-]?\d+)?"""
private const val IDENTIFIER = """(?:[a-zA-Zπ√]|⁻¹)+"""
private val TOKEN_REGEX = Regex("""($NUMBER)|($IDENTIFIER)|([+\-*/^])|([!%])|([(\[{])|([)\]}])""")
```

```kotlin
while (error == null && index < input.length) {
    if (input[index].isWhitespace()) { index++; continue }
    val match = TOKEN_REGEX.matchAt(input, index)
    error = if (match == null) SyntaxError.UnexpectedCharacter(index) else scan(match, input, allowedVariables, tokens)
    index = match?.range?.last?.plus(1) ?: index
}
```

Detalhes que valem discussão:

- **Grupos numerados, não nomeados.** O design original usava `(?<number>…)`. No Android, ler um grupo pelo nome exige a API 26 e o `minSdk` do projeto é 24, então o código usa os índices `GROUP_NUMBER = 1` … `GROUP_OPEN = 5` (o sexto grupo, fechamento, é o `else`). Está no KDoc do `Lexer` e na linha 02 da tabela §6 de [ordem-de-execucao.md][ordem].
- **Números.** Aceita `12`, `0.5`, `.5`, `3.` e notação científica com `E` **maiúsculo** (`1.2E15`, `3E-4`), para que o usuário possa continuar a partir de um resultado exibido assim (R2.1 da [spec 02][req02]; o `ResultSerializer` da [spec 03][design03] gera `1.2E+25`). Depois do casamento, se o próximo caractere for `.` ou dígito, o lexer devolve `MalformedNumber` apontando para o caractere sobrando: `1.2.3` → `MalformedNumber(3)`.
- **Identificadores colados: maior prefixo conhecido.** A regex captura uma sequência de letras (`2πx` dá o identificador `πx`) e o lexer a fatia repetidamente pelo **maior nome conhecido** que é prefixo do resto, entre as grafias fixas (funções e constantes) e as variáveis permitidas:

  ```kotlin
  val name = (FIXED_NAMES.keys + allowedVariables)
      .filter { rest.startsWith(it) }
      .maxByOrNull { it.length }
      ?: return SyntaxError.UnknownIdentifier(rest, position + offset)
  ```

  É a regra de *maximal munch* aplicada dentro do identificador. Exemplos de [LexerTest.kt][t-lexer]: `πpie` → `π`, `π`, `e`; `2πx` (com `x` permitido) → `2`, `π`, `x`; `exp(` → `exp` (não `e` seguido de `xp`); `2+sinh(1)` → `UnknownIdentifier("h", 5)`, porque `sin` casa e sobra `h`.
- **Variáveis são opt-in.** `x` só é reconhecido se estiver em `allowedVariables`. A calculadora não passa nenhuma, então `2x` dá `UnknownIdentifier("x", 1)`; o gráfico passa `setOf("x")`.

Uma consequência que decorre do código, fixada pelo teste `given 2e3 when evaluated then e is the constant times 2 and 3, not scientific notation` do [ExpressionEngineTest.kt](../../app/src/test/java/com/br/persistentcalculator/core/expression/ExpressionEngineTest.kt): como `e` minúsculo é a constante de Euler e só `E` maiúsculo é expoente, `2e3` é tokenizado como `2`, `e`, `3` e vira `2·e·3` pela multiplicação implícita, não `2000`.

**Complexidade.** Cada caractere é consumido uma vez por um casamento ancorado, então o laço é O(n). A resolução de identificadores testa, para cada fatia, as K grafias conhecidas (18 fixas: 11 funções, 4 sinônimos e 3 grafias de constante, mais as variáveis permitidas), o que dá O(n·K) no pior caso. Com K pequeno e constante, na prática é linear. Espaço: O(n) para a lista de tokens.

## 5. Pós-processamento: unários e multiplicação implícita

**Problema.** O lexer não sabe se `-` é subtração ou sinal, e o usuário escreve `2(3+4)`, `2π`, `3x` e `2sin(30)` esperando multiplicação.

**Algoritmo.** Uma passada com memória de um token, o último emitido ([TokenPostProcessor.kt][postproc]). O token anterior classifica o contexto:

```kotlin
tokens.forEach { token ->
    val previous = result.lastOrNull()
    if (endsOperand(previous) && startsOperand(token)) {
        result += Token.Binary(BinaryOperator.MULTIPLY, isImplicit = true, position = token.position)
    }
    result += if (expectsOperand(previous)) asUnary(token) else token
}
```

| Predicado | Tokens |
|---|---|
| `endsOperand` | número, constante, variável, fechamento, pós-fixo |
| `startsOperand` | número, constante, variável, função, abertura |
| `expectsOperand` (então `+`/`-` viram unários) | início, abertura, binário, unário, função |

É a técnica clássica de desambiguar o menos unário pela classe do token anterior. Exemplos de [TokenPostProcessorTest.kt][t-postproc] (`*̇` é a implícita, `neg`/`pos` os unários):

| Entrada | Tokens |
|---|---|
| `2(3+4)` | `2 *̇ ( 3 + 4 )` |
| `2πx` | `2 *̇ π *̇ x` |
| `2sin(30)` | `2 *̇ sin ( 30 )` |
| `5!2` | `5 ! *̇ 2` |
| `-2^2` | `neg 2 ^ 2` |
| `2^-1` | `2 ^ neg 1` |
| `--3` | `neg neg 3` |
| `+4-1` | `pos 4 - 1` |

Dois detalhes: a multiplicação implícita recebe a **posição do operando da direita** (`2(3)` gera `Binary(MULTIPLY, isImplicit = true, position = 1)`), e o flag `isImplicit` não é lido por nenhum código de produção (só pelos testes); o Shunting Yard a trata como `*` comum, com a mesma precedência. Uma consequência registrada na tabela §6 de [ordem-de-execucao.md][ordem]: como o lexer ignora espaços, `2 3` vira `2·3`.

Complexidade: O(n) tempo; a saída tem no máximo 2n tokens (uma implícita por token), por isso o `ArrayList` nasce com capacidade `tokens.size * 2`.

## 6. Validação sintática

**Problema.** O Shunting Yard clássico não valida: aceita `2 3 +` ou `(2+` e produz uma RPN quebrada. Aqui a validação é uma etapa separada, **antes** da conversão, que devolve o primeiro erro com posição e `isIncomplete`.

**Algoritmo.** Um autômato de dois estados (espera operando / espera operador) mais uma pilha de agrupadores abertos ([SyntaxValidator.kt][validator]):

| Estado | Token aceito | Próximo estado |
|---|---|---|
| espera operando | número, constante, variável | espera operador |
| espera operando | unário, abertura, função seguida de `(` | espera operando |
| espera operador | binário (explícito ou implícito) | espera operando |
| espera operador | pós-fixo | espera operador |
| espera operador | fechamento do mesmo tipo do topo da pilha | espera operador |

No fim: se ainda espera operando, `MissingOperand(endPosition, isIncomplete = true)`; se sobrou agrupador aberto, `UnbalancedParentheses(posição do último aberto, isIncomplete = true)`. O fechamento verifica o topo da pilha:

```kotlin
private fun closingError(token: Token.CloseGroup): SyntaxError? {
    val open = openGroups.lastOrNull()
    return when {
        open == null -> SyntaxError.UnbalancedParentheses(token.position, isIncomplete = false)
        open.kind != token.kind -> SyntaxError.MismatchedGrouping(token.position, expected = open.kind, found = token.kind)
        else -> null
    }
}
```

A [spec 09][req09] trocou o contador de parênteses por essa pilha de `GroupingKind`, que é o algoritmo padrão de casamento de delimitadores (linguagem de Dyck com três tipos de par). A regra é estrita: cada fechamento precisa ser do tipo do **último** aberto.

Um efeito importante: depois da validação, a sequência de tokens é garantidamente bem formada. É por isso que o conversor e os avaliadores podem usar `stack.last()`, `removeLast()` e `single()` sem checar nada: a invariante "a RPN nunca desempilha de pilha vazia e termina com exatamente um valor" foi estabelecida aqui.

**Erros e posições reais** (de [SyntaxValidatorTest.kt][t-validator], [LexerTest.kt][t-lexer], [ExpressionEngineTest.kt][t-engine] e [GroupingExpressionEngineTest.kt][t-grouping]):

| Entrada | Erro | Posição | `isIncomplete` | Etapa |
|---|---|---|---|---|
| (vazia) | `EmptyExpression` | — | sim | validador |
| `2#3` | `UnexpectedCharacter` | 1 | não | lexer |
| `1.2.3` | `MalformedNumber` | 3 | não | lexer |
| `foo(2)` | `UnknownIdentifier("foo")` | 0 | não | lexer |
| `2+` | `MissingOperand` | 2 (fim) | sim | validador |
| `*3` / `2**3` | `MissingOperand` | 0 / 2 | não | validador |
| `%5` | `MissingOperand` | 0 | não | validador |
| `(2+)` | `MissingOperand` | 3 | não | validador |
| `(2+3` | `UnbalancedParentheses` | 0 (o aberto) | sim | validador |
| `2+3)` | `UnbalancedParentheses` | 3 | não | validador |
| `()` | `EmptyParentheses` | 0 (o aberto) | não | validador |
| `(2+3]` | `MismatchedGrouping(PARENTHESIS, BRACKET)` | 4 | não | validador |
| `{)` | `MismatchedGrouping(BRACE, PARENTHESIS)` | 1 | não | validador |
| `sin 30` / `sin[30]` / `√16` | `FunctionWithoutParenthesis` | 0 | não | validador |

Duas decisões finas aparecem nesses casos. Em `{)`, a troca de tipo vence o grupo vazio (`closeWithoutOperand` chama `closingError` antes de olhar se o anterior era uma abertura). E em `sin(`, o erro é `MissingOperand` no fim, incompleto, porque falta operando antes de faltar o fechamento.

Complexidade: O(n) tempo, O(d) espaço, com d a profundidade de aninhamento.

## 7. Shunting Yard

**Problema.** Transformar a sequência infixa validada em notação pós-fixa (RPN), em que a ordem dos operadores já é a ordem de execução e não há mais parênteses.

**Algoritmo.** O de Dijkstra (1961), com uma pilha de operadores e uma lista de saída ([ShuntingYardConverter.kt][shunting]):

```kotlin
tokens.forEach { token ->
    when (token) {
        is Token.Number, is Token.Constant, is Token.Variable, is Token.Postfix -> output += token
        is Token.Function, is Token.OpenGroup, is Token.UnaryMinus, is Token.UnaryPlus -> stack.addLast(token)
        is Token.Binary -> {
            while (shouldPop(stack.lastOrNull(), token.operator)) emit(stack.removeLast(), output)
            stack.addLast(token)
        }
        is Token.CloseGroup -> {
            while (stack.last() !is Token.OpenGroup) emit(stack.removeLast(), output)
            stack.removeLast()
            if (stack.lastOrNull() is Token.Function) output += stack.removeLast()
        }
    }
}
while (stack.isNotEmpty()) emit(stack.removeLast(), output)
```

```kotlin
private fun shouldPop(top: Token?, incoming: BinaryOperator): Boolean {
    val topPrecedence = when (top) {
        is Token.Binary -> top.operator.precedence
        is Token.UnaryMinus, is Token.UnaryPlus -> BinaryOperator.UNARY_PRECEDENCE
        else -> return false
    }
    return topPrecedence > incoming.precedence || (topPrecedence == incoming.precedence && !incoming.isRightAssociative)
}
```

Como cada classe de operador é tratada:

| Nível | Operadores | Associatividade | Tratamento no código |
|---|---|---|---|
| maior | pós-fixos `!` `%` | — | vão **direto para a saída**: aplicam ao operando completo à esquerda |
| 4 | `^` | direita | não desempilha outro `^` de mesma precedência |
| 3 | `-` e `+` unários | direita (prefixos) | empilhados **sem desempilhar nada** |
| 2 | `*`, `/`, implícita | esquerda | desempilham iguais ou maiores |
| 1 | `+`, `-` binários | esquerda | idem |

Mandar o pós-fixo direto para a saída funciona porque, quando ele chega, o operando à esquerda já está completo na saída (um número, ou um grupo cujo fechamento já descarregou a pilha). Funções ficam na pilha embaixo da sua `(` e saem quando o fechamento correspondente é processado; `shouldPop` devolve `false` para elas e para aberturas, que funcionam como barreira. O `+` unário é a identidade e não chega à RPN (`emit` o descarta); agrupadores também não, e `[2+3]*{4}` vira `2 3 + 4 ×`.

**Exemplos** de [ShuntingYardConverterTest.kt][t-shunting]:

| Infixa | RPN | O que demonstra |
|---|---|---|
| `2+3*4` | `2 3 4 × +` | precedência |
| `2^3^2` | `2 3 2 ^ ^` | `^` à direita: `2^(3^2) = 512` |
| `-2^2` | `2 2 ^ neg` | `^` acima do unário: `-4` |
| `2*-3` | `2 3 neg ×` | unário à direita de binário |
| `-2*3` | `2 neg 3 ×` | unário acima de `*` |
| `1/2π` | `1 2 ÷ π ×` | implícita à esquerda: `(1/2)·π`, não `1/(2π)` |
| `3!^2` | `3 ! 2 ^` | fatorial acima de `^` |
| `-3!` | `3 ! neg` | fatorial acima do unário |
| `50+10%` | `50 10 % +` | `%` como pós-fixo |
| `sin(x)*x^2+3` | `x sin x 2 ^ × 3 +` | função sai no fechamento |
| `+4` | `4` | `+` unário some |

O caso `1/2π` é uma escolha de convenção, não uma verdade matemática: algumas calculadoras dão precedência maior à multiplicação implícita. Aqui a implícita é um `*` comum, e o teste `given 1 over 2pi…` em [ExpressionEngineTest.kt][t-engine] trava essa decisão comparando o resultado com `π/2`. O [design da spec 02][design02] lista essa e a porcentagem contextual como riscos de convenção: a tabela de testes é o contrato.

Rastreio de `1/2π+3!` (tokens `1 / 2 *̇ π + 3 !`):

| Token | Ação | Pilha | Saída |
|---|---|---|---|
| `1` | saída | | `1` |
| `/` | empilha | `/` | `1` |
| `2` | saída | `/` | `1 2` |
| `*̇` | desempilha `/` (mesma precedência, à esquerda) e empilha | `×` | `1 2 ÷` |
| `π` | saída | `×` | `1 2 ÷ π` |
| `+` | desempilha `×` e empilha | `+` | `1 2 ÷ π ×` |
| `3` | saída | `+` | `1 2 ÷ π × 3` |
| `!` | saída direta | `+` | `1 2 ÷ π × 3 !` |
| fim | descarrega | | `1 2 ÷ π × 3 ! +` |

Complexidade: cada token entra e sai da pilha no máximo uma vez: O(n) tempo, O(n) espaço. A RPN legível (`postfixNotation`) é gravada junto de cada operação no banco (R1 da [spec 05][req05]).

## 8. Avaliação da RPN

A RPN se avalia com uma pilha de operandos: número empilha; operador de aridade k desempilha k, calcula e empilha o resultado. No fim sobra exatamente um valor (garantido pela validação). O(n) tempo, O(d) espaço com d a profundidade máxima da pilha.

### 8.1 Avaliador `BigDecimal` (calculadora)

[BigDecimalRpnEvaluator.kt][bdeval] usa uma `ArrayDeque<Operand>` e para no primeiro erro:

```kotlin
private data class Operand(val value: BigDecimal, val isPercent: Boolean = false)

private fun run(rpn: List<Token>, context: EvaluationContext): ExpressionResult<BigDecimal> {
    val stack = ArrayDeque<Operand>()
    rpn.forEach { token ->
        when (val result = step(token, stack, context)) {
            is ExpressionResult.Success -> stack.addLast(result.value)
            is ExpressionResult.Failure -> return result
        }
    }
    return ExpressionResult.Success(BigDecimalMath.normalize(stack.single().value))
}
```

O flag `isPercent` implementa a **porcentagem contextual** (R6.9 da [spec 02][req02]): `%` empilha `b/100` marcado; `+` e `-` com esse operando à direita calculam `a ± a·b/100`; qualquer outra operação usa `b/100` e a marca some. Casos de [BigDecimalRpnEvaluatorTest.kt][t-bdeval]:

| Expressão | RPN | Resultado | Por quê |
|---|---|---|---|
| `50+10%` | `50 10 % +` | `55` | `50 + 50·0.1` |
| `200-5%` | `200 5 % -` | `190` | `200 − 200·0.05` |
| `50*10%` | `50 10 % ×` | `5` | `%` fora de `+`/`-` é `/100` |
| `(50+10)%` | `50 10 + %` | `0.6` | `%` do grupo |
| `50+10%*2` | `50 10 % 2 × +` | `50.2` | o `×` desfaz a marca: `50 + 0.2` |
| `10%` | `10 %` | `0.1` | sozinho é `/100` |

Essa regra é sensível ao contexto de uma forma que uma gramática livre de contexto não expressa bem; na RPN ela custa um booleano por posição da pilha. Os erros matemáticos são tipados: `DivisionByZero`, `DomainError(function)`, `Overflow` e `UndefinedVariable(name)`. O resultado final é normalizado (`stripTrailingZeros`, sem `-0`): `0.50+1.00` dá `1.5` e `-0*5` dá `0`.

### 8.2 Avaliador `Double` (gráficos): uma pequena máquina de pilha

[DoubleRpnEvaluator.kt][deval] **compila** a RPN uma vez, no construtor, para um formato de arrays paralelos, como um *bytecode* mínimo:

- `opcodes: IntArray` com 11 códigos (`PUSH_CONSTANT`, `PUSH_VARIABLE`, `NEGATE`, `FACTORIAL`, `PERCENT`, `FUNCTION`, `ADD`, `SUBTRACT`, `MULTIPLY`, `DIVIDE`, `POWER`);
- `arguments: IntArray`, com o índice da constante, da variável ou o `ordinal` da função;
- `constants: DoubleArray` com os literais e constantes já convertidos;
- `stackSize`, a profundidade máxima, calculada somando o efeito de cada opcode na pilha (+1 para *push*, 0 para unários e funções, −1 para binários).

A avaliação é um laço sem alocação de objetos por token:

```kotlin
val stack = DoubleArray(stackSize)
val percent = BooleanArray(stackSize)
var top = -1
for (index in opcodes.indices) {
    val argument = arguments[index]
    when (val opcode = opcodes[index]) {
        PUSH_CONSTANT -> stack[++top] = constants[argument]
        PUSH_VARIABLE -> stack[++top] = variableValues.getOrElse(argument) { Double.NaN }
        NEGATE -> stack[top] = -stack[top]
        FACTORIAL -> stack[top] = factorial(stack[top])
        PERCENT -> stack[top] /= HUNDRED
        FUNCTION -> stack[top] = FunctionMath.apply(FUNCTIONS[argument], stack[top], angleMode)
        else -> { /* binário: consome o topo e o percent[top] */ }
    }
    percent[top] = opcodes[index] == PERCENT
}
```

Por avaliação são alocados dois arrays do tamanho de `stackSize` (a pilha e as marcas de porcentagem) e, em [CompiledExpression.kt][compiled], o array de valores das variáveis. Nada é compartilhado entre chamadas, por isso a classe é imutável e *thread-safe*, o que a tela de gráficos aproveita com uma `async` por função visível no dispatcher `DEFAULT` (`GraphPlots.kt`, spec 11). O KDoc do avaliador diz que "cada avaliação só aloca a pilha", mas o código também aloca o `BooleanArray` de porcentagem; é uma imprecisão do comentário, não do comportamento.

Variáveis são resolvidas por **índice**, não por nome: `variableNames` fixa a ordem na compilação e `CompiledExpression.evaluateDouble(x)` coloca `x` no índice pré-calculado `xIndex`. Variável sem valor vale `NaN`.

### 8.3 `FunctionMath`: paridade por construção

As funções de uma variável vivem em um só lugar ([FunctionMath.kt][fmath]), em `Double`, e os dois avaliadores o chamam. O decimal converte o argumento com `toDouble()` e converte o resultado de volta (seção 9). A exceção é `abs`, que o avaliador decimal calcula exatamente com `BigDecimal.abs()`.

```kotlin
fun apply(function: MathFunction, x: Double, angleMode: AngleMode): Double = when (function) {
    MathFunction.SIN -> trig(x, angleMode, ::sin)
    MathFunction.TAN -> tangent(x, angleMode)
    MathFunction.ASIN -> inverseTrig(x, angleMode, ::asin)
    MathFunction.LN -> logarithm(x, ::ln)
    MathFunction.SQRT -> if (x >= 0.0) sqrt(x) else Double.NaN
    // ...
}
```

O domínio é decidido aqui, uma vez: fora dele o resultado é `NaN`, que o avaliador `Double` devolve como está e o decimal transforma em `DomainError(function)`. Como as duas implementações não podem divergir sobre `sqrt(-4)` ou `tan(90°)`, a paridade das funções vem da estrutura do código, não de disciplina.

## 9. Precisão numérica

### 9.1 `BigDecimal` com `DECIMAL128`

A aritmética da calculadora usa `MathContext.DECIMAL128`: 34 dígitos significativos e arredondamento `HALF_EVEN`, o formato decimal128 do IEEE 754-2008 ([BigDecimalMath.kt][bdmath]). Por que `0.1+0.2` dá `0.3`: o lexer cria `BigDecimal("0.1")` a partir do texto, que é exatamente 1 × 10⁻¹ (inteiro não escalado mais escala decimal). Em `Double`, 0.1 não tem representação finita em base 2, é arredondado para o binary64 mais próximo, e a soma resulta em `0.30000000000000004`.

`BigDecimal` não resolve tudo. `1/3` dá `0.3333333333333333333333333333333333` (34 dígitos) e `1/3*3` dá `0.999…9`, não `1`. O [design da spec 02][design02] decidiu explicitamente não "consertar" isso no motor: a exibição arredonda para 12 dígitos significativos (R4.1 da [spec 03][req03]) e mostra `1`; o teste confere com `round(MathContext(30))`.

| Operação | Como é calculada | Limites |
|---|---|---|
| `+ - * /` | `BigDecimal` com `DECIMAL128` | `/0` → `DivisionByZero` |
| `^` com expoente inteiro, \|n\| ≤ 9999 | `base.pow(n, DECIMAL128)` | `0^-1` → `DivisionByZero`; `10^9999` = `1E+9999` |
| `^` com expoente não inteiro | `Math.pow` em `Double`, 15 dígitos | base negativa → `DomainError(null)` |
| `n!` | `BigInteger` iterativo, exato | inteiro 0 ≤ n ≤ 1000; `1000!` tem 2568 dígitos; `1001!` → `Overflow` |
| funções | `FunctionMath` em `Double`, 15 dígitos | `NaN` → `DomainError`, ∞ → `Overflow` |
| qualquer resultado | `checked` | \|v\| > `1E9999` → `Overflow` |

Notas sobre a tabela:

- O fatorial é exato com qualquer número de dígitos (não é arredondado a 34); só a operação seguinte arredonda.
- Expoente inteiro com \|n\| > 9999 cai no ramo `Math.pow`: é assim que `10^99999` vira `Overflow` (o `Double` dá infinito). A [spec 02][req02] não diz o que fazer com expoentes inteiros acima de 9999; o código escolheu o caminho em `Double`.
- Escalas fora do alcance de `Int` (por exemplo `1E-999999^9999`) fazem o `BigDecimal` lançar `ArithmeticException`, que o avaliador captura e devolve como `Overflow`.

### 9.2 Transcendentais: `Double` arredondado a 15 dígitos

As funções transcendentes **não** são calculadas em precisão arbitrária. Elas usam `kotlin.math` em `Double` e o resultado é convertido assim:

```kotlin
/** Transcendentais vêm de `Double`: só 15 dígitos significativos são confiáveis. */
private val TRANSCENDENTAL_CONTEXT = MathContext(15)

fun fromDouble(value: Double, function: MathFunction?): ExpressionResult<BigDecimal> = when {
    value.isNaN() -> ExpressionResult.Failure(MathError.DomainError(function))
    value.isInfinite() -> ExpressionResult.Failure(MathError.Overflow)
    else -> checked(BigDecimal(value).round(TRANSCENDENTAL_CONTEXT))
}
```

Por que 15: um binary64 tem 53 bits de mantissa, cerca de 15,95 dígitos decimais. Quinze dígitos decimais sempre sobrevivem à ida e volta decimal → binário → decimal (é o `DBL_DIG` do C). O arredondamento também limpa ruído previsível: `Math.sin(Math.toRadians(30.0))` é `0.49999999999999994`, que a 15 dígitos vira `0.500000000000000` e, normalizado, `0.5`. Valores de teste: `sin(1)` = `0.841470984807897`, `ln(10)` = `2.30258509299405`, `2^0.5` = `1.4142135623731`.

A decisão vem do documento introdutório e da tabela de decisões das specs ("Implementar Taylor/CORDIC: descartado"): as bibliotecas matemáticas da plataforma já são precisas e rápidas, e implementar séries em `BigDecimal` custaria código e tempo para dígitos que a tela de 12 dígitos nem mostra. O preço é que `π` tem 34 dígitos quando usado em aritmética (`2π` = `6.283185307179586476925286766559006`), mas `sin(π)` recebe o `π` convertido para `Double`.

### 9.3 Zero trigonométrico, tangente e DEG/RAD

`Math.sin(Math.PI)` é cerca de `1.22e-16`, não `0`, porque `Math.PI` não é π. O `FunctionMath` aplica um *snap*: resultado com \|valor\| < `1e-14`, vindo de argumento com \|radianos\| > `1e-7`, vira `0`. A segunda condição preserva resultados pequenos legítimos: `sin(1E-8)` continua `1E-8`. Assim `sin(π)`, `cos(π/2)`, `cos(90°)` e `sin(180°)` dão exatamente `0`.

Em DEG, `sin`/`cos`/`tan` convertem a entrada com `Math.toRadians` e `asin`/`acos`/`atan` convertem a saída com `Math.toDegrees` (`asin(1)` = `90`, `acos(0.5)` = `60`). A tangente detecta a assíntota de forma diferente em cada modo:

```kotlin
val atAsymptote = if (angleMode == AngleMode.DEG) (x - RIGHT_ANGLE) % STRAIGHT_ANGLE == 0.0 else abs(cos(radians)) < TAN_ASYMPTOTE
```

Em graus a verificação é **exata no argumento** (90 + k·180, por isso `tan(-270)` também dá erro); em radianos não há como reconhecer π/2 exatamente, então usa-se \|cos(x)\| < `1e-12`. A calculadora usa DEG por padrão e o modo é persistido (D1 da [spec 04][design04]); o motor recebe o modo no `EvaluationContext`, com `RAD` como padrão da API.

### 9.4 NaN, infinito e domínio

| Caso | `BigDecimal` | `Double` |
|---|---|---|
| `1/0` | `DivisionByZero` | `+∞` |
| `-1/0` | `DivisionByZero` | `-∞` |
| `0/0` | `DivisionByZero` | `NaN` |
| `ln(0)`, `log(0)` | `DomainError(LN/LOG)` | `NaN` (não -∞) |
| `sqrt(-4)`, `asin(2)` | `DomainError(função)` | `NaN` |
| `(-8)^(1/3)` | `DomainError(null)` | `NaN` |
| `2.5!`, `(-1)!` | `DomainError(null)` | `NaN` |
| `200!` | exato | `+∞` (acima de 170!) |
| `10^400` | exato | `+∞` |

O `ln(0) = NaN` foi uma decisão deliberada (registrada na tabela §6 de [ordem-de-execucao.md][ordem]): o logaritmo só existe para x > 0, e devolver -∞ faria o gráfico desenhar um ponto onde a função não está definida. `NaN` é o sinal que o amostrador dos gráficos usa para interromper o traço.

## 10. Alternativas consideradas

A decisão está na tabela "Decisões de projeto" do [README das specs][specs-readme]: **Shunting Yard + RPN**, por recomendação do [documento de algoritmos](../algoritmos-calculadora.md), com a AST como alternativa "só se surgir passo a passo ou álgebra simbólica". A tabela abaixo compara as opções; n é o tamanho da entrada.

| Abordagem | Tempo | Erros com posição | Extensibilidade | Memória | Reuso da forma compilada |
|---|---|---|---|---|---|
| **Shunting Yard + RPN** (escolhida) | O(n) compilar, O(n) avaliar | exige validador separado (aqui, autômato de 2 estados) | novo binário: linha no `enum` com precedência; nova função: linha no `enum` e no `FunctionMath` | lista plana de tokens; pilha O(d) | natural: a RPN é uma lista linear que vira opcodes |
| Descendente recursivo | O(n) | natural: cada função de regra sabe o que esperava | um nível de precedência é uma função nova | pilha de chamadas O(d); AST O(n) se construída | só se construir AST ou gerar código |
| Pratt / precedence climbing | O(n) | boa, como o recursivo | tabela de *binding power* por token; prefixo e pós-fixo são naturais | pilha de chamadas O(d) | idem ao recursivo |
| AST + avaliação recursiva | O(n) construir e avaliar | depende do parser que constrói a árvore | ótima para transformações (derivar, simplificar) | um objeto por nó, O(n) | sim, mas percorrer ponteiros e despachar por nó custa mais que um laço sobre arrays |
| Motor de script (`ScriptEngine`, JS) | dominado pelo motor | mensagens do motor, sem o vocabulário do app | limitada à sintaxe da linguagem hospedeira | o motor inteiro | depende do motor |
| Combinadores / gerador (ANTLR) | O(n) na prática | boa, com recuperação de erro | ótima: a gramática é a especificação | runtime da biblioteca e código gerado | via AST gerada |

| Abordagem | Prós | Contras |
|---|---|---|
| **Shunting Yard + RPN** | simples, iterativo, sem recursão; a RPN é ao mesmo tempo forma compilada, artefato de depuração e dado gravado (`postfixNotation`) | o algoritmo não valida nada; unário, pós-fixo e funções exigem casos especiais |
| Descendente recursivo | a gramática fica visível no código; diagnósticos precisos | um nível por função vira boilerplate; precisa de cuidado para associatividade à esquerda sem recursão à esquerda |
| Pratt | elegante para muitos níveis, prefixos, pós-fixos e associatividade à direita | menos conhecido; a lógica fica espalhada em tabelas de *binding power* |
| AST + recursão | permite passo a passo, simplificação, derivada simbólica | mais tipos e alocação; nada disso é requisito hoje |
| Motor de script | quase zero código | `javax.script` não faz parte da API do Android, então exigiria embarcar um motor; semântica de `Double` (`0.1+0.2`), sem `BigDecimal`, sem porcentagem contextual nem implícita; executar texto do usuário como código é uma superfície de ataque |
| Combinadores / ANTLR | gramática declarativa, fácil de crescer | dependência e etapa de geração no build; desproporcional para uma gramática de cinco operadores e onze funções |

**Por que a escolha faz sentido aqui.** As razões que aparecem nas specs e no código, sem extrapolar:

1. **A recomendação do documento de algoritmos foi adotada como decisão de projeto** (README das specs; requisito de introdução da [spec 02][req02]), com o argumento de que é mais simples de implementar e depurar que uma AST e trata precedência e funções naturalmente.
2. **Compilar uma vez e avaliar muitas** é requisito (R1.2 e R7 da spec 02). A RPN é linear e se traduz direto para opcodes em `IntArray` (seção 8.2), sem ponteiros nem recursão. O teste de sanidade de R7.3 exige 10 000 avaliações de `sin(x)*x^2+3` em menos de 50 ms numa JVM de desenvolvimento.
3. **A RPN é um produto, não só um meio.** A spec 05 grava `postfixNotation` em cada operação do histórico, e o `=` compila uma vez para que a RPN gravada e o valor exibido venham da mesma compilação (comentário em `CalculatorViewModel.onEquals`).
4. **Dois avaliadores sobre a mesma forma compilada** são triviais com RPN: os dois são um laço sobre a mesma lista.
5. **A fraqueza conhecida do Shunting Yard, não validar, foi resolvida separando a validação** (R4 da spec 02), o que de quebra deu os erros com posição e `isIncomplete` de que a calculadora precisa.
6. **AST fica reservada** para passo a passo ou álgebra simbólica, que não estão no escopo.

Uma observação técnica: um parser Pratt ou recursivo com o mesmo modelo de tokens também produziria RPN (basta emitir em pós-ordem em vez de construir nós), então a escolha não fecha portas. O que o projeto ganhou foi um algoritmo iterativo com estado explícito (duas pilhas) e uma etapa de validação que pode ser testada isoladamente.

## 11. Outras discussões

### 11.1 Compilar uma vez, avaliar muitas

[CompiledExpression.kt][compiled] é o ponto de reuso. Na calculadora, o `=` chama `compile` e depois `evaluate`; na prévia ao vivo, `engine.evaluate` compila de novo a cada tecla, o que é barato para expressões digitadas à mão. Nos gráficos, a definição é compilada uma vez com `setOf("x")` (`FunctionDefinitionParser.parse`) e a `CompiledExpression` fica guardada na `PlotFunction`, que a expõe como `(Double) -> Double`:

```kotlin
fun asRealFunction(angleMode: AngleMode): RealFunction = { x -> compiled.evaluateDouble(x, angleMode) }
```

A amostragem, a busca de raízes e extremos e a tabela de valores trabalham sobre essa função; a tabela §6 de [ordem-de-execucao.md][ordem] registra, na linha 10, uma amostragem de 1080 px em cerca de 0,6 ms. Os detalhes estão em [Desenho dos gráficos](03-desenho-dos-graficos.md) e [Análise de funções](04-analise-de-funcoes.md).

### 11.2 Autocompletar agrupadores com uma pilha

`ExpressionEngine.missingClosings` ([spec 09][req09]) só tokeniza e passa os tokens a uma pilha, sem pós-processar, validar nem avaliar:

```kotlin
fun missingClosings(tokens: List<Token>): List<GroupingKind> {
    val open = ArrayDeque<GroupingKind>()
    tokens.forEach { token ->
        when {
            token is Token.OpenGroup -> open.addLast(token.kind)
            token is Token.CloseGroup && open.lastOrNull() == token.kind -> open.removeLast()
            token is Token.CloseGroup -> return emptyList()
        }
    }
    return open.reversed()
}
```

A pilha restante, invertida, é a sequência de fechamentos do mais interno ao mais externo: `2×(3+[4−1` → `[BRACKET, PARENTHESIS]`, exibidos como `])` em cor atenuada (os "fantasmas"). A lista é vazia quando acrescentar no fim não conserta a expressão (`(2+3]`, `2)+(`) ou quando o lexer a recusa (`2#(`). A prévia e o `=` avaliam `expressão + fantasmas`; por isso `2×(3+` seguido de `=` mostra `MissingOperand` no `)` fantasma ("Falta um número"), e não "Expressão incompleta" (desvio registrado no [design da spec 09][design09]). O custo é O(n), o que permitiu calcular os fantasmas de forma síncrona a cada tecla, sem ficarem um quadro atrás da expressão.

### 11.3 Posições como invariante de todo o pipeline

As posições de erro sobrevivem porque três decisões se somam: o normalizador troca só 1 por 1, o lexer pula espaços sem reescrever a string, e cada token, inclusive a multiplicação implícita, carrega um índice do texto original. O validador recebe `endPosition = expression.length` para os erros "falta algo no fim". Nenhuma etapa precisa de tabela de mapeamento de posições.

### 11.4 Defesa em profundidade nos ramos "impossíveis"

Alguns ramos existem só para manter o `when` exaustivo e documentam invariantes: o validador devolve `UnexpectedCharacter` se um operando aparecer onde se espera operador ("o pós-processador insere a multiplicação implícita e os unários: nada disto chega aqui numa entrada do Lexer"); o avaliador decimal devolve erro se um agrupador chegar à RPN; o `Double` chama `error(...)` na compilação para `UnaryPlus` e agrupadores. Os dois primeiros nunca lançam; o terceiro lançaria só diante de uma RPN que o `ShuntingYardConverter` não produz.

## 12. Como o motor é testado

- **TDD com tabela-contrato.** A tabela de [ExpressionEngineTest.kt][t-engine] é a do [design da spec 02][design02], uma linha por teste; o prompt da spec proíbe alterar a tabela para um teste passar. Cada etapa tem seu teste isolado (lexer, pós-processador, validador, conversor, os dois avaliadores).
- **Paridade.** [BigDecimalDoubleParityTest.kt][parity] avalia 34 expressões válidas com `x = 1.7` nos dois modos de ângulo e exige diferença relativa < 1e-12 entre o avaliador decimal e o `Double` (R7.2). Um segundo teste confere que 9 expressões com erro matemático dão `NaN` no `Double`. É um teste por tabela, não um teste de propriedade com entradas geradas: o projeto não usa biblioteca de *property-based testing*.
- **Sanidade de desempenho.** [CompiledExpressionPerformanceTest.kt][perf] aquece com 10 000 avaliações e mede outras 10 000 de `sin(x)*x^2+3`, exigindo menos de 50 ms. O próprio arquivo diz que é sanidade (R7.3), não benchmark.
- **Legado migrado.** [MigratedLegacyCasesTest.kt][legacy] traz os casos úteis do antigo `ArithmeticEngine` e de `TrigonometricFunctions`, como `sin(3π/2) = -1` e `acos(-1) = 3.14159265358979`. Não migrados, segundo o próprio arquivo: módulo (o motor não tem operador de resto) e `atan2` (não há função de dois argumentos).
- **Cobertura.** O design pede no mínimo 90% de linhas no pacote; a tabela §6 de [ordem-de-execucao.md][ordem] registra 97,2% para `core.expression` ao fim da spec 02.

## Referências

- Dijkstra, E. W. *Algol 60 translation: An Algol 60 translator for the X1 and Making a translator for Algol 60*. Mathematisch Centrum, Amsterdam, relatório MR 34/61, 1961. Descrição original do Shunting Yard.
- Hamblin, C. L. "Translation to and from Polish notation". *The Computer Journal*, 5(3), 1962, p. 210–213. Notação pós-fixa e avaliação com pilha.
- Pratt, V. R. "Top Down Operator Precedence". *Proceedings of the 1st Annual ACM SIGACT-SIGPLAN Symposium on Principles of Programming Languages (POPL '73)*, 1973, p. 41–51.
- Aho, A. V.; Lam, M. S.; Sethi, R.; Ullman, J. D. *Compilers: Principles, Techniques, and Tools*. 2. ed. Addison-Wesley, 2006. Análise léxica, descendente recursivo, precedência de operadores e tradução para pós-fixa.
- Parr, T. *The Definitive ANTLR 4 Reference*. Pragmatic Bookshelf, 2013.
- Hutton, G.; Meijer, E. "Monadic Parsing in Haskell". *Journal of Functional Programming*, 8(4), 1998, p. 437–444. Combinadores de parser.
- Goldberg, D. "What Every Computer Scientist Should Know About Floating-Point Arithmetic". *ACM Computing Surveys*, 23(1), 1991, p. 5–48.
- IEEE Std 754-2008. *IEEE Standard for Floating-Point Arithmetic*. Formatos binary64 e decimal128.
- Knuth, D. E. *The Art of Computer Programming, Vol. 2: Seminumerical Algorithms*. 3. ed. Addison-Wesley, 1997. Cap. 4, aritmética de ponto flutuante.
- Documentação do `java.math.BigDecimal` (Java SE 17): https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/math/BigDecimal.html
- Documentação do `java.math.MathContext` (Java SE 17): https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/math/MathContext.html

## Veja também

- [Plano cartesiano e zoom](02-plano-cartesiano-e-zoom.md)
- [Desenho dos gráficos](03-desenho-dos-graficos.md)
- [Análise de funções](04-analise-de-funcoes.md)
- [README](../../../README.md)
- [Arquitetura e algoritmos para um aplicativo de calculadora](../algoritmos-calculadora.md) (documento introdutório)

[engine]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/ExpressionEngine.kt
[compiled]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/CompiledExpression.kt
[normalizer]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/lexer/ExpressionNormalizer.kt
[lexer]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/lexer/Lexer.kt
[postproc]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/lexer/TokenPostProcessor.kt
[validator]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/parser/SyntaxValidator.kt
[shunting]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/parser/ShuntingYardConverter.kt
[bdeval]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/evaluator/BigDecimalRpnEvaluator.kt
[deval]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/evaluator/DoubleRpnEvaluator.kt
[bdmath]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/evaluator/BigDecimalMath.kt
[fmath]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/evaluator/FunctionMath.kt
[token]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/model/Token.kt
[binop]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/model/BinaryOperator.kt
[error]: ../../app/src/main/java/com/br/persistentcalculator/core/expression/model/ExpressionError.kt
[t-engine]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/ExpressionEngineTest.kt
[t-grouping]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/GroupingExpressionEngineTest.kt
[parity]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/BigDecimalDoubleParityTest.kt
[perf]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/CompiledExpressionPerformanceTest.kt
[legacy]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/MigratedLegacyCasesTest.kt
[t-normalizer]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/lexer/ExpressionNormalizerTest.kt
[t-lexer]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/lexer/LexerTest.kt
[t-postproc]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/lexer/TokenPostProcessorTest.kt
[t-validator]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/parser/SyntaxValidatorTest.kt
[t-shunting]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/parser/ShuntingYardConverterTest.kt
[t-bdeval]: ../../app/src/test/java/com/br/persistentcalculator/core/expression/evaluator/BigDecimalRpnEvaluatorTest.kt
[req02]: ../../.kiro/specs/02-motor-expressoes/requirements.md
[design02]: ../../.kiro/specs/02-motor-expressoes/design.md
[req03]: ../../.kiro/specs/03-calculadora-basica/requirements.md
[design03]: ../../.kiro/specs/03-calculadora-basica/design.md
[design04]: ../../.kiro/specs/04-modo-cientifico/design.md
[req05]: ../../.kiro/specs/05-persistencia-operacoes/requirements.md
[req09]: ../../.kiro/specs/09-agrupadores-autocompletar/requirements.md
[design09]: ../../.kiro/specs/09-agrupadores-autocompletar/design.md
[ordem]: ../../.kiro/specs/ordem-de-execucao.md
[specs-readme]: ../../.kiro/specs/README.md
