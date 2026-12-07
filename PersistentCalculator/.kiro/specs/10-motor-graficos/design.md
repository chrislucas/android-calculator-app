# 10 — Motor de gráficos — Design

## Pacotes

```
feature/graph/domain/
├── model/      PlotFunction.kt, Viewport.kt, PlotSegment.kt, PlotPoint.kt, AxisTick.kt, CriticalPoint.kt (ROOT, MINIMUM, MAXIMUM, INTERSECTION)
├── parser/     FunctionDefinitionParser.kt
├── viewport/   ScreenMapper.kt
├── sampling/   FunctionSampler.kt, DiscontinuityDetector.kt
├── axis/       AxisTicks.kt
└── analysis/   NumericDerivative.kt, RootFinder.kt, ExtremaFinder.kt, IntersectionFinder.kt
```

Tudo em `feature.graph.domain` (só a feature de gráficos usa). Se a calculadora ganhar "resolver equação" no futuro, `analysis/` sobe para `core`. Domínio sem Android: a cor é só `colorIndex` (a paleta vem do design system na spec 11).

## Contratos

```kotlin
typealias RealFunction = (Double) -> Double

data class PlotFunction(val id: String, val source: String, val compiled: CompiledExpression, val colorIndex: Int, val isVisible: Boolean = true) {
    fun asRealFunction(angleMode: AngleMode): RealFunction = { x -> compiled.evaluateDouble(x, angleMode) }
}

data class Viewport(val xMin: Double, val xMax: Double, val yMin: Double, val yMax: Double) {
    val width get() = xMax - xMin
    val height get() = yMax - yMin
    fun pan(deltaX: Double, deltaY: Double): Viewport
    fun zoom(factor: Double, focusX: Double, focusY: Double): Viewport   // factor > 1 aproxima
    companion object { fun standard(aspectRatio: Double): Viewport }     // altura/largura da tela
}

class PlotSegment(val xs: DoubleArray, val ys: DoubleArray)            // mesmo tamanho; ≥ 2 pontos

class FunctionSampler(private val discontinuityDetector: DiscontinuityDetector) {   // construtor simples; ligado no Koin pela 11
    fun sample(function: RealFunction, viewport: Viewport, widthPx: Int, heightPx: Int): List<PlotSegment>
}

data class CriticalPoint(val type: CriticalPointType, val x: Double, val y: Double, val functionIds: Set<String>)
```

## Algoritmo de amostragem

```
para cada coluna de pixel i em 0..widthPx: x_i = xMin + i·(width/widthPx); y_i = f(x_i)
para cada par (x_i, x_{i+1}):
    se algum y é NaN/∞ → fecha segmento antes/depois (refina até 6 níveis para achar a borda do domínio, ex. sqrt(x) perto de 0)
    senão se DiscontinuityDetector.isBreak(x_i, y_i, x_{i+1}, y_{i+1}, f, viewport) → fecha segmento
    senão se |Δy_tela| > 2 px e profundidade < 6 → bissecta e repete nos dois meios
    acrescenta pontos ao segmento atual (limite global de 8·widthPx pontos)
```

`DiscontinuityDetector.isBreak`: `|y1 − y0| > viewport.height` **e** `f(xm)` fora de `[min(y0,y1), max(y0,y1)]` alargado em 10% → assíntota/salto; ou sinais opostos com `|f(xm)| > max(|y0|, |y1|)`. Testado com `tan`, `1/x`, `floor`-like via `abs(x)/x`.

## Newton com salvaguarda

```
entrada: f, [a, b] com f(a)·f(b) ≤ 0
x = (a+b)/2
repete até 100:
    fx = f(x); se |fx| == 0 → retorna x
    d = NumericDerivative.at(f, x)
    candidato = x − fx/d
    se d == 0 ou candidato ∉ (a, b) ou |f(candidato)| > |fx| → candidato = (a+b)/2   // bissecção
    atualiza [a, b] mantendo a mudança de sinal
    se |candidato − x| < 1e-12·max(1,|x|) → retorna candidato
    x = candidato
```

Depois, validação de falsa raiz (R5.2) e deduplicação. Seção áurea para extremos com tolerância 1e-10 relativa.

## Decisões de UseCase
Nenhum UseCase: são algoritmos de domínio puros (sem Koin, sem Android). Nas specs 11 e 12, o `GraphViewModel` usa `FunctionDefinitionParser`, `FunctionSampler` e `FunctionAnalyzer` direto, no dispatcher `named(DispatcherNames.DEFAULT)` injetado. A ligação no Koin (`graphModule`) nasce na 11.

## Testes mínimos (TDD)
- `FunctionDefinitionParserTest`: com/sem prefixo, constante, identificador inválido.
- `ViewportTest`: `pan`, `zoom` com foco fixo (o ponto de foco mapeia para o mesmo pixel antes e depois), limites 1e-9/1e9, `standard` respeitando a proporção.
- `ScreenMapperTest`: ida e volta, y invertido.
- `FunctionSamplerTest`: reta gera 1 segmento; `tan(x)` em [−10, 10] gera 7 segmentos e nenhum par de pontos consecutivos atravessa uma assíntota; `1/x` gera 2; `sqrt(x)` em [−5, 5] começa perto de 0 (borda refinada < 0,01); `sin(1/x)` respeita o teto de pontos; limite de `Float`.
- `AxisTicksTest`: `[−10, 10]` → passo 2 ou 5 com o 0; `[0.001, 0.002]`; `[1e6, 1e7]` com notação científica; casas decimais.
- `RootFinderTest`: `x²−2` → `±√2` (1e-12); `sin(x)` em [−10, 10] → 7 raízes (−3π…3π); `tan(x)` não reporta as assíntotas; `x³` (raiz em 0 com derivada 0); `x²` reporta raiz dupla em 0; teto de 50.
- `ExtremaFinderTest`: `x²` mínimo em 0; `sin(x)` máximos em π/2 + 2kπ; `x³` sem extremos.
- `IntersectionFinderTest`: `x²` e `x+2` → `(−1, 1)` e `(2, 4)`.
- `FunctionSamplerPerformanceTest` (sanidade R3.5).

## Desvios na implementação (spec 10)

| Design | Implementado | Motivo |
|---|---|---|
| `PlotPoint.kt` em `model/` | Não criado | Ninguém precisou: a amostragem usa arrays em `PlotSegment` e toda análise devolve `CriticalPoint` (tipo, x, y) |
| `CriticalPoint(type, x, y, functionIds)` | `functionIds` com padrão `emptySet()` | Os buscadores recebem uma `RealFunction` anônima; quem junta funções e análise (a 12) preenche os ids |
| `RootFinder.find` sem tipo de retorno definido | `List<CriticalPoint>` do tipo `ROOT`, como `ExtremaFinder` e `IntersectionFinder` | Uma forma só de resultado para a 12 desenhar |
| "Escala do viewport" nas tolerâncias de R5.2/R5.4 | Mediana de \|f\| nos pontos definidos da amostragem (`SampleGrid.scale`) | A assinatura `find(f, xMin, xMax, samples)` não recebe o viewport; a mediana não se deixa inflar pelos valores perto de assíntotas |
| Raiz dupla quando "um extremo tiver \|f\| < 1e-9 · escala" | Mínimo local estrito de \|f\| sem troca de sinal, refinado pela seção áurea (helper interno `GoldenSectionSearch`, o mesmo do `ExtremaFinder`) | Mesmo critério sem o `RootFinder` depender do `ExtremaFinder` |
| — | `RootFinder` só reporta raízes **isoladas**: `f` exatamente 0 em toda a grade não tem raiz | `f − g` de funções iguais virava 50 "interseções" |
| "Descartar pontos em descontinuidade" (extremos) | Teste de continuidade: `f(x* ± δ)`, δ = passo da grade / 1000, a 10% de `f(x*)` (ou da escala) | Num polo simétrico (`1/x²`) a derivada troca de sinal e a diferença central em `x*` dá quase zero; valor e derivada sozinhos não distinguem polo de pico estreito real |
| `Viewport` com operações limitadas | Construtor exige limites finitos e `max > min`; largura mínima também relativa (1e-11 · \|centro\|) e centro em ±1e12 | Longe da origem, uma largura de 1e-9 fica abaixo da precisão do `Double` e daria `xMin == xMax` |
| `zoomAxes(factorX, factorY, focus)` | `zoomAxes(factorX, factorY, focusX, focusY)`; `zoom` delega a ele | Mesma forma de `zoom` |
| Amostragem: quebra só pelo `DiscontinuityDetector` | Salto maior que a altura do viewport que sobra no último nível de bissecção (ou sem orçamento) também fecha o segmento; vizinhos fora da tela do mesmo lado são ligados sem refinar | Num degrau (`abs(x)/x`) o ponto médio cai num dos lados e o detector não acusa; sem a regra, o degrau virava linha vertical. Ligar o trecho invisível poupa orçamento e evita quebras espúrias na subida de `tan` |
| `AxisTicks.compute` devolve marcas e casas decimais | `AxisScale(step, decimals, isScientific, ticks)` com `AxisTick(value, label)`; rótulo canônico (ponto, `-`, `2E6`) calculado em `BigDecimal`; notação científica por eixo | Separador e sinal do locale são da UI (spec 11, `NumberFormatter`); `BigDecimal` evita `0.30000000000000004`; por eixo, para não misturar `500000` com `1E6` |
| `FunctionDefinitionParser` remove o prefixo | Troca o prefixo por espaços do mesmo tamanho | O lexer ignora espaços: a posição do erro continua a do texto digitado |
| Testes de raiz "erro < 1e-12" | `x² − 2` com 1e-12 absoluto (critério); raízes com \|x\| > 1 com 1e-12 · max(1, \|x\|) | É o critério de parada de R5.2: quando o último passo é bissecção, a precisão é a tolerância relativa |
