# Desenho dos gráficos: de `f(x)` digitada à curva na tela

> Como a tela de gráficos do PersistentCalculator transforma um texto como `x^2-4`, `tan(x)`, `1/x`, `sin(1/x)` ou `abs(x)/x` numa polilinha fiel, sem ligar assíntotas, dentro de um custo limitado (specs 10 e 11).

## Sumário

1. [O problema](#1-o-problema)
2. [Da definição digitada à função real](#2-da-definição-digitada-à-função-real)
3. [Amostragem adaptativa](#3-amostragem-adaptativa)
4. [Detecção de descontinuidades](#4-detecção-de-descontinuidades)
5. [Alternativas consideradas](#5-alternativas-consideradas)
6. [Pipeline de concorrência](#6-pipeline-de-concorrência)
7. [Desenho no Canvas](#7-desenho-no-canvas)
8. [Desempenho](#8-desempenho)
9. [Limitações conhecidas](#9-limitações-conhecidas)
10. [Referências](#10-referências)
11. [Veja também](#veja-também)

## 1. O problema

Desenhar $y = f(x)$ num retângulo de $W \times H$ pixels parece trivial: calcule $f$ em cada coluna e ligue os pontos. A dificuldade está nas funções que o usuário digita de verdade:

| Função | O que dá errado com "um ponto por pixel e ligar tudo" |
|---|---|
| `tan(x)`, `1/x` | Os vizinhos de um polo valem $+10^{3}$ e $-10^{3}$; ligá-los desenha uma linha vertical que não pertence ao gráfico. |
| `sin(1/x)` perto de 0 | A função oscila infinitas vezes em qualquer vizinhança de 0; um ponto por pixel produz *aliasing* (uma curva lenta e falsa). |
| `sqrt(x)`, `ln(x)` | Fora do domínio o avaliador devolve `NaN`; a curva tem que começar exatamente na borda do domínio, e não no primeiro pixel definido. |
| `x^2-4` com zoom afastado | Trechos íngremes: dois pixels vizinhos ficam a centenas de pixels de distância na vertical, e a reta entre eles corta a parábola. |
| `abs(x)/x` | Degrau: salto finito, sem polo. Não é assíntota, mas também não deveria virar linha vertical. |

Além da fidelidade, há restrições de engenharia: a amostragem roda a cada quadro de arraste ou pinça, para até 6 funções ao mesmo tempo, num celular. O custo precisa de um teto conhecido.

O app resolve o problema em três camadas:

```mermaid
flowchart LR
    T["texto: tan(x)"] --> P["FunctionDefinitionParser<br/>compila uma vez"]
    P --> R["RealFunction<br/>(Double) -> Double"]
    R --> S["FunctionSampler<br/>+ DiscontinuityDetector"]
    S --> G["List&lt;PlotSegment&gt;<br/>coordenadas do mundo"]
    G --> C["drawCurves<br/>um Path por segmento"]
```

## 2. Da definição digitada à função real

[FunctionDefinitionParser.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/parser/FunctionDefinitionParser.kt) aceita `x^2`, `y = x^2` e `f(x) = x^2`. O prefixo opcional é reconhecido pela expressão regular `^\s*(?:y|f\s*\(\s*x\s*\))\s*=` e **trocado por espaços do mesmo tamanho**, não cortado: como o lexer ignora espaços, a posição de um erro continua sendo a do texto digitado (`y = t+1` acusa o `t` na posição 4). A compilação permite uma única variável, `x`.

O resultado é um [CompiledExpression](../../app/src/main/java/com/br/persistentcalculator/core/expression/CompiledExpression.kt): a expressão já validada e convertida para notação polonesa reversa (RPN). Para os gráficos importa o avaliador em `Double` ([DoubleRpnEvaluator.kt](../../app/src/main/java/com/br/persistentcalculator/core/expression/evaluator/DoubleRpnEvaluator.kt)), que na construção traduz a RPN para *opcodes* em `IntArray` e constantes em `DoubleArray`, e calcula o tamanho máximo da pilha. Cada avaliação só aloca a pilha e percorre o vetor de *opcodes*. O avaliador **nunca lança**: erro de domínio vira `NaN`, divisão por zero e estouro viram $\pm\infty$. É essa convenção que a amostragem explora: "indefinido" é simplesmente `!y.isFinite()`.

Exemplos da semântica, conferidos em [FunctionMath.kt](../../app/src/main/java/com/br/persistentcalculator/core/expression/evaluator/FunctionMath.kt): `sqrt` de negativo e `ln`/`log` de $x \le 0$ dão `NaN` (`ln(0)` é erro de domínio, não $-\infty$); `tan` dá `NaN` quando $|\cos x| < 10^{-12}$ (em radianos); `1/0` dá $+\infty$ e `abs(0)/0` dá `NaN`.

O modelo de domínio é mínimo ([PlotFunction.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/model/PlotFunction.kt)):

```kotlin
typealias RealFunction = (Double) -> Double

data class PlotFunction(val id: String, val source: String, val compiled: CompiledExpression, val colorIndex: Int, val isVisible: Boolean = true) {
    fun asRealFunction(angleMode: AngleMode): RealFunction = { x -> compiled.evaluateDouble(x, angleMode) }
}
```

Compila-se uma vez (na validação do campo, 300 ms depois da última tecla, no dispatcher `DEFAULT`, em [GraphFunctions.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphFunctions.kt)) e avalia-se milhares de vezes por quadro. O `CompiledExpression` é imutável e *thread-safe*, por isso várias corrotinas podem avaliá-lo em paralelo. Lexer, *shunting-yard* e as duas aritméticas estão em [Expressões numéricas](01-expressoes-numericas.md).

## 3. Amostragem adaptativa

Tudo nesta seção está em [FunctionSampler.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/sampling/FunctionSampler.kt). A assinatura é:

```kotlin
fun sample(function: RealFunction, viewport: Viewport, widthPx: Int, heightPx: Int): List<PlotSegment>
```

O resultado são **polilinhas em coordenadas do mundo** (não da tela). Essa escolha é o que permite à tela redesenhar as curvas antigas com o viewport novo enquanto a amostragem nova não chega (seção 6).

### 3.1 Grade inicial

Um ponto por coluna de pixel, bordas inclusive: $W + 1$ avaliações.

$$x_i = x_{\min} + i \cdot \Delta x,\qquad \Delta x = \frac{x_{\max} - x_{\min}}{W},\qquad i = 0, \dots, W$$

O último ponto é atribuído como `viewport.xMax` em vez de `xMin + W·step`, para não perder a borda direita por arredondamento. Uma função constante (`3`) em 100 px produz exatamente 101 pontos e nenhum refinamento (teste `given flat function ... one point per pixel without refinement`).

### 3.2 Decisão por par de vizinhos

Para cada par $(x_0, y_0), (x_1, y_1)$ o método `connect` decide, nesta ordem:

```mermaid
flowchart TD
    A["par (x0, y0) - (x1, y1), profundidade d"] --> B{"y0 e y1 indefinidos?"}
    B -- sim --> N["nada: o segmento já está fechado"]
    B -- não --> C{"só um definido?"}
    C -- sim --> C1{"pode refinar?"}
    C1 -- sim --> BI["bissecta: avalia f(xm) e repete nas duas metades"]
    C1 -- não --> DE["borda do domínio: fecha ou abre o segmento"]
    C -- não --> D{"os dois fora da tela, do mesmo lado?"}
    D -- sim --> L["liga: acrescenta (x1, y1)"]
    D -- não --> E{"DiscontinuityDetector acusa quebra?"}
    E -- sim --> E1{"pode refinar?"}
    E1 -- sim --> BI
    E1 -- não --> BR["fecha o segmento antes de x1"]
    E -- não --> F{"salto vertical maior que 2 px e pode refinar?"}
    F -- sim --> BI
    F -- não --> S{"no último nível, salto > 2 px com metade do salto da coluna, e as sondagens dizem degrau?"}
    S -- sim --> BR
    S -- não --> G{"salto maior que a altura do viewport?"}
    G -- sim --> BR
    G -- não --> L
```

"Pode refinar" é `depth < 6 && budget.isAvailable()` (orçamento na seção 3.4). O código correspondente é curto o bastante para ler inteiro:

```kotlin
when {
    !defined0 && !defined1 -> Unit
    defined0 != defined1 -> if (canRefine(depth)) bisect(x0, y0, x1, y1, depth) else domainEdge(defined0, x1, y1)
    isOffScreenOnSameSide(y0, y1) -> current.add(x1, clamp(y1))
    discontinuityDetector.isBreak(x0, y0, x1, y1, function, viewport) ->
        if (canRefine(depth)) bisect(x0, y0, x1, y1, depth) else breakBefore(x1, y1)
    abs(y1 - y0) > REFINE_ABOVE_PX * worldPerPixelY && canRefine(depth) -> bisect(x0, y0, x1, y1, depth)
    isLeftoverStep(x0, y0, x1, y1, depth) -> breakBefore(x1, y1)
    abs(y1 - y0) > viewport.height -> breakBefore(x1, y1)
    else -> current.add(x1, clamp(y1))
}
```

`isLeftoverStep` é o teste de degrau da seção 4.4.

A invariante que mantém tudo coerente está no comentário de `connect`: *se $y_0$ é finito, o segmento atual termina em $(x_0, y_0)$; senão, está fechado*. A bissecção chama `connect` na metade esquerda e depois na direita, então os pontos entram no segmento em ordem crescente de $x$ (busca em profundidade, da esquerda para a direita).

### 3.3 Critério de refinamento

O critério é **o salto vertical na tela**, não a curvatura nem o desvio do ponto médio:

$$|y_1 - y_0| > 2\,\delta_y,\qquad \delta_y = \frac{y_{\max} - y_{\min}}{H}$$

Ou seja: se dois vizinhos ficam a mais de 2 px de distância na vertical, avalia-se o meio. É um critério barato (não precisa de um terceiro ponto para decidir) e alinhado ao objetivo visual: depois do refinamento, cada trecho reto da polilinha sobe ou desce no máximo cerca de 2 px, então o erro de corda fica abaixo da espessura do traço (2,5 dp, seção 7).

Consequências diretas da escolha:

- **Trechos planos não custam nada**: `sin(x)` no viewport padrão não é refinada (tabela da seção 3.9).
- **Retas íngremes são refinadas mesmo sem precisar**: uma reta não tem erro de corda, mas o critério só olha o salto. O custo é limitado pela profundidade e pelo orçamento.
- **Picos estreitos entre duas amostras de mesmo valor não são vistos.** Se $f(x_0) \approx f(x_1)$, nada dispara a bissecção, por mais que $f$ oscile entre eles. É a limitação clássica de qualquer método que só avalia pontos (seção 5).

### 3.4 Profundidade, orçamento e escala das tolerâncias

| Constante (`FunctionSampler`) | Valor | Efeito |
|---|---|---|
| `MAX_DEPTH` | 6 | No máximo $2^6 = 64$ subintervalos por coluna; o menor passo é $\Delta x / 64$. |
| `MAX_POINTS_PER_PIXEL` | 8 | Teto de $8W$ pontos por função. |
| `REFINE_ABOVE_PX` | 2,0 | Limiar do salto vertical, em pixels. |
| `CLAMP_SCREENS` | 10,0 | $y$ limitado a 10 alturas do viewport acima e abaixo. |
| `INITIAL_CAPACITY` | 256 | Capacidade inicial dos arrays do segmento em construção. |

O orçamento de bissecções é $B = 8W - (W + 1)$: a grade inicial já gastou $W+1$ avaliações. Ele é dividido pela classe `RefinementBudget`:

- cada coluna recebe uma **cota** de `COLUMN_SHARE` = 6 bissecções, renovada quando a coluna começa;
- o que a coluna não usa vai para um **fundo comum**, que começa com $B - 6W = W - 1$;
- uma bissecção gasta primeiro a cota da coluna e, esgotada ela, o fundo; `canRefine` exige uma das duas.

Como cada bissecção acrescenta no máximo um ponto, o total de pontos fica $\le 8W$ (teste `given wildly oscillating function ... the point budget is respected`, com `sin(1/x)`). As sondagens do teste de degrau (seção 4.4) saem do mesmo orçamento sem acrescentar pontos.

Todas as tolerâncias da amostragem estão na escala do **viewport**: 2 px de $\delta_y$, a altura do viewport, 10 alturas no *clamp*. A linha 10 da tabela §6 de [ordem-de-execucao.md](../../.kiro/specs/ordem-de-execucao.md) registra "escala das tolerâncias = mediana de $|f|$", mas isso vale para a **análise** (raízes e extremos, `SampleGrid.scale` em [SampleGrid.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/SampleGrid.kt)), cuja assinatura não recebe o viewport. O desenho não usa a mediana. Ver [Análise de funções](04-analise-de-funcoes.md).

Por que cota e fundo, e não um contador só? Até o PR #20, o orçamento era um contador **global e consumido da esquerda para a direita**: numa função que esgotava o teto, a metade esquerda recebia todo o refinamento e a direita ficava com a grade crua (`sin(1/x)` em $[-1, 1]$ com 300 px: 2 207 pontos à esquerda de 0 e 192 à direita). Com a cota, nenhuma coluna fica sem refinamento. O fundo atende as colunas que precisam de mais que 6 bissecções, como as vizinhas de uma assíntota, que descem até a profundidade 6 dos dois lados. Ainda sobra assimetria: o fundo é gasto por ordem de chegada, então as colunas da esquerda o usam primeiro. O teste `given oscillation on both sides of the middle ... the right side is not starved by the left` exige que a direita tenha pelo menos um terço dos pontos da esquerda.

### 3.5 `NaN`, infinito e bordas do domínio

Quando só um dos vizinhos é definido, a borda do domínio está entre eles. O amostrador bissecta até a profundidade 6 sempre em direção à borda: a metade com os dois lados indefinidos é descartada, a metade com os dois definidos segue o caminho normal, e a metade mista é bissectada de novo. No fim, `domainEdge` fecha o segmento (lado esquerdo definido) ou abre um novo no ponto definido (lado direito definido). A borda fica localizada a menos de $\Delta x / 64$:

- `sqrt(x)` em $[-5, 5]$ com 100 px começa em $x \in [0, 0{,}01)$ (teste `given sqrt from minus five to five ...`).
- `sqrt(x^2-4)` em 200 px vira dois segmentos, terminando em $(-2{,}1, -2]$ e começando em $[2, 2{,}1)$.
- `sqrt(-1-x^2)`, indefinida em todo lugar, não gera segmento algum.

A profundidade finita tem um efeito visível quando $f \to \pm\infty$ na borda do domínio. Para `ln(x)` no viewport padrão com margem (seção 6), $\Delta x = 0{,}02$, e o último ponto definido fica em $x \approx 0{,}02/64 \approx 3{,}1 \cdot 10^{-4}$, onde $\ln x \approx -8{,}07$. A curva para aí, em vez de descer até a borda da tela; com mais zoom afastado, essa parada fica dentro da área visível.

### 3.6 Fora da tela e limite para `Float`

Dois vizinhos acima de $y_{\max}$ (ou abaixo de $y_{\min}$) são ligados **sem refinar e sem consultar o detector**: o trecho é invisível. Isso poupa orçamento na subida de `tan` e evita quebras espúrias (desvio registrado na spec 10, [design.md](../../.kiro/specs/10-motor-graficos/design.md)).

Todo $y$ que entra num segmento passa por

$$y \mapsto \operatorname{clamp}\big(y,\; y_{\min} - 10h,\; y_{\max} + 10h\big),\qquad h = y_{\max} - y_{\min}$$

O desenho converte para `Float` (precisão de 24 bits na mantissa); sem o limite, `x^300` geraria coordenadas de tela da ordem de $10^{300}$, que nem cabem num `Float`. Com o limite, a maior coordenada é de cerca de 10 alturas de tela (teste `given values far outside the viewport ...`). O trecho entre um ponto visível e um ponto limitado tem a inclinação errada, mas, havendo orçamento, a bissecção (salto maior que 2 px) já levou esse par a $\Delta x / 64$, então o erro horizontal no cruzamento da borda é de menos de 1/64 px.

### 3.7 Estrutura de dados: `PlotSegment` com arrays primitivos

[PlotSegment.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/model/PlotSegment.kt):

```kotlin
class PlotSegment(val xs: DoubleArray, val ys: DoubleArray) {
    init {
        require(xs.size == ys.size) { "xs (${xs.size}) e ys (${ys.size}) com tamanhos diferentes" }
        require(xs.size >= 2) { "Segmento precisa de ao menos 2 pontos" }
    }
    val size: Int get() = xs.size
}
```

É uma *structure of arrays* em vez de `List<PlotPoint>` (o `PlotPoint` previsto no design da spec 10 nem chegou a ser criado). Os motivos:

| Critério | `DoubleArray` × 2 | `List<PlotPoint(x, y)>` |
|---|---|---|
| Memória por ponto | 16 bytes, contíguos | um objeto (cabeçalho + 16 bytes) mais a referência na lista |
| Alocações por segmento | 2 arrays | 1 lista + 1 objeto por ponto |
| Localidade | varredura sequencial de memória contígua | ponteiro para cada ponto, espalhados no *heap* |
| Pressão no GC | desprezível | milhares de objetos de vida curta por quadro de arraste |

Com até 6 funções, $8 \times 1{,}5\,W$ pontos cada (a margem da seção 6) e uma amostragem por quadro de gesto, a diferença entre milhares de objetos e uma dúzia de arrays é a diferença entre coletas de lixo durante o arraste e nenhuma. O preço é a ergonomia: o desenho itera por índice (`xs[index]`, `ys[index]`), e a classe não é `data class` (arrays comparam por identidade).

O segmento em construção é um `SegmentBuilder` privado: dois `DoubleArray` com capacidade inicial 256 que **dobram** quando enchem (custo amortizado $O(1)$ por ponto, como um `ArrayList`). Ao fechar, `drainTo` publica uma cópia do tamanho exato (`copyOf(size)`) se houver 2 ou mais pontos (um ponto solto não se desenha) e reinicia o contador, reaproveitando os mesmos arrays para o próximo segmento.

### 3.8 Complexidade

Seja $k$ o número de *opcodes* da expressão compilada.

- **Avaliações de $f$**: $W + 1$ na grade, mais uma por bissecção ou sondagem de degrau (juntas, no máximo $B$), mais uma em cada consulta ao detector. Pontos $\le 8W$.
- **Tempo**: $O(W \cdot k)$ no pior caso, com constante ~8 (refinamento máximo) a ~1 (função suave).
- **Memória**: $O(\text{pontos})$, 16 bytes por ponto no resultado.
- **Pilha de recursão**: profundidade 6, constante.

Uma observação de implementação: o detector avalia $f$ no ponto médio e, se acusar quebra, `bisect` avalia o **mesmo** ponto médio de novo. O valor não é reaproveitado e as avaliações do detector não entram no orçamento. Como o detector só avalia quando o salto passa da altura do viewport, isso é raro: no caso de `tan(x)` da seção 3.9, avaliações e pontos diferem em só 94 (8 629 contra 8 535), somando as avaliações do detector e as sondagens de degrau.

### 3.9 Contagens em casos reais

As contagens abaixo **não são medições de tempo**: são números determinísticos obtidos executando, fora do app, numa JVM, as classes `FunctionSampler`, `DiscontinuityDetector`, `Viewport`, `FunctionDefinitionParser` e o motor de expressões deste repositório, sem modificação. Configuração: tela de 1000 × 800 px no viewport padrão $[-10, 10] \times [-8, 8]$; com a margem de 25% (seção 6), a amostragem vê $[-15, 15] \times [-12, 12]$ em $W = 1500$, $H = 1200$, teto de 12 000 pontos.

| Função | Segmentos | Pontos | Avaliações de $f$ | Observação |
|---|---:|---:|---:|---|
| `sin(x)` | 1 | 1 501 | 1 501 | Nenhum refinamento: o salto por coluna nunca passa de 2 px. |
| `x^2-4` | 1 | 2 207 | 2 207 | Refina onde $\lvert f'(x)\rvert \cdot \Delta x > 2\delta_y$, isto é, $\lvert x\rvert > 1$ nesta escala. |
| `tan(x)` | 11 | 8 535 | 8 629 | 10 assíntotas em $[-15, 15]$; usa ~71% do teto. |
| `1/x` | 2 | 2 186 | 2 187 | A grade cai exatamente em $x = 0$ ($+\infty$). |
| `sqrt(x)` | 1 | 758 | 1 514 | Metade esquerda avaliada e descartada (`NaN`). |
| `ln(x)` | 1 | 900 | 1 651 | Termina em $x \approx 3{,}1 \cdot 10^{-4}$ (seção 3.5). |
| `abs(x)/x` | 2 | 1 512 | 1 513 | Quebra porque uma amostra cai exatamente em $x = 0$ (`NaN`). |
| `abs(x)/x`, deslocado 0,317 | 2 | 1 507 | 1 519 | Nenhuma amostra cai em 0; a quebra vem do teste de degrau (4.4), com 12 sondagens. |
| `sin(1/x)` | 2 | 2 412 | 3 733 | Perto de 0 a polilinha vira um zigue-zague que preenche a faixa $[-1, 1]$; as avaliações a mais são sondagens de degrau. |

Na configuração do teste de orçamento (`sin(1/x)` em $[-1, 1] \times [-1{,}5; 1{,}5]$, $W = 300$, $H = 1080$): 8 segmentos, 1 923 pontos, 1 930 avaliações (teto de 2 400); 1 346 pontos à esquerda de 0 e 577 à direita. Com o contador global de antes do PR #20, eram 2 segmentos e 2 400 avaliações, com 2 207 pontos à esquerda e 192 à direita (seção 3.4). Os segmentos a mais vêm das sondagens: na oscilação perto de 0, algumas folhas são tomadas por degraus e o segmento é fechado, o que nessa faixa não muda o desenho.

## 4. Detecção de descontinuidades

[DiscontinuityDetector.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/sampling/DiscontinuityDetector.kt) responde a uma pergunta: *estes dois vizinhos estão separados por uma assíntota ou um salto?*

### 4.1 O teste

$$\text{quebra} \iff |y_1 - y_0| > h \;\wedge\; \big(\, \neg\text{finito}(y_m) \;\vee\; y_m \notin [\,a - 0{,}1\,r,\; b + 0{,}1\,r\,] \;\vee\; (y_0 y_1 < 0 \wedge |y_m| > \max(|y_0|, |y_1|)) \,\big)$$

com $y_m = f\big(\tfrac{x_0 + x_1}{2}\big)$, $a = \min(y_0, y_1)$, $b = \max(y_0, y_1)$, $r = b - a$ e $h$ a altura do viewport.

```kotlin
fun isBreak(x0: Double, y0: Double, x1: Double, y1: Double, function: RealFunction, viewport: Viewport): Boolean =
    abs(y1 - y0) > viewport.height && isMiddleOutOfPlace(y0, function((x0 + x1) / 2), y1)
```

1. **Filtro barato**: só pares cujo salto passa da altura inteira do viewport são examinados. Todo o resto é "curva comum" e nem custa uma avaliação extra.
2. **Meio indefinido**: `1/x` com o meio exatamente em 0.
3. **Meio fora do intervalo dos vizinhos** (com 10% de folga): o critério central.
4. **Sinais opostos e meio maior, em módulo, que os dois vizinhos**: cobre polos assimétricos em que o meio passa por cima de $\max(|y_0|, |y_1|)$ mas ainda cabe na folga de 10%.

### 4.2 Por que o ponto médio distingue polo de inclinação íngreme

Se $f$ é contínua e monótona em $[x_0, x_1]$, o teorema do valor intermediário e a monotonia garantem $f(x_m) \in [a, b]$: o meio fica **entre** os vizinhos. Já perto de um polo de `tan`, à esquerda de $\pi/2$ a função cresce sem limite e à direita volta de $-\infty$. Se o meio cai à esquerda do polo, $y_m > y_0 = b$; se cai à direita, $y_m < y_1 = a$. Em ambos os casos o meio "foge" do intervalo. A folga de 10% evita falso positivo por curvatura comum (uma função contínua não monótona pode ultrapassar ligeiramente os vizinhos).

Exemplos do [DiscontinuityDetectorTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/sampling/DiscontinuityDetectorTest.kt), todos no viewport $[-10, 10] \times [-5, 5]$ ($h = 10$):

| Par | $y_0$, $y_1$ | $y_m$ | Resultado |
|---|---|---|---|
| `tan(x)` em $[1{,}5;\ 1{,}65]$ | $\approx 14{,}1$; $\approx -12{,}6$ | $\tan(1{,}575) \approx -238$ | quebra (meio foge) |
| `1/x` em $[-0{,}1;\ 0{,}1]$ | $-10$; $10$ | $1/0 = +\infty$ | quebra (meio indefinido) |
| `1/x` em $[-0{,}1;\ 0{,}13]$ | $-10$; $\approx 7{,}7$ | $1/0{,}015 \approx 66{,}7$ | quebra (meio foge) |
| `6*abs(x)/x` em $[-0{,}1;\ 0{,}1]$ | $-6$; $6$ | `NaN` | quebra |
| `100x` em $[-0{,}1;\ 0{,}1]$ | $-10$; $10$ | $0$ | **não** é quebra: íngreme, mas contínua |
| `1/x` em $[0{,}5;\ 1]$ | $2$; $1$ | — | **não** é quebra: salto menor que $h$ |
| `6*abs(x)/x` em $[-0{,}1;\ 0{,}3]$ | $-6$; $6$ | $6$ | **não** é quebra: o meio cai num dos lados |

Quando o detector acusa quebra, o amostrador não fecha o segmento de imediato: **bissecta** (enquanto puder) para localizar o polo, e só no último nível chama `breakBefore`. O resultado é que cada ramo de `tan` chega a menos de $\Delta x / 64$ da assíntota, já limitado a $y_{\max} + 10h$, ou seja, a curva sai pela borda da tela em vez de parar no meio dela. O [FunctionSamplerTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/sampling/FunctionSamplerTest.kt) confere, para larguras 1080, 333 e 720, que `tan(x)` em $[-10, 10]$ dá **7 segmentos** (6 assíntotas, $\pi/2 + k\pi$ para $k = -3..2$) e que **nenhum par consecutivo de um mesmo segmento contém uma assíntota**; `1/x` dá 2 segmentos para 1080, 1000 e 333 px. Já `10000x`, íngreme mas contínua, continua sendo **um** segmento.

### 4.3 O degrau não resolvido pelo detector

O último caso da tabela é o degrau `6*abs(x)/x` com o meio caindo num dos lados: $y_m = 6 = b$, dentro do intervalo, e $|6| \not> 6$. O detector não tem como saber que há um salto ali, e o teste `given step whose midpoint lands on one side ... the detector alone cannot tell` documenta isso.

Quem resolve é o amostrador, pela última regra do `when`:

1. O salto de 12 é maior que 2 px, então o par é bissectado até a profundidade 6.
2. No último nível o par tem largura $\Delta x / 64$ e o salto continua 12 (é um degrau: não diminui com a bissecção).
3. `canRefine` é falso. O teste de degrau da seção 4.4 fecha o segmento; antes dele existir, quem fechava era a regra da altura ($12 > h = 10$).

É o desvio registrado na spec 10 e na linha 10 da tabela §6: *"Degrau não resolvido no último nível de bissecção fecha o segmento (o detector não vê `abs(x)/x`)"*. O teste `given step function when sampled then the jump is never drawn as a vertical line` confere 2 segmentos e nenhum par atravessando 0 para 1080, 1000 e 333 px.

### 4.4 O que acontece com degraus menores que a altura

O detector só olha saltos maiores que a altura do viewport, e a regra final do `when` também. Um degrau **menor** que a altura, como `abs(x)/x` (salto 2) num viewport de altura 16, passa pelos dois. Até o PR #20, ele era ligado no último nível: virava um trecho de $\Delta x / 64$ de largura e altura igual ao salto, visualmente uma linha vertical. No viewport padrão, simétrico, isso não aparecia, porque uma amostra cai **exatamente** em $x = 0$, onde `abs(0)/0` é `NaN`, e a quebra vinha pelo caminho de "indefinido". Com o viewport deslocado 0,317 para a esquerda ($[-10{,}317;\ 9{,}683]$), nenhuma amostra cai em 0, e o resultado era **1 segmento** com um trecho vertical de 100 px (2 unidades × 50 px por unidade).

Hoje o caso é tratado por `isLeftoverStep`, que vale para um par no último nível com:

1. salto maior que 2 px (ainda não resolvido);
2. pelo menos metade do salto da **coluna** inteira. É um filtro barato: num degrau, o salto todo fica numa folha só, enquanto num trecho íngreme contínuo (o lado de uma assíntota de `tan`) ele se espalha pelas folhas e quase nenhuma passa;
3. confirmação por `isUnresolvedStep`: até 12 bissecções a mais, sempre na metade de maior salto.

A confirmação se apoia em como o salto restante encolhe a cada sondagem:

| Função perto do ponto | Fração do salto que sobra por sondagem | Depois de 12 sondagens |
|---|---|---|
| degrau (`abs(x)/x`) | 1 (o salto fica inteiro numa metade) | 1 |
| reta íngreme (`10000x`) | 1/2 | $2^{-12} \approx 0{,}0002$ |
| perto de uma assíntota de `tan` | ~2/3 | ~0,008 |
| tangente vertical (`x^(1/3)` em 0) | $2^{-1/3}$ | ~0,06 |

Se sobrar mais que metade do salto, é degrau e o segmento é fechado. Uma sondagem que cai em `NaN` também conta como quebra. As sondagens saem do orçamento (3.4); sem orçamento, o teste não decide e vale a regra da altura.

O filtro do item 2 é o que mantém o custo baixo: sem ele, na medição da seção 3.9, `tan(x)` passava de 8 605 para 11 957 avaliações e perdia pontos do lado direito, porque as sondagens consumiam o orçamento. Com ele, fica em 8 629.

Os testes de [FunctionSamplerTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/sampling/FunctionSamplerTest.kt) cobrem três situações:
- `given step smaller than the viewport and no sample on the jump ...`: deslocamentos de 0,317, 0,0123456 e 1/3, com 2 segmentos e nenhum par atravessando 0;
- `given steep but continuous sigmoid ...`: `atan(1000000x)` continua sendo um segmento só;
- `given steep but continuous line ...`: `10000x`, idem.

## 5. Alternativas consideradas

As specs 10 e 11 não registram uma comparação formal entre métodos: o requisito R3 da spec 10 já fixa "um ponto por pixel + bissecção por salto de 2 px até profundidade 6 + teto de $8W$". Esta seção situa essa escolha entre as técnicas conhecidas de traçado de funções.

### 5.1 Amostragem uniforme (um ponto por pixel)

Avaliar $f$ em cada coluna e ligar tudo. Custo exato de $W + 1$ avaliações, implementação de dez linhas. Liga $+\infty$ a $-\infty$ em todo polo (a linha vertical de `tan`), e o erro de corda nos trechos íngremes é arbitrário. Superamostrar ($k$ pontos por pixel) reduz o erro de corda, mas multiplica o custo por $k$ em toda a tela, inclusive onde a função é plana, e não resolve polos. É o ponto de partida do método do app (a grade inicial).

### 5.2 Subdivisão adaptativa recursiva

Começa com uma grade e subdivide onde um critério local indica erro: ângulo entre segmentos consecutivos, distância do ponto médio à corda, ou salto vertical. É a família de métodos por trás das opções `PlotPoints` (pontos iniciais) e `MaxRecursion` (níveis de subdivisão) da função `Plot` do Mathematica, que também oferece `Exclusions` para declarar ou detectar descontinuidades. O app é um membro desta família, com o critério mais simples (salto vertical em pixels), um detector de descontinuidade separado e um teto global de pontos. O enunciado desta documentação mencionava uma variante "estilo Yamamoto"; não localizei uma referência bibliográfica confiável com esse nome para traçado adaptativo e por isso não a cito.

### 5.3 Aritmética intervalar (Tupper, GrafEq)

Em vez de avaliar $f$ em pontos, avalia-se uma extensão intervalar $F([x_0, x_1]) \supseteq \{f(x) : x \in [x_0, x_1]\}$. Se o intervalo de saída não intersecta a faixa de um pixel, o pixel certamente não pertence ao gráfico; se não dá para decidir, subdivide. Tupper (2001) usou essa ideia para desenhar fórmulas com duas variáveis livres com garantia de correção, no programa GrafEq. Vantagens: nunca perde um pico estreito (o intervalo o contém), e um polo aparece como intervalo ilimitado, então é detectado por construção, sem heurística de ponto médio. Desvantagens: cada operação e função do motor precisa de versão intervalar com arredondamento dirigido; o "problema da dependência" ($X - X \ne 0$ em intervalos) superestima os intervalos e força mais subdivisões; e a saída natural é um **conjunto de pixels**, não uma polilinha, o que conflita com a curva em coordenadas do mundo reaproveitada entre quadros (seção 6).

### 5.4 Marching squares sobre $F(x, y) = y - f(x)$

Trata o gráfico como curva implícita: avalia $F$ numa grade 2D e traça o contorno $F = 0$ célula a célula (o caso 2D do *marching cubes* de Lorensen e Cline). Não foi usado porque:

- o app só desenha funções **explícitas** $y = f(x)$; uma grade 2D de $W \times H$ células gasta uma dimensão inteira de trabalho à toa (para cada coluna, $f(x)$ é um número só);
- $F$ troca de sinal num polo sem passar por zero, então o contorno "atravessa" a assíntota e desenha justamente a linha vertical que se queria evitar;
- a resolução fica presa ao tamanho da célula, sem refinamento local barato.

Faz sentido para curvas implícitas como $x^2 + y^2 = 1$, que a spec não pede.

### 5.5 Avaliação por pixel na GPU (*shader*)

Compila $f$ para um *fragment shader* e, em cada pixel, pinta conforme a distância vertical $|y - f(x)|$, normalmente corrigida pela derivada, $|y - f(x)| / \sqrt{1 + f'(x)^2}$, para o traço ter espessura constante (estimativa de distância de primeira ordem, discutida por Taubin, 1994). É massivamente paralelo. Neste app esbarra em três problemas: `RuntimeShader` (AGSL) só existe a partir da API 33 e o `minSdk` é 24; a GPU trabalha em `float` de 32 bits (ou menos), enquanto o `Viewport` aceita larguras de até $10^{-9}$ e centros até $\pm 10^{12}$, escalas que só o `Double` distingue; e seria preciso gerar código de *shader* a partir da RPN, duplicando a semântica do motor (`NaN` de domínio, `tan` na assíntota). Perto de polos, $f'$ explode e a estimativa de distância degrada.

### 5.6 Tabela comparativa

| Método | Custo por quadro | Fidelidade em assíntotas | Fidelidade em oscilação rápida | Prós | Contras |
|---|---|---|---|---|---|
| Uniforme, 1 ponto/px | $W$ avaliações | ruim: liga $+\infty$ a $-\infty$ | ruim: *aliasing* | trivial, custo fixo | erro de corda e linhas verticais |
| Uniforme, $k$ pontos/px | $kW$ | ruim sem heurística | melhora linearmente em $k$ | simples | paga $k\times$ também onde é plano |
| Adaptativa recursiva (o app) | $W$ a $8W$ | boa com detector + bissecção | limitada pela profundidade e pelo teto | custo proporcional à dificuldade, polilinha em coordenadas do mundo | heurística: perde picos entre amostras iguais; degrau pequeno (4.4) |
| Intervalar (Tupper/GrafEq) | variável, tipicamente bem maior | excelente, por construção | excelente: nunca omite pixel do gráfico | garantias de correção | motor intervalar inteiro, superestimação, saída em pixels |
| Marching squares | $W \times H$ células | ruim: contorno falso no polo | limitada pela célula | serve para implícitas | 2D para um problema 1D |
| *Shader* por pixel | $W \times H$, na GPU | ruim perto de polos | *aliasing* por pixel | paralelismo massivo | API 33+, precisão `float`, segundo motor |

### 5.7 Por que a escolha faz sentido aqui

- **Custo previsível**: o teto de $8W$ pontos limita o pior caso, condição para amostrar a cada quadro de gesto.
- **Domínio puro e testável**: `FunctionSampler` é Kotlin sem Android, coberto por testes de unidade (a linha 10 da tabela §6 registra cobertura de 100% em `feature.graph.domain`).
- **Mesmo motor, mesma semântica**: avalia o `CompiledExpression` da calculadora, com o mesmo `NaN`/$\pm\infty$; nenhuma segunda implementação de `tan` ou `ln`.
- **Precisão `Double`** em toda a faixa de zoom do `Viewport`.
- **Saída reaproveitável**: polilinhas no mundo são redesenhadas com o viewport atual enquanto a amostragem nova não chega.

O que se abre mão: garantias. A intervalar provaria que nenhum pixel foi omitido; a adaptativa só promete "salto de no máximo 2 px entre pontos ligados, até o teto".

## 6. Pipeline de concorrência

A amostragem fica em [GraphPlots.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphPlots.kt), uma classe do pacote que pertence ao [GraphViewModel.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphViewModel.kt):

```kotlin
suspend fun run(requests: Flow<SamplingRequest>) {
    requests.conflate().collectLatest { request -> _state.value = sample(request) }
}
```

O fluxo de pedidos é montado no `init` do ViewModel: `combine(plotInputs, viewport.state, angleMode, ::SamplingRequest)`. `plotInputs` são as funções **visíveis e com a última validação boa** (com `distinctUntilChanged`); `viewport.state` traz o viewport e o tamanho do canvas.

```mermaid
sequenceDiagram
    participant UI as PlotCanvas (main)
    participant VM as GraphViewModel (main)
    participant GP as GraphPlots
    participant D as DEFAULT
    UI->>VM: Transformed / AnimationFrame / CanvasSized
    VM->>VM: viewport atualizado no mesmo evento
    UI->>UI: redesenha as curvas antigas com o viewport novo
    VM->>GP: SamplingRequest (combine)
    GP->>D: uma async por função visível
    Note over GP,D: um pedido novo cancela este (collectLatest)
    D-->>GP: List<PlotSegment> por função
    GP-->>VM: state = List<PlotUi>
    VM-->>UI: GraphUiState.Ready(plots)
```

### 6.1 Fora da main, uma `async` por função

```kotlin
coroutineScope {
    request.inputs.map { input ->
        async(defaultDispatcher) {
            val segments = sampler.sample({ x -> input.compiled.evaluateDouble(x, request.angleMode) }, area, widthPx, heightPx)
            PlotUi(input.id, input.colorIndex, input.revision, segments)
        }
    }.awaitAll()
}
```

O `defaultDispatcher` é injetado (`named(DispatcherNames.DEFAULT)`), o que permite aos testes trocá-lo por um dispatcher de teste. As funções são independentes, então amostrá-las em paralelo é trivialmente correto; o `CompiledExpression` compartilhado é *thread-safe* e cada avaliação aloca a própria pilha. O resultado só é publicado quando **todas** terminam (`awaitAll`), o que mantém as curvas de um mesmo quadro coerentes entre si.

### 6.2 Cancelamento do pedido obsoleto

`collectLatest` cancela o bloco em andamento quando chega um pedido novo; `conflate` garante que, enquanto o bloco cancelado termina, só o pedido mais recente fica esperando. Nunca há fila de trabalho obsoleto. Um detalhe importante: `FunctionSampler.sample` é código síncrono, sem pontos de suspensão, e o cancelamento de corrotinas é cooperativo. Uma amostragem que **já começou** vai até o fim e o resultado é descartado; uma `async` que **ainda não começou** no `DEFAULT` não chega a rodar. A granularidade do cancelamento é, portanto, uma chamada de `sample` por função. O teste `given viewport changed while sampling is pending when the newer request runs then the older one never samples` ([GraphViewModelTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphViewModelTest.kt)) usa um `spyk` do amostrador num agendador separado e confere que `sample` roda **uma** vez, só para o viewport novo.

### 6.3 Margem fora da tela

```kotlin
val area = request.viewport.viewport.expandedBy(SAMPLING_MARGIN)          // 0.25
val widthPx = (size.width * (1 + 2 * SAMPLING_MARGIN)).roundToInt()      // 1,5×
val heightPx = (size.height * (1 + 2 * SAMPLING_MARGIN)).roundToInt()
```

`Viewport.expandedBy(0.25)` acrescenta 25% da largura e da altura **de cada lado**; a área amostrada fica 1,5× maior em cada eixo, e os pixels também crescem 1,5×, então a densidade continua um ponto por pixel de tela. Durante um arraste curto, a curva já existe nas bordas antes de a amostragem nova chegar. O teste `given viewport when sampled then the curve extends a quarter of the span beyond each border` confere que `x` no viewport $[-10, 10]$ vai de $-15$ a $15$. O custo: 1,5× mais colunas, e o detector e o *clamp* passam a usar a altura da área expandida (1,5× a visível).

### 6.4 Revisões

`revision` é um contador por função que sobe a cada compilação válida ([GraphFunctions.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphFunctions.kt), `FunctionEntry.validated`). Ele viaja com a amostragem até o [PlotUi](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/state/PlotUi.kt) e distingue "função nova ou alterada" (anima o traçado) de "mesma função, viewport novo" (não anima). Ver 7.2.

## 7. Desenho no Canvas

### 7.1 Um `Path` por segmento

[CurveLayer.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/CurveLayer.kt):

```kotlin
private fun PlotSegment.toPath(mapper: ScreenMapper): Path = Path().apply {
    moveTo(mapper.toScreenX(xs[0]).toFloat(), mapper.toScreenY(ys[0]).toFloat())
    for (index in 1 until size) lineTo(mapper.toScreenX(xs[index]).toFloat(), mapper.toScreenY(ys[index]).toFloat())
}
```

A quebra de uma descontinuidade é simplesmente **a ausência de linha entre dois `Path`**. O [ScreenMapper.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/viewport/ScreenMapper.kt) faz a transformação afim mundo → tela com o `y` invertido (a tela tem origem no canto superior esquerdo):

$$s_x = \frac{x - x_{\min}}{x_{\max} - x_{\min}}\,W,\qquad s_y = \frac{y_{\max} - y}{y_{\max} - y_{\min}}\,H$$

O cálculo é em `Double` e só o resultado vira `Float`. O traço é `Stroke(width = 2.5.dp, cap = StrokeCap.Round, join = StrokeJoin.Round)`: juntas arredondadas evitam "espinhos" de esquadria nas dobras agudas do zigue-zague de `sin(1/x)`. O recorte das partes fora da tela (a margem de 25%) vem do `clipToBounds()` no `Box` que envolve o `Canvas` em [PlotCanvas.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/PlotCanvas.kt). A ordem das camadas no `Canvas` é: eixos e grade, curvas, marcadores de pontos notáveis (spec 12), cursor de leitura.

Os `Path` são **reconstruídos a cada desenho**, mapeando com o viewport atual. O design da spec 11 previa medir esse custo e, se pesasse, construir o `Path` no mundo uma vez por amostragem e aplicar `Path.transform(matrix)`. O código ficou na versão simples, e o marco M4 (seção 8) passou com ela.

### 7.2 Revelação da curva

A função nova ou alterada é traçada da esquerda para a direita em 800 ms (spec 11, R3.1). O design previa `PathMeasure.getSegment(0, comprimento × progresso)`; o implementado ([CurveReveal.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/CurveReveal.kt)) é um **`clipRect` até `largura × fração`**:

```kotlin
clipRect(right = size.width * fraction) {
    plot.segments.forEach { segment -> drawPath(segment.toPath(mapper), color, style = stroke) }
}
```

| | `PathMeasure.getSegment` (design) | `clipRect` (implementado) |
|---|---|---|
| Custo por quadro | medir o comprimento do `Path` e extrair um subcaminho | um retângulo de recorte |
| Várias polilinhas por função | exige somar comprimentos e cortar a certa | natural: o recorte vale para todos os segmentos |
| Velocidade aparente | uniforme ao longo do arco | uniforme em $x$: trechos quase verticais aparecem de uma vez |

`CurveReveal` guarda, por `functionId`, a última `revision` já revelada. `rememberCurveReveal` lança um `LaunchedEffect(plot.revision)` por função (dentro de `key(plot.functionId)`): revisão nova reinicia a animação; amostras novas com a mesma revisão (arraste, zoom) não. O mapa de revisões reveladas fica num `rememberSaveable`, então girar o aparelho também não repete a animação. Os testes em [CurveRevealRobolectricTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/component/CurveRevealRobolectricTest.kt) conferem uma fração estritamente entre 0 e 1 aos 400 ms e 1 depois de 900 ms; fração 1 depois de chegar um segmento novo com a mesma revisão; e animação de novo quando a revisão muda. A fração sai numa propriedade de semântica (`PlotRevealedFraction`), sem olhar pixels.

A animação usa `animate(0f, 1f, tween(800, easing = FastOutSlowInEasing))`, que respeita o `MotionDurationScale` do contexto. Com "Remover animações" (escala 0), a curva sai inteira no primeiro quadro: [AnimationScaleRobolectricTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/component/AnimationScaleRobolectricTest.kt) cria a regra de composição com `effectContext` de escala 0 e confere fração 1 após um quadro.

### 7.3 Paleta acessível

[PlotPalette.kt](../../app/src/main/java/com/br/persistentcalculator/core/designsystem/theme/PlotPalette.kt) tem 6 cores por tema, na mesma ordem de famílias de matiz (azul, vermelhão, verde, rosa, laranja, amarelo); `colorIndex` aponta para a mesma família nos dois temas.

- **Escura**: seis cores da paleta de Okabe e Ito (2008), desenhada para quem tem daltonismo: `#56B4E9`, `#D55E00`, `#009E73`, `#CC79A7`, `#E69F00`, `#F0E442`.
- **Clara**: as mesmas famílias, ajustadas para fundo claro (`#004E7A`, `#C4734F`, `#329587`, `#E93ACA`, `#E66100`, `#5C4300`).

A variante sai da luminância relativa do fundo onde a curva é desenhada: `if (background.luminance() < 0.5f) dark else light`.

**O que é ΔE.** Para medir se duas cores são distinguíveis, converte-se cada uma para o espaço CIE L\*a\*b\*, construído para ser aproximadamente uniforme em percepção ($L^*$ é a luminosidade; $a^*$ e $b^*$ são os eixos verde–vermelho e azul–amarelo). A diferença de cor CIE76 é a distância euclidiana nesse espaço:

$$\Delta E^*_{76} = \sqrt{(\Delta L^*)^2 + (\Delta a^*)^2 + (\Delta b^*)^2}$$

Diferenças de poucas unidades já ficam no limiar da percepção; 15 é uma separação folgada.

[PlotPaletteTest.kt](../../app/src/test/java/com/br/persistentcalculator/core/designsystem/theme/PlotPaletteTest.kt) verifica, para as duas variantes:

1. **Contraste ≥ 3:1** (WCAG 2.1, critério 1.4.11, objetos gráficos) contra os fundos do app e superfícies do Material 3.
2. **ΔE76 ≥ 15 entre qualquer par de cores** em quatro visões: normal e simulações de protanopia, deuteranopia e tritanopia com as matrizes de Machado, Oliveira e Fernandes (2009), severidade 1,0, aplicadas em RGB linear antes da conversão para L\*a\*b\* (D65).

O KDoc registra o menor ΔE medido: 16,1 na variante escura e 25,6 na clara. A cor nunca é a única pista: o rótulo $f_n$ acompanha a função na lista e no cursor de leitura.

## 8. Desempenho

Só números registrados nas specs:

| Medida | Valor | Fonte |
|---|---|---|
| Teto de sanidade: `sin(x)·x` em 1080 px numa JVM de desenvolvimento | < 20 ms | Spec 10, R3.5; [FunctionSamplerPerformanceTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/sampling/FunctionSamplerPerformanceTest.kt) (30 aquecimentos, média de 20 execuções) |
| Amostragem de 1080 px | ~0,6 ms | [ordem-de-execucao.md](../../.kiro/specs/ordem-de-execucao.md), §6, linha da spec 10 (a linha não detalha máquina nem função; o teste correspondente é o de cima) |
| Marco M4: AVD `Pixel_Tablet_Google_Api`, 2560 × 1600, GPU do host, `sin(x)`, `x^2` e `tan(x)`; arrastar, inércia e zoom pela roda | 434 quadros, 5 atrasados (1,15%), p50 17 ms, p90 21 ms, p99 25 ms | [Spec 11, design.md](../../.kiro/specs/11-plotagem-interativa/design.md), "Desvios na implementação"; §6, linha da spec 11 |
| Mesmo cenário com o renderizador por software do AVD (SwiftShader) | p50 85 ms, medição descartada | idem |
| Assíntotas de `tan(x)` no M4 | sem linha vertical; com "Remover animações", a curva nova sai inteira | idem |

A pinça real não pôde ser injetada com `adb input`; a roda do mouse manda o mesmo evento `Transformed(zoom, centroide)` e passa pelo mesmo caminho de ViewModel, amostragem e desenho (spec 11).

## 9. Limitações conhecidas

Pontos que decorrem do código, para quem for evoluir o algoritmo:

1. **Fundo comum gasto por ordem de chegada** (3.4 e 3.9). A cota por coluna acabou com a fome do lado direito, mas o fundo ainda vai primeiro para a esquerda (`sin(1/x)`: 1 346 × 577 pontos). Uma fila de prioridade pelo maior salto (refinar primeiro onde o erro é maior) deixaria o gráfico simétrico.
2. **Teste de degrau por amostragem** (4.4): uma função contínua com tangente vertical muito forte (`x^(1/20)` em 0: fração $2^{-1/20}$ por sondagem, e 12 sondagens deixam ~0,66 do salto) pode ser tomada por degrau. O limite é $2^{-1/12}$ por sondagem; `x^(1/10)` já fica abaixo (~0,44). O efeito é uma lacuna sem a subida, de menos de $\Delta x/64$ de largura.
3. **Critério só por salto vertical** (3.3): não detecta picos entre duas amostras de valor parecido. Um critério de curvatura ou de desvio do ponto médio custa uma avaliação a mais por par.
4. **Ponto médio avaliado duas vezes** quando o detector acusa quebra (3.8).
5. **Borda de domínio com $f \to \pm\infty$** (`ln`) para em $\Delta x/64$ (3.5).
6. **`Path` reconstruído a cada desenho** (7.1). Não pesou no M4, mas é o primeiro lugar a olhar se mais funções ou telas maiores pesarem.

Corrigidas no PR #20: o degrau menor que a altura do viewport desenhado como linha vertical, e o orçamento consumido da esquerda para a direita.

## 10. Referências

- Douglas, D. H.; Peucker, T. K. (1973). Algorithms for the reduction of the number of points required to represent a digitized line or its caricature. *Cartographica*, 10(2), 112–122. (Simplificação de polilinhas; não usada, citada como alternativa de pós-processamento.)
- Goldberg, D. (1991). What every computer scientist should know about floating-point arithmetic. *ACM Computing Surveys*, 23(1), 5–48.
- Lorensen, W. E.; Cline, H. E. (1987). Marching cubes: a high resolution 3D surface construction algorithm. *Computer Graphics (Proceedings of SIGGRAPH '87)*, 21(4), 163–169.
- Machado, G. M.; Oliveira, M. M.; Fernandes, L. A. F. (2009). A physiologically-based model for simulation of color vision deficiency. *IEEE Transactions on Visualization and Computer Graphics*, 15(6), 1291–1298.
- Moore, R. E. (1966). *Interval Analysis*. Prentice-Hall.
- Okabe, M.; Ito, K. (2008). *Color Universal Design (CUD): how to make figures and presentations that are friendly to colorblind people*. J\*FLY.
- Taubin, G. (1994). Distance approximations for rasterizing implicit curves. *ACM Transactions on Graphics*, 13(1), 3–42.
- Tupper, J. (2001). Reliable two-dimensional graphing methods for mathematical formulae with two free variables. *Proceedings of SIGGRAPH 2001*, ACM, 77–86.
- W3C (2018). *Web Content Accessibility Guidelines (WCAG) 2.1*, critério de sucesso 1.4.11 (Non-text Contrast). https://www.w3.org/TR/WCAG21/
- Wolfram Research. Documentação da função `Plot` do Wolfram Language (opções `PlotPoints`, `MaxRecursion`, `Exclusions`).
- Kotlin. Documentação de *Flow* (`conflate`, `collectLatest`): https://kotlinlang.org/docs/flow.html
- Specs do projeto: [10 — Motor de gráficos](../../.kiro/specs/10-motor-graficos/requirements.md) ([design](../../.kiro/specs/10-motor-graficos/design.md)), [11 — Plotagem interativa](../../.kiro/specs/11-plotagem-interativa/requirements.md) ([design](../../.kiro/specs/11-plotagem-interativa/design.md)), [ordem de execução](../../.kiro/specs/ordem-de-execucao.md).

## Veja também

- [Expressões numéricas](01-expressoes-numericas.md): lexer, *shunting-yard*, avaliadores `BigDecimal` e `Double`.
- [Plano cartesiano e zoom](02-plano-cartesiano-e-zoom.md): `Viewport`, `ScreenMapper`, gestos, marcas dos eixos e papel quadriculado.
- [Análise de funções](04-analise-de-funcoes.md): raízes, extremos, interseções e a escala pela mediana de $|f|$.
- [README](../../../README.md)
