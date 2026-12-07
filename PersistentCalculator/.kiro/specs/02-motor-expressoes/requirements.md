# 02 — Motor de expressões — Requisitos

## Introdução

Implementa em `core.expression` o motor recomendado por [`docs/algoritmos-calculadora.md`](../../../docs/algoritmos-calculadora.md) (Parte 2): **tokenizar com Regex → validar a sintaxe → Shunting Yard (infixa → RPN) → avaliar a pilha RPN**, com as boas práticas do documento (operador unário, precisão decimal, multiplicação implícita). É Kotlin puro, sem Android, feito com TDD. Atende a calculadora (03, 04, 09) com `BigDecimal` e os gráficos (10–12) com `Double`, compilando a expressão uma vez e avaliando muitas.

Substitui `ArithmeticEngine` e `TrigonometricFunctions` (legado), migrando os casos de teste úteis.

## Requisitos

### R1 — API pública
1. `ExpressionEngine.evaluate(expression, context)` SHALL devolver `ExpressionResult<BigDecimal>`: `Success(value)` ou `Failure(error: ExpressionError)`. O motor **não lança exceção** para entrada inválida nem para erro matemático.
2. `ExpressionEngine.compile(expression, allowedVariables)` SHALL devolver `ExpressionResult<CompiledExpression>`; `CompiledExpression` SHALL expor `postfixNotation: String` (ex.: `2 3 4 × +`), `variables: Set<String>`, `evaluate(context): ExpressionResult<BigDecimal>` e `evaluateDouble(variableValues, angleMode): Double`.
3. `EvaluationContext` SHALL conter `angleMode` (`RAD` padrão, `DEG`) e `variables: Map<String, BigDecimal>`.
4. O pacote `core.expression` SHALL ser Kotlin/JVM puro: sem `android.*`, sem `R`, sem Compose, sem Koin (construtores simples; a ligação no Koin fica em `core.di`).

### R2 — Tokenização (Lexer por Regex)
1. O lexer SHALL reconhecer: números decimais (`12`, `0.5`, `.5`, `3.`), números em notação científica com `E` maiúsculo (`1.2E15`, `3E-4`, para continuar a partir de resultados exibidos assim), operadores `+ - * / ^`, sinônimos de exibição `× ÷ −`, pós-fixos `!` e `%`, parênteses, constantes `π`/`pi` e `e`, funções e variáveis permitidas.
2. Funções SHALL ser: `sin cos tan asin acos atan ln log sqrt abs exp`, com os sinônimos de exibição `sin⁻¹ cos⁻¹ tan⁻¹ √`. Toda função SHALL ser seguida de `(`.
3. Espaços SHALL ser ignorados. Cada token SHALL guardar a posição (índice do caractere) de origem.
4. Caractere ou identificador desconhecido SHALL gerar `SyntaxError.UnexpectedCharacter(position)` ou `SyntaxError.UnknownIdentifier(name, position)`; número malformado (`1.2.3`) SHALL gerar `SyntaxError.MalformedNumber(position)`.

### R3 — Pré-processamento
1. **Multiplicação implícita** SHALL ser inserida entre (número | constante | variável | `)` | pós-fixo) e (número | constante | variável | função | `(`): `2(3+4)`, `(1+2)(3)`, `2π`, `3x`, `2sin(30)`, `πe`.
2. **Operador unário**: `-` e `+` SHALL ser unários no início, depois de `(`, de operador binário ou de unário. `-` unário tem precedência **menor** que `^` e maior que `*`/`/`: `-2^2 = -4`, `2^-1 = 0.5`, `2*-3 = -6`, `--3 = 3`.

### R4 — Validação de sintaxe (antes do Shunting Yard)
1. SHALL detectar e devolver erro tipado com posição: expressão vazia (`EmptyExpression`), operando faltando (`MissingOperand`: `2+`, `*3`, `2**3`), parênteses desbalanceados (`UnbalancedParentheses`: `(2+3`, `2+3)`), parênteses vazios (`EmptyParentheses`: `()`), função sem parênteses (`FunctionWithoutParenthesis`: `sin 30`), pós-fixo sem operando (`MissingOperand`: `%5`, `!`).
2. Cada `ExpressionError` SHALL expor `isIncomplete: Boolean`, verdadeiro quando a expressão pode virar válida só **acrescentando** caracteres no fim (`2+`, `(2+3`, `sin(`). A calculadora usa isso para não mostrar erro enquanto o usuário digita.

### R5 — Shunting Yard
1. SHALL converter a sequência de tokens em RPN respeitando precedência e associatividade:

| Nível (maior primeiro) | Operadores | Associatividade |
|---|---|---|
| 5 | pós-fixos `!`, `%` | — (aplicam ao operando à esquerda) |
| 4 | `^` | **direita** (`2^3^2 = 512`) |
| 3 | `-` e `+` unários | direita |
| 2 | `*`, `/`, multiplicação implícita | esquerda (`1/2π = (1/2)·π`) |
| 1 | `+`, `-` binários | esquerda |

2. Funções SHALL ir para a pilha e sair ao fechar o parêntese correspondente.

### R6 — Avaliação RPN com `BigDecimal`
1. Aritmética (`+ - * /`) SHALL usar `BigDecimal` com `MathContext.DECIMAL128`: `0.1+0.2 = 0.3`, `1/3 = 0.3333…` (34 dígitos).
2. `^` com expoente inteiro (|n| ≤ 9999) SHALL ser exato via `BigDecimal.pow`; expoente não inteiro SHALL usar `Math.pow` (`Double`); base negativa com expoente não inteiro SHALL gerar `MathError.DomainError`. `0^0 = 1`; `0^-1` SHALL gerar `DivisionByZero`.
3. Funções transcendentais SHALL usar `kotlin.math` em `Double` e converter o resultado para `BigDecimal` arredondado a **15 dígitos significativos**. Para `sin`/`cos`/`tan`, resultado com |valor| < 1e-14 vindo de argumento com |arg| > 1e-7 SHALL virar `0` (`sin(π) = 0`, `cos(90°) = 0`).
4. **Modo de ângulo**: em `DEG`, `sin/cos/tan` convertem a entrada de graus para radianos e `asin/acos/atan` devolvem graus. `sin(30)` em DEG = `0.5`; `asin(1)` em DEG = `90`.
5. **Domínio** (`MathError.DomainError(function)`): `sqrt(x<0)`, `ln(x≤0)`, `log(x≤0)`, `asin/acos(|x|>1)`, `tan` em 90° + k·180° (DEG) ou com |cos(x)| < 1e-12 (RAD), fatorial de não inteiro ou negativo.
6. `/0` SHALL gerar `MathError.DivisionByZero`.
7. **Fatorial** `n!` SHALL ser exato (`BigInteger`) para inteiros 0 ≤ n ≤ 1000; acima, `MathError.Overflow`.
8. Resultado com |valor| > 1E9999 SHALL gerar `MathError.Overflow`.
9. **Porcentagem contextual**: `a + b%` = `a + a·b/100` e `a − b%` = `a − a·b/100` quando `b%` é o operando direito imediato do `+`/`−`; em qualquer outra posição, `b% = b/100`. Exemplos: `50+10% = 55`, `200−5% = 190`, `50×10% = 5`, `10% = 0.1`, `(50+10)% = 0.6`.
10. Constantes SHALL valer `π = 3.141592653589793238462643383279503` e `e = 2.718281828459045235360287471352662` (34 dígitos).
11. Variável sem valor no contexto SHALL gerar `MathError.UndefinedVariable(name)`.
12. O resultado SHALL sair normalizado (`stripTrailingZeros`), sem `-0`.

### R7 — Avaliação RPN com `Double` (gráficos)
1. `CompiledExpression.evaluateDouble` SHALL avaliar a mesma RPN em `Double`, **sem alocar por avaliação além do necessário** e sem lançar: erro de domínio, divisão por zero e afins SHALL resultar em `Double.NaN` (ou ±∞ quando matematicamente for o caso, como `1/0⁺`).
2. A semântica (precedência, unário, porcentagem, modo de ângulo) SHALL ser idêntica à do avaliador `BigDecimal`; um teste SHALL comparar os dois em uma tabela de expressões (diferença relativa < 1e-12).
3. Compilar uma vez e avaliar 10 000 vezes `sin(x)*x^2+3` SHALL levar menos de 50 ms numa JVM de desenvolvimento (teste de sanidade, não de benchmark).

### R8 — Legado
1. `ArithmeticEngine`, `TrigonometricFunctions` e seus testes SHALL ser removidos; os casos úteis (0.1+0.2, 1/3, divisão por zero, módulo se aplicável, potências, trigonometria) SHALL ser migrados para os testes do motor.
