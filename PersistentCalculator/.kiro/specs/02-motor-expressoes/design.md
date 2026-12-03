# 02 — Motor de expressões — Design

## Pipeline

```
"2(3+4)×sin(30)"
   │ 1. ExpressionNormalizer   (× ÷ − → * / -, sin⁻¹ → asin, √ → sqrt, pi → π)
   ▼
   │ 2. Lexer (Regex)          → [2][(][3][+][4][)][*][sin][(][30][)]        posições preservadas
   ▼
   │ 3. TokenPostProcessor     → unário/binário, multiplicação implícita: [2][*̇][(]…
   ▼
   │ 4. SyntaxValidator        → máquina de estados ExpectOperand/ExpectOperator ──► SyntaxError(posição, isIncomplete)
   ▼
   │ 5. ShuntingYardConverter  → RPN: 2 3 4 + * 30 sin *
   ▼
   │ 6a. BigDecimalRpnEvaluator ──► Success(BigDecimal) | MathError
   │ 6b. DoubleRpnEvaluator     ──► Double (NaN em erro)
```

## Pacotes

```
core/expression/
├── ExpressionEngine.kt              # fachada: compile, evaluate
├── CompiledExpression.kt            # postfix + evaluate + evaluateDouble
├── model/
│   ├── ExpressionResult.kt          # sealed interface Success/Failure
│   ├── ExpressionError.kt           # sealed interface SyntaxError / MathError
│   ├── EvaluationContext.kt, AngleMode.kt
│   ├── Token.kt                     # sealed interface com posição
│   ├── BinaryOperator.kt, PostfixOperator.kt, GroupingKind.kt
│   ├── MathFunction.kt              # enum: símbolo, sinônimos, aplicação Double, checagem de domínio
│   └── MathConstant.kt              # enum: PI, E (BigDecimal 34 dígitos + Double)
├── lexer/        ExpressionNormalizer.kt, Lexer.kt, TokenPostProcessor.kt
├── parser/       SyntaxValidator.kt, ShuntingYardConverter.kt
└── evaluator/    BigDecimalRpnEvaluator.kt, DoubleRpnEvaluator.kt, BigDecimalMath.kt (pow, factorial, round15)
```

Classes internas (`internal`); públicos só `ExpressionEngine`, `CompiledExpression` e `model/*` usados fora.

## Modelos

```kotlin
sealed interface ExpressionResult<out T> {
    data class Success<T>(val value: T) : ExpressionResult<T>
    data class Failure(val error: ExpressionError) : ExpressionResult<Nothing>
}

sealed interface ExpressionError {
    val position: Int?
    val isIncomplete: Boolean get() = false
}
sealed interface SyntaxError : ExpressionError {
    data object EmptyExpression : SyntaxError { override val position = null; override val isIncomplete = true }
    data class UnexpectedCharacter(override val position: Int) : SyntaxError
    data class MalformedNumber(override val position: Int) : SyntaxError
    data class UnknownIdentifier(val name: String, override val position: Int) : SyntaxError
    data class MissingOperand(override val position: Int, override val isIncomplete: Boolean) : SyntaxError
    data class UnbalancedParentheses(override val position: Int, override val isIncomplete: Boolean) : SyntaxError
    data class EmptyParentheses(override val position: Int) : SyntaxError
    data class FunctionWithoutParenthesis(val function: MathFunction, override val position: Int) : SyntaxError
}
sealed interface MathError : ExpressionError {
    override val position: Int? get() = null
    data object DivisionByZero : MathError
    data class DomainError(val function: MathFunction?) : MathError   // null = potência
    data object Overflow : MathError
    data class UndefinedVariable(val name: String) : MathError
}

sealed interface Token {
    val position: Int
    data class Number(val value: BigDecimal, override val position: Int) : Token
    data class Constant(val constant: MathConstant, override val position: Int) : Token
    data class Variable(val name: String, override val position: Int) : Token
    data class Binary(val operator: BinaryOperator, val isImplicit: Boolean, override val position: Int) : Token
    data class UnaryMinus(override val position: Int) : Token
    data class UnaryPlus(override val position: Int) : Token
    data class Postfix(val operator: PostfixOperator, override val position: Int) : Token
    data class Function(val function: MathFunction, override val position: Int) : Token
    data class OpenGroup(val kind: GroupingKind, override val position: Int) : Token
    data class CloseGroup(val kind: GroupingKind, override val position: Int) : Token
}
enum class GroupingKind { PARENTHESIS }   // a spec 09 acrescenta BRACKET e BRACE
```

`Token.Number` guarda `BigDecimal`; o avaliador `Double` pré-converte a lista para um array de operações na compilação (R7.1).

## Lexer por Regex

```kotlin
private val TOKEN_REGEX = Regex(
    """(?<number>\d+(?:\.\d*)?(?:E[+-]?\d+)?|\.\d+(?:E[+-]?\d+)?)""" +
    """|(?<identifier>[a-zA-Zπ]+)""" +
    """|(?<operator>[+\-*/^])""" +
    """|(?<postfix>[!%])""" +
    """|(?<open>\()|(?<close>\))"""
)
```

Varredura: `TOKEN_REGEX.matchAt(input, index)` (ou `find` + checagem de `range.first == index`); se não casar, `UnexpectedCharacter(index)`. Depois de um número, se o próximo caractere for `.` ou dígito, `MalformedNumber`. Identificadores são resolvidos na ordem: função (seguida de `(`), constante, variável permitida; senão `UnknownIdentifier`. Identificadores colados como `πx` ou `xπ` são separados pelo resolvedor (casa o maior prefixo conhecido, repete), o que permite `2πx`.

## Máquina de estados do validador

| Estado | Token aceito | Próximo estado |
|---|---|---|
| ExpectOperand | número, constante, variável | ExpectOperator |
| ExpectOperand | unário, função (+ `(` obrigatório), `(` | ExpectOperand |
| ExpectOperator | binário (explícito ou implícito) | ExpectOperand |
| ExpectOperator | pós-fixo | ExpectOperator |
| ExpectOperator | `)` (com `(` aberto) | ExpectOperator |

Fim da entrada: em `ExpectOperand` → `MissingOperand(isIncomplete = true)`; com `(` aberto → `UnbalancedParentheses(isIncomplete = true)`. Token inválido no meio → erro com `isIncomplete = false`.

## Avaliação `BigDecimal`

- Pilha de `Operand(value: BigDecimal, isPercent: Boolean)`. `%` empilha `value/100` com `isPercent = true`. `+`/`-` binários com operando direito `isPercent` calculam `left ± left × right` (porcentagem contextual, R6.9). Qualquer outra operação consome o valor normal e o resultado tem `isPercent = false`.
- `BigDecimalMath.roundTranscendental(Double)`: `BigDecimal(value).round(MathContext(15))`, depois o *snap* de zero de R6.3; `NaN`/`Infinity` viram `DomainError`/`Overflow`.
- `pow`: inteiro → `base.pow(n, DECIMAL128)` (negativo: `ONE.divide(base.pow(-n), DECIMAL128)`); não inteiro → `Math.pow` + arredondamento de 15 dígitos.
- Fatorial: `BigInteger` iterativo; checa inteiro (`stripTrailingZeros().scale() <= 0`) e limites.
- Overflow: após cada operação, `value.abs() > MAX_MAGNITUDE (1E9999)`.

## Avaliação `Double`

Na compilação, a RPN vira um `IntArray` de *opcodes* + `DoubleArray` de constantes; a avaliação usa uma pilha `DoubleArray` pré-alocada do tamanho máximo calculado na compilação. Variável única `x` tem atalho `evaluateDouble(x: Double, angleMode)`. A `CompiledExpression` é imutável e *thread-safe* (pilha alocada por chamada, ou `ThreadLocal` se o perfil pedir).

## Decisões de UseCase
Nenhum UseCase: `core.expression` é biblioteca de domínio pura. Os ViewModels (03, 11) usam `ExpressionEngine` direto, trocando para o dispatcher `DEFAULT` injetado. A ligação no Koin (`expressionModule = module { single { ExpressionEngine() } }` em `core.di`, incluído em `coreModules`) fica fora do pacote `core.expression`, que não importa Koin.

## Testes mínimos (TDD: escrever antes)

`LexerTest`, `TokenPostProcessorTest`, `SyntaxValidatorTest`, `ShuntingYardConverterTest` (RPN esperada), `BigDecimalRpnEvaluatorTest`, `DoubleRpnEvaluatorTest`, `ExpressionEngineTest` (ponta a ponta), `BigDecimalDoubleParityTest`, `CompiledExpressionPerformanceTest` (sanidade, R7.3).

Tabela mínima de `ExpressionEngineTest` (RAD salvo indicação):

| Entrada | Esperado |
|---|---|
| `2+3*4` | `14` |
| `(2+3)*4` | `20` |
| `2^3^2` | `512` |
| `-2^2` | `-4` |
| `2^-1` | `0.5` |
| `2*-3` | `-6` |
| `--3` | `3` |
| `0.1+0.2` | `0.3` |
| `1/3*3` | `1` (com DECIMAL128 o resultado é `0.999…9`, arredondado na exibição; o teste confere com `compareTo` após `round(MathContext(30))`) |
| `2(3+4)` | `14` |
| `(1+2)(3+4)` | `21` |
| `2π` | `6.283185307179586476925286766559006` |
| `1/2π` | igual a `π/2` avaliado pelo motor (prova que a implícita é `(1/2)·π`, não `1/(2π)`) |
| `5!` | `120` |
| `0!` | `1` |
| `3!^2` | `36` |
| `50+10%` | `55` |
| `200−5%` | `190` |
| `50×10%` | `5` |
| `(50+10)%` | `0.6` |
| `sin(30)` DEG | `0.5` |
| `cos(90)` DEG | `0` |
| `sin(π)` | `0` |
| `asin(1)` DEG | `90` |
| `tan(90)` DEG | `DomainError(TAN)` |
| `sqrt(-4)` | `DomainError(SQRT)` |
| `√(16)` | `4` |
| `ln(0)` | `DomainError(LN)` |
| `log(1000)` | `3` |
| `e^1` | `2.718281828459045235360287471352662` |
| `(-8)^(1/3)` | `DomainError(null)` |
| `0^0` | `1` |
| `1/0` | `DivisionByZero` |
| `1.2E3+1` | `1201` |
| `2+` | `MissingOperand(isIncomplete = true)` |
| `(2+3` | `UnbalancedParentheses(isIncomplete = true)` |
| `2+3)` | `UnbalancedParentheses(isIncomplete = false)` |
| `()` | `EmptyParentheses` |
| `sin 30` | `FunctionWithoutParenthesis` |
| `1.2.3` | `MalformedNumber(position = 3)` |
| `2#3` | `UnexpectedCharacter(1)` |
| `foo(2)` | `UnknownIdentifier("foo", 0)` |
| `` (vazio) | `EmptyExpression` |
| `1001!` | `Overflow` |
| `10^99999` | `Overflow` |
| `2x` com x=3 | `6` |
| `2x` sem x | `UnknownIdentifier` (x não permitido) / `UndefinedVariable` (permitido sem valor) |

`ShuntingYardConverterTest`: `2+3*4 → 2 3 4 × +`; `(2+3)*4 → 2 3 + 4 ×`; `2^3^2 → 2 3 2 ^ ^`; `-2^2 → 2 2 ^ neg`; `sin(30)+1 → 30 sin 1 +`.

## Cobertura
Configurar no `jacocoDebugCoverageVerification` (spec 00) uma regra por pacote: `com.br.persistentcalculator.core.expression*` com mínimo de **90% de linhas**.

## Riscos
- Porcentagem contextual e multiplicação implícita têm convenções diferentes entre calculadoras: a tabela acima é o contrato; mudanças nela exigem atualizar `produto.md`.
- `1/3*3`: DECIMAL128 não fecha em `1` exato; a exibição (spec 03, 12 dígitos) mostra `1`. Não "consertar" no motor.
