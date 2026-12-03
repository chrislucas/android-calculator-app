# 10 — Motor de gráficos — Requisitos

## Introdução

Domínio puro (Kotlin, `Double`, TDD) que transforma funções `f(x)` em **curvas desenháveis** e em **dados de análise**: viewport e transformações de tela, amostragem adaptativa com detecção de descontinuidades, marcas de eixo "bonitas", derivada numérica, **raízes** (método de Newton com salvaguarda, como recomenda `docs/algoritmos-calculadora.md` Parte 2 §2 para "plotagem de gráficos com cálculo de interseções e raízes"), extremos e interseções. Usa `CompiledExpression.evaluateDouble` da spec 02 (compila uma vez, avalia milhares). A tela vem na spec 11; a análise visual, na 12.

## Requisitos

### R1 — Definição de função
1. `FunctionDefinitionParser` SHALL aceitar `x^2`, `y = x^2` e `f(x) = x^2` (prefixos opcionais removidos), compilando com a variável permitida `x`.
2. Expressão sem `x` SHALL ser aceita (função constante, ex.: `3`); identificador diferente de `x` SHALL gerar o erro do motor.
3. `PlotFunction` SHALL conter `id`, `source` (texto original), `compiled`, `colorIndex` e `isVisible`.

### R2 — Viewport
1. `Viewport(xMin, xMax, yMin, yMax)` SHALL garantir `xMax > xMin`, `yMax > yMin` e largura/altura entre `1e-9` e `1e9` (operações que violariam são limitadas, não lançam).
2. SHALL oferecer `pan(deltaX, deltaY)` em unidades do mundo, `zoom(factor, focusX, focusY)` mantendo o ponto de foco fixo na tela, `zoomAxes(factorX, factorY, focus)` para pinça anisotrópica opcional, e `standard(aspectRatio)` = `x ∈ [−10, 10]` com `y` centrado em 0 respeitando a proporção da tela (unidades quadradas).
3. `ScreenMapper(viewport, widthPx, heightPx)` SHALL converter mundo ↔ tela (y invertido) e ida e volta SHALL ser identidade dentro de 1e-9 relativo.

### R3 — Amostragem
1. `FunctionSampler.sample(function, viewport, widthPx, heightPx)` SHALL devolver `List<PlotSegment>`, cada segmento uma polilinha contínua em coordenadas do **mundo**.
2. Amostragem base: um ponto por pixel horizontal; refinamento adaptativo por bissecção entre pontos vizinhos cuja diferença vertical na tela passe de 2 px, até profundidade 6; teto de `8 × widthPx` pontos por função.
3. O segmento SHALL ser **quebrado** em: valor `NaN`/infinito; descontinuidade detectada (salto vertical maior que a altura do viewport em que o ponto médio **não** fica entre os vizinhos, caso de `tan(x)` e `1/x`). Uma assíntota **nunca** gera linha vertical ligando `+∞` a `−∞`.
4. Valores muito fora da tela SHALL ser limitados a `yMin − 10·altura` / `yMax + 10·altura` para o desenho não estourar `Float`.
5. Para `widthPx = 1080`, amostrar `sin(x)·x` SHALL levar < 20 ms numa JVM de desenvolvimento (sanidade).

### R4 — Eixos
1. `AxisTicks.compute(min, max, targetCount = 8)` SHALL devolver marcas em passos "bonitos" (1, 2 ou 5 × 10ᵏ), incluindo o 0 quando estiver no intervalo, e o número de casas decimais necessário para os rótulos.
2. Rótulos fora de `[1e-4, 1e6)` SHALL usar notação científica.

### R5 — Análise numérica
1. `NumericDerivative.at(f, x)` SHALL usar diferença central com passo `h = ∛ε · max(1, |x|)`.
2. `RootFinder.find(f, xMin, xMax, samples)` SHALL: localizar mudanças de sinal (e zeros exatos) na amostragem; refinar cada intervalo com **Newton com salvaguarda** (passo de Newton com a derivada numérica; se sair do intervalo ou não reduzir |f|, faz bissecção) até `|Δx| < 1e-12·max(1,|x|)` ou 100 iterações; **descartar** falsas raízes de descontinuidade (|f| no ponto refinado > 1e-6 · escala do viewport); deduplicar raízes a menos de 1e-9 relativo.
3. `ExtremaFinder.find(f, xMin, xMax, samples)` SHALL localizar mudanças de sinal da derivada numérica e refinar com **busca da seção áurea**, classificando `MINIMUM`/`MAXIMUM`; descartar pontos em descontinuidade.
4. **Raízes duplas** (tangentes ao eixo, como `x²` em 0) SHALL ser reportadas como raiz quando um extremo tiver |f| < 1e-9 · escala.
5. `IntersectionFinder.find(f, g, xMin, xMax, samples)` SHALL ser `RootFinder` sobre `h(x) = f(x) − g(x)`, devolvendo os pontos `(x, f(x))`.
6. Toda análise SHALL se limitar ao intervalo `x` do viewport e SHALL terminar em tempo limitado (teto de raízes/extremos: 50 por função).
