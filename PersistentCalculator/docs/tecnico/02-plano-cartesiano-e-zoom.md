# Plano cartesiano e zoom

Como a tela de gráficos (specs 10 e 11) leva coordenadas do mundo para pixels, escolhe e rotula as marcas dos eixos, desenha o papel quadriculado e trata arrastar, pinça, toque duplo, roda do mouse, inércia e animações do viewport.

## Sumário

1. [Visão geral do fluxo](#1-visão-geral-do-fluxo)
2. [Coordenadas: mundo e tela](#2-coordenadas-mundo-e-tela)
3. [Marcas e rótulos dos eixos](#3-marcas-e-rótulos-dos-eixos)
4. [Papel quadriculado em níveis de 10ᵏ](#4-papel-quadriculado-em-níveis-de-10ᵏ)
5. [Zoom e pan](#5-zoom-e-pan)
6. [Detector de gestos próprio](#6-detector-de-gestos-próprio)
7. [Acessibilidade do plano](#7-acessibilidade-do-plano)
8. [Desempenho](#8-desempenho)
9. [Testes que sustentam o comportamento](#9-testes-que-sustentam-o-comportamento)
10. [Pontos em aberto](#10-pontos-em-aberto)
11. [Referências](#11-referências)
12. [Veja também](#veja-também)

## 1. Visão geral do fluxo

O estado central é um retângulo do mundo, o [`Viewport`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/model/Viewport.kt) (`xMin`, `xMax`, `yMin`, `yMax`, em `Double`). Tudo o que a tela desenha sai dele e do tamanho do canvas em pixels. Quem é dono dos dois é o [`GraphViewport`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphViewport.kt), uma classe do pacote do ViewModel que guarda viewport e tamanho num `StateFlow` e no `SavedStateHandle` a cada mudança.

```mermaid
flowchart LR
    G[Gestos<br/>PlotGestures] -->|Transformed: pan px, zoom, centróide| VM[GraphViewModel]
    M[ViewportMotion<br/>inércia e animação] -->|Transformed / AnimationFrame| VM
    B[Botões e ações de<br/>acessibilidade] -->|ZoomIn, Fit, AccessibilityPan| VM
    VM -->|AnimateViewportTo alvo| M
    VM --> GV[GraphViewport<br/>Viewport + tamanho]
    GV -->|StateFlow| AX[AxisTicks.compute]
    GV -->|StateFlow| S[Amostragem<br/>com 25% de margem]
    AX --> C[PlotCanvas<br/>grade, eixos, rótulos, curvas]
    S --> C
    GV --> C
```

Dois princípios guiam o desenho:

- **A conversão pixel → mundo acontece num lugar só**, o `GraphViewport`. Os gestos e a inércia mandam deslocamentos em pixels (`ViewportEvent.Transformed`); o ViewModel converte com o [`ScreenMapper`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/viewport/ScreenMapper.kt). Ações discretas (botões, toque duplo, enquadrar, acessibilidade) só calculam o alvo, e a tela anima até ele.
- **O gesto muda o viewport no mesmo quadro.** As curvas são amostradas em coordenadas do mundo e o canvas as mapeia com o viewport atual; enquanto a amostragem nova não chega, a curva antiga continua na posição certa. A amostragem cobre 25% além de cada borda ([`Viewport.expandedBy`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/model/Viewport.kt), `SAMPLING_MARGIN = 0.25` em [`GraphPlots`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphPlots.kt)), para um arraste curto não mostrar borda vazia. O desenho das curvas em si é assunto de [Desenho dos gráficos](03-desenho-dos-graficos.md).

## 2. Coordenadas: mundo e tela

### 2.1 Transformação afim com `y` invertido

A tela tem origem no canto superior esquerdo e `y` para baixo; o plano cartesiano tem `y` para cima. Com $W = x_{max} - x_{min}$, $H = y_{max} - y_{min}$ e o canvas de $w \times h$ pixels, o `ScreenMapper` faz:

$$
s_x = \frac{x - x_{min}}{W}\,w, \qquad s_y = \frac{y_{max} - y}{H}\,h
$$

e a inversa:

$$
x = x_{min} + \frac{s_x}{w}\,W, \qquad y = y_{max} - \frac{s_y}{h}\,H
$$

Em coordenadas homogêneas é uma transformação afim diagonal (escala e translação, sem rotação nem cisalhamento), com o sinal negativo em $y$ fazendo a reflexão:

$$
\begin{pmatrix} s_x \\ s_y \\ 1 \end{pmatrix} =
\begin{pmatrix} k_x & 0 & -k_x x_{min} \\ 0 & -k_y & k_y y_{max} \\ 0 & 0 & 1 \end{pmatrix}
\begin{pmatrix} x \\ y \\ 1 \end{pmatrix},
\qquad k_x = \frac{w}{W},\; k_y = \frac{h}{H}
$$

Detalhes de implementação que importam:

- **Tamanho ≤ 0 vale como 1 px** (primeiro quadro, antes do layout), para nunca dividir por zero.
- A forma $(x - x_{min})/W \cdot w$ (subtrair antes de escalar) é a que preserva precisão perto de coordenadas grandes: a diferença $x - x_{min}$ é pequena e exata quando os dois números estão próximos (lema de Sterbenz), enquanto $k_x x - k_x x_{min}$ cancelaria dois números grandes já arredondados.
- O teste de ida e volta ([`ScreenMapperTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/viewport/ScreenMapperTest.kt)) exige identidade dentro de $10^{-9}\cdot\max(1, |x|)$ inclusive em janelas como `[1e6, 1e6 + 1e-3]` e `[123.456, 123.457]`, como pede a spec 10, R2.3.

### 2.2 Unidades quadradas e viewport padrão

"Unidades quadradas" quer dizer $k_x = k_y$: um círculo $x^2 + y^2 = 1$ aparece redondo. [`Viewport.standard(aspectRatio)`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/model/Viewport.kt) fixa $x \in [-10, 10]$ e escolhe $y$ centrado em 0 com meia altura $10 \cdot h/w$. Num canvas de 1000 × 800 px isso dá `[-10, 10] × [-8, 8]` (é o viewport que o `GraphViewModelTest` espera depois de `CanvasSized`). Proporção inválida (≤ 0, `NaN`) cai em 1.

O botão **Enquadrar** volta a esse padrão para o canvas atual (`GraphViewport.standard()`).

### 2.3 Rotação e mudança de tamanho

Quando o canvas muda de tamanho, `GraphViewport.resize` decide o novo viewport:

| Situação | Regra |
|---|---|
| Primeiro tamanho, sem nada salvo | `Viewport.standard(h/w)` |
| Viewport e tamanho restaurados do `SavedStateHandle` (morte do processo) | Mesmo tamanho: nada muda; tamanho diferente: regra da rotação (última linha) |
| Viewport lido do DataStore (spec 12), que não traz o tamanho | Mantém faixa de `x` e centro; ajusta `y` para unidades quadradas |
| Tamanho mudou (rotação, janela redimensionada) | Mantém faixa de `x` e centro; ajusta `y` mantendo a relação entre as unidades dos eixos |

A função `keepingUnits` calcula a relação de unidades antiga

$$
r = \frac{H/h_{ant}}{W/w_{ant}}
$$

(1 para unidades quadradas) e a nova altura $H' = \frac{W}{w'}\,h'\,r$, aplicada com `zoomAxes(1, H/H', centro)`: o eixo `x` fica intacto e só o `y` é reescalado em volta do centro. Exemplo do teste `given canvas rotated when resized then the x range stays and units stay square`: de 1000 × 800 para 800 × 1000, `[-10, 10] × [-8, 8]` vira `[-10, 10] × [-12.5, 12.5]`.

Por que manter `x` e não a área ou a diagonal? A curva é uma função de `x`; manter a faixa de `x` garante que o usuário continua vendo o mesmo domínio, e o `y` "respira" com a nova proporção. Em paisagem aparece menos de `y`, em retrato mais.

### 2.4 Limites de largura e a precisão do `Double`

O `Viewport` tem um invariante forte: limites finitos, `xMax > xMin`, `yMax > yMin`. O construtor lança se for violado, mas `pan`, `zoom`, `zoomAxes` e `expandedBy` nunca lançam: entrada inválida (fator ≤ 0, `NaN`, ∞) devolve o próprio viewport, e o resultado é limitado. A classe interna `Axis` é a única forma de produzir limites a partir de centro e largura, e aplica:

| Constante | Valor | Papel |
|---|---|---|
| `MIN_SPAN` | `1e-9` | largura/altura mínima absoluta (spec 10, R2.1) |
| `MAX_SPAN` | `1e9` | largura/altura máxima (spec 10, R2.1) |
| `RELATIVE_MIN_SPAN` | `1e-11` | largura mínima relativa: $\geq 10^{-11}\cdot\lvert c\rvert$ |
| `MAX_CENTER` | `1e12` | o centro fica em $\pm 10^{12}$ |

A largura efetiva é

$$
W \in \big[\max(10^{-9},\; 10^{-11}\,\lvert c\rvert),\; 10^{9}\big]
$$

O motivo do termo relativo é o espaçamento entre `Double`s. O *unit in the last place* de $c$ é $\mathrm{ulp}(c) = 2^{e-52}$ com $2^e \le \lvert c\rvert < 2^{e+1}$, ou seja, $\mathrm{ulp}(c) \le 2^{-52}\lvert c\rvert \approx 2{,}2\cdot 10^{-16}\lvert c\rvert$. Com largura absoluta de `1e-9` e centro em `1e9`, $\mathrm{ulp}(10^9) \approx 1{,}2\cdot 10^{-7}$: a janela seria menor que um ulp e `xMin == xMax`, violando o invariante. Com o piso relativo, o número de `Double`s distintos dentro da janela é pelo menos

$$
\frac{10^{-11}\,\lvert c\rvert}{2^{-52}\,\lvert c\rvert} = 10^{-11}\cdot 2^{52} \approx 45\,000
$$

o que dá dezenas de valores representáveis por pixel mesmo numa tela de 2560 px. Os dois pisos se cruzam em $\lvert c\rvert = 100$: perto da origem vale `1e-9`; longe, o relativo. No centro máximo ($10^{12}$) a largura mínima é 10. A spec 10 registra isso como desvio deliberado ("longe da origem, uma largura de 1e-9 fica abaixo da precisão do `Double` e daria `xMin == xMax`") e o teste `given viewport far from origin when zoomed in to the limit then bounds stay distinct` cobre o caso.

Um efeito colateral útil (dedução a partir do código, não documentado nas specs): como o passo das marcas é pelo menos $W/8$, o índice inteiro de uma marca ($\lvert c\rvert/\text{passo}$) fica abaixo de ~$8\cdot 10^{11}$, longe do estouro do `Long` usado em `AxisTicks` e abaixo de $2^{53}$, onde todo inteiro ainda é um `Double` exato.

O `MAX_SPAN` vem do requisito R2.1 da spec 10; o código não explica o valor além disso. O zoom contínuo da spec 11 vai, portanto, de 1e-9 a 1e9 unidades na tela, 18 ordens de grandeza.

## 3. Marcas e rótulos dos eixos

### 3.1 O algoritmo: menor passo 1–2–5 que cabe

[`AxisTicks.compute(min, max, targetCount)`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/axis/AxisTicks.kt) devolve um [`AxisScale`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/model/AxisTick.kt) com passo, casas decimais, flag de notação científica e a lista de `AxisTick(value, label)`.

```
passo_bruto = (max − min) / targetCount
k           = ⌊log10(passo_bruto)⌋
m_norm      = passo_bruto / 10^k                  // em [1, 10)
m           = primeiro de {1, 2, 5, 10} com m ≥ m_norm − 1e-9
passo       = BigDecimal(m) × 10^k                // decimal exato
primeiro    = ⌈min/passo − 1e-9⌉ ;  último = ⌊max/passo + 1e-9⌋
marcas      = { passo × i : i ∈ [primeiro, último] }   // em BigDecimal
```

Propriedades que saem direto dessa construção:

- **No máximo `targetCount + 1` marcas.** Como passo ≥ passo bruto, $(max-min)/\text{passo} \le \text{targetCount}$. O pior salto do conjunto {1, 2, 5, 10} é de 2 para 5 (fator 2,5), então o número de intervalos fica em $(\text{target}/2{,}5,\ \text{target}]$. Com alvo 8: de 4 a 9 marcas; o teste aceita 2 a 9 para cobrir arredondamentos de borda.
- **O zero entra sempre que está no intervalo**, porque as marcas são múltiplos inteiros do passo (índice 0).
- **O passo só depende da largura**, não da posição. Arrastar sem zoom nunca troca o passo; as marcas só deslizam. Isso é importante numa interface interativa (veja a comparação em 3.5).
- **Marcas apertadas** (*tight labeling*): só valores dentro de `[min, max]`. O intervalo é o viewport, que o algoritmo não pode alargar.
- **Custo O(1) + O(número de marcas).**

Na tela, o ViewModel ([`GraphViewModel.axisFor`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphViewModel.kt)) usa alvo 8 em `x` e, em `y`, um alvo proporcional à altura:

$$
\text{alvo}_y = \mathrm{clamp}\!\left(\mathrm{round}\!\left(8\,\frac{h}{w}\right),\ 2,\ 16\right)
$$

Com unidades quadradas, $H/h = W/w$, logo $H/\text{alvo}_y \approx W/8$: os dois eixos recebem o mesmo passo bruto e, salvo o arredondamento de $\text{alvo}_y$, o mesmo passo bonito. A escolha do passo é, na prática, "uma marca a cada ~$w/8$ pixels" nos dois eixos.

### 3.2 Por que `BigDecimal`

Em binário, $0{,}1$ não é representável, e $3 \times 0{,}1 = 0{,}30000000000000004$ em `Double`. Um eixo que calcula a marca como `i * step` em `Double` e a formata com `toString()` mostra exatamente isso. `AxisTicks` evita o problema na raiz: o passo é um `BigDecimal` exato (`BigDecimal.valueOf(m).scaleByPowerOfTen(k)`) e cada marca é `step.multiply(BigDecimal.valueOf(i))`, um decimal exato. Só então:

- `value = marca.toDouble()` (o `Double` mais próximo do decimal exato, usado para posicionar);
- `label` é gerado do `BigDecimal`, nunca do `Double`.

O teste `given tenths when computed then values and labels are exact multiples of the step` confere `0.2, 0.4, 0.6, 0.8, 1.0` como rótulos e como valores. O índice ainda é calculado em `Double` (`ceil(min/step − 1e-9)`), com uma tolerância de `1e-9` que evita perder a marca da borda quando `min/step` sai `2.9999999999999996`.

### 3.3 Casas decimais e notação científica

- **Casas**: `step.stripTrailingZeros().scale()`, com piso 0. Passo `2E-4` dá 4 casas e todos os rótulos saem com 4 casas (`0.0010`, `0.0012`, …), alinhados.
- **Científica por eixo**: o eixo inteiro passa para notação científica se o passo for menor que `1e-4` ou a maior marca em módulo for ≥ `1e6` (spec 10, R4.2). Como toda marca não nula é múltiplo do passo, basta olhar esses dois números para saber se algum rótulo cairia fora de `[1e-4, 1e6)`. Decidir por eixo, e não por rótulo, evita misturar `500000` com `1E6` no mesmo eixo.
- **Mantissa sem zeros à direita**: o expoente é `precision − scale − 1` do valor sem zeros; o rótulo é `mantissa + "E" + expoente`, por exemplo `1.5E6` ou `-8E6`.

### 3.4 Rótulos na tela e localização

O domínio devolve rótulos **canônicos** (ponto decimal, `-` ASCII, `2E6`). A localização é da UI ([`AxisLayer.axisLabel`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/AxisLayer.kt)): `NumberFormatter.formatExpression` troca o ponto pelo separador decimal do locale e depois todo `-` vira o sinal de menos tipográfico `−` (U+2212), inclusive no expoente. Em pt-BR, `-2.5` aparece como `−2,5`. Não há separador de milhar nos rótulos de eixo (o `formatExpression` só troca o ponto); como o eixo vira científico a partir de `1e6`, a parte inteira de um rótulo comum tem no máximo 6 dígitos.

Posicionamento em `drawAxes`:

- Os eixos `x` e `y` só são desenhados quando o 0 está na tela.
- Rótulos de `x` ficam logo abaixo do eixo `x`; rótulos de `y`, à direita do eixo `y` e acima da marca. As posições passam por `coerceIn` com as bordas: com o eixo fora da tela, os rótulos ficam presos à borda mais próxima.
- O "0" sai uma vez só, junto do eixo `x` (as marcas de `y` com valor 0 são filtradas).
- O texto é medido com `TextMeasurer` a 11 sp.

Não há detecção de colisão entre rótulos. Com alvo 8, o espaçamento mínimo entre marcas é ~$w/8$ pixels, suficiente para rótulos curtos; rótulos longos (por exemplo, científicos com muitos algarismos perto de um número grande com zoom profundo) podem se aproximar. É o tipo de caso que o termo de legibilidade do algoritmo de Talbot et al. trata.

### 3.5 Alternativas

| Abordagem | Conjunto de mantissas | Como escolhe | Prós | Contras |
|---|---|---|---|---|
| Passo fixo (ex.: 1 unidade) | — | Constante | Trivial | Inútil com zoom: milhares de marcas ou nenhuma |
| **Este projeto**: menor 1–2–5 ≥ passo bruto, marcas apertadas | {1, 2, 5, 10} | Teto no conjunto | O(1); no máximo `alvo + 1` marcas; passo independente da posição (estável no arraste); inclui o 0 | Número de marcas varia por fator de até 2,5; ignora a largura dos rótulos |
| Heckbert (1990), *nice numbers* | {1, 2, 5, 10} | Arredonda o passo bruto pelo mais próximo (limiares 1,5, 3 e 7) e alarga o intervalo para múltiplos do passo (*loose labeling*) | Simples, clássico, bom para escolher a faixa de um gráfico estático | Alargar o intervalo não serve a um viewport fixo; o arredondamento pode passar do alvo de marcas |
| 1–2–2,5–5 | {1, 2, 2,5, 5, 10} | Igual, com mais um degrau | Variação menor do número de marcas (pior salto 2×) | 2,5 pede uma casa decimal a mais (`0,25`, `2,5`) e rótulos mais longos; múltiplos de 2,5 são menos "redondos" para leitura |
| Talbot, Lin e Hanrahan (2010), extensão de Wilkinson | {1, 5, 2, 2,5, 4, 3} em ordem de preferência, com saltos e deslocamentos | Busca que maximiza uma soma ponderada de simplicidade, cobertura, densidade e legibilidade (inclui largura dos rótulos e sobreposição) | Melhor qualidade em estudos com usuários; trata legibilidade de verdade | Busca bem mais cara e complexa; o escore depende da posição do intervalo, então o passo pode mudar durante um arraste puro, o que aparece como "pulos" num plano interativo |

Para um plano com pan e zoom contínuos, a propriedade mais valiosa é a estabilidade: o passo só muda quando a largura cruza um limiar. A escolha 1–2–5 por teto entrega isso com uma linha de código.

## 4. Papel quadriculado em níveis de 10ᵏ

A spec 11 pedia "grade leve nas marcas". O autor pediu outra coisa, registrada como desvio: um papel quadriculado com zoom "infinito", como nos quadros brancos digitais. Os rótulos continuam nas marcas 1–2–5; a grade é independente delas, em potências de 10. Código em [`GridLevel.kt`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/GridLevel.kt) e [`GraphPaper.kt`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/GraphPaper.kt).

### 4.1 A fórmula

Seja $p$ os pixels por unidade do mundo no eixo ($p = w/W$ em `x`, $h/H$ em `y`), $E$ o tamanho do eixo em pixels, $a$ = `gridFadeStartPx` e $b$ = `gridFadeEndPx` (8 dp e 32 dp em [`PlotCanvas`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/PlotCanvas.kt)). Os níveis são os passos $10^k$ com

$$
k \ge k_0 = \left\lceil \log_{10}\frac{a}{p} \right\rceil \quad\text{e}\quad 10^k\,p < E
$$

Para cada nível, com espaçamento na tela $s_k = 10^k p$:

$$
\alpha_k = \underbrace{\mathrm{clamp}\!\left(\frac{s_k - a}{b - a},\,0,\,1\right)}_{\text{surge}} \cdot \underbrace{\mathrm{clamp}\!\left(\frac{E - s_k}{E/2},\,0,\,1\right)}_{\text{some}}
$$

Níveis com $\alpha_k = 0$ são descartados. A cor da linha é a cor da grade com alfa multiplicado por $\alpha_k$.

- **Surgir**: abaixo de $a$ pixels o nível não existe; entre $a$ e $b$ a opacidade sobe linearmente no espaçamento; acima de $b$ fica inteiro. Como $b/a = 4$, um nível leva $\log_{10} 4 \approx 0{,}6$ década de zoom para aparecer por completo.
- **Sumir**: um nível grosso se apaga entre metade e o tamanho todo do eixo. Sem isso, quando suas linhas deixassem de caber ele sumiria num quadro, e as linhas que ele escurecia passariam de escuras a claras de repente.

Exemplos do [`GridLevelTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/component/GridLevelTest.kt) (com $a = 16$, $b = 64$, $E = 2000$): a 400 px/unidade, o nível 0,1 está a 40 px, no meio do caminho entre 16 e 64, e tem $\alpha = 0{,}5$; a 1500 px/unidade, o nível 1 está a 1500 px, entre metade e todo o eixo, e tem $\alpha = 0{,}5$.

### 4.2 Por que é contínuo

$\alpha_k$ é uma função contínua de $p$ (composição de funções lineares por partes com `clamp`), e um nível entra ou sai do conjunto exatamente quando seu $\alpha$ vale 0. Logo a opacidade de cada família de linhas varia continuamente com o zoom. O teste `given any zoom from 1e-9 to 1e9 units on screen when zoomed a little then every level changes only a little` percorre as 18 décadas com passos de 1% e exige que nenhum nível salte 0,05 ou mais, e que sempre exista pelo menos um nível inteiro.

As linhas de um nível grosso coincidem com linhas dos mais finos (todo múltiplo de $10^{k+1}$ é múltiplo de $10^k$). Elas são desenhadas do mais fino para o mais grosso, uma por cima da outra. Linhas sobrepostas se combinam pelo operador *over* da composição alfa, $\alpha_{tot} = 1 - \prod_i (1 - \alpha_i\,\alpha_{cor})$. Não é soma (o KDoc dizia "soma dos níveis" até o PR #20), mas é contínuo e monotônico em cada $\alpha_i$, então a intensidade de cada linha varia continuamente com o zoom.

### 4.3 Por que 10ᵏ e não 1–2–5

Com potências de 10 cada nível é subconjunto exato do anterior e a hierarquia é uma cadeia ($10^k \mid 10^{k+1}$). Na sequência 1–2–5, as linhas de 2 não são subconjunto das de 5, e o cruzamento entre níveis geraria padrões irregulares. Também fica fácil raciocinar sobre quantos níveis aparecem: por volta de $\log_{10}(E/a) + 1$, uns 3 em telas de celular e tablet (estimativa a partir da fórmula, não medida).

### 4.4 Desenho

`multiples(step, min, max)` gera cada múltiplo a partir do índice inteiro (`index * step`, com `index` de `⌈min/step⌉` a `⌊max/step⌋`), sem somar `step` repetidamente, para não acumular erro. A grade usa a escala própria de cada eixo, então com unidades quadradas os quadrados são quadrados.

## 5. Zoom e pan

### 5.1 O grupo das transformações do viewport

Por eixo, todas as operações (pan, zoom em volta de um ponto) são mapas $x \mapsto a x + b$ com $a > 0$: o grupo afim da reta. A composição de qualquer sequência de pans e zooms continua sendo um único $ax + b$ por eixo, e é por isso que o estado inteiro cabe em quatro números. O zoom isotrópico usa o mesmo $a$ nos dois eixos; `zoomAxes` permite fatores diferentes.

### 5.2 Zoom ancorado: derivação

Queremos aproximar por um fator $z$ (com $z > 1$ aproximando) mantendo um ponto $f$ do mundo no mesmo pixel. A fração de $f$ na janela é

$$
\varphi = \frac{f - x_{min}}{W}
$$

e o pixel dele é $s = \varphi w$. Se a nova janela tem largura $W' = W/z$ e o mesmo $\varphi$, então $s' = \varphi w = s$. Isso fixa o novo mínimo:

$$
x'_{min} = f - \varphi\,W' = f - \frac{f - x_{min}}{z}, \qquad x'_{max} = x'_{min} + \frac{W}{z} = f + \frac{x_{max} - f}{z}
$$

É exatamente a homotetia de centro $f$ e razão $1/z$, ou, como composição, $T_{f} \circ S_{1/z} \circ T_{-f}$. `Axis.zoomed` implementa a forma com $\varphi$: calcula a fração, limita a largura `(max − min)/factor` (o piso relativo usa o foco como referência), posiciona `newMin = focus − fraction × span` e reconstrói pelo centro com `centered`, que limita centro e largura de novo. Quando nenhum limite atua, o foco fica no mesmo pixel; o `ViewportTest` confere isso para fatores 1,7, 0,3 e 50 e focos dentro e fora da janela, com tolerância de 1e-6 px.

O ponto de foco depende da origem do zoom:

| Origem | Fator | Foco |
|---|---|---|
| Pinça | razão entre as distâncias dos dedos no quadro (`calculateZoom`) | centróide dos dedos |
| Roda do mouse / touchpad | $1{,}2^{-\Delta y}$ por evento | posição do ponteiro |
| Toque duplo | 2 (`ZOOM_STEP`) | ponto tocado |
| Botões **+** / **−** e ações de acessibilidade | 2 e 1/2 | centro da janela |

### 5.3 Arraste e pinça no mesmo quadro

`GraphViewport.transform(panPx, zoom, centroidPx)` aplica primeiro o pan e depois o zoom:

```kotlin
val panned = current.pan(deltaX = -panPx.x * current.width / size.width, deltaY = panPx.y * current.height / size.height)
val mapper = ScreenMapper(panned, size.width, size.height)
set(panned.zoom(zoom.toDouble(), mapper.toWorldX(centroidPx.x.toDouble()), mapper.toWorldY(centroidPx.y.toDouble())))
```

Os sinais: arrastar o dedo para a direita ($\Delta s_x > 0$) deve trazer `x` menores para a tela, então $\Delta x = -\Delta s_x \cdot W/w$; arrastar para baixo deve mostrar `y` maiores, então $\Delta y = +\Delta s_y \cdot H/h$ (o `+` é a inversão do eixo `y`). No teste, um canvas de 1000 × 800 com pan de (100, −80) px leva `[-10, 10] × [-8, 8]` a `[-12, 8] × [-9.6, 6.4]`.

Um detalhe fino: o centróide que o detector envia é o da posição **anterior** dos dedos (`calculateCentroid(useCurrent = false)`), e o foco do zoom é calculado no viewport já deslocado. O ponto do mundo que estava sob o centróide anterior $c_0$ foi levado pelo pan até $c_1 = c_0 + \Delta$; o zoom em volta de $c_0$ o move para $c_0 + z\,\Delta$. A diferença para o ideal é $(z - 1)\,\Delta$ por evento: um termo de segunda ordem (produto de duas variações pequenas num quadro), imperceptível na prática. Usar o centróide atual como foco depois do pan tornaria a composição exata. O teste de pinça do ViewModel usa pan zero, então não distingue os dois casos.

### 5.4 Zoom multiplicativo, não aditivo

Todos os zooms do app multiplicam a largura por um fator. Isso combina com a percepção: dobrar a escala parece "o mesmo tanto" de zoom em qualquer nível, enquanto somar uma constante à largura seria um passo enorme perto de `1e-9` e invisível perto de `1e9`. A roda deixa isso explícito: o fator é $1{,}2^{-\Delta y}$ (constante `FACTOR_PER_STEP` em [`PlotGestures.kt`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/PlotGestures.kt)), um homomorfismo do grupo aditivo da rolagem no grupo multiplicativo da escala:

$$
1{,}2^{-a}\cdot 1{,}2^{-b} = 1{,}2^{-(a+b)}
$$

Rolar um passo para cima e um para baixo volta exatamente à escala inicial (o teste da roda confere `zoomIn.zoom × zoomOut.zoom = 1`), e rolagens fracionárias do touchpad compõem sem viés. Em termos de $\ln W$, o zoom vira uma translação: o "espaço natural" do zoom é logarítmico, o que volta a importar na animação (5.6).

### 5.5 Inércia

Ao soltar um arraste com velocidade, o gráfico continua deslizando ([`ViewportMotion.fling`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/ViewportMotion.kt)):

- A velocidade vem de um `VelocityTracker` alimentado com a posição do primeiro ponteiro a cada evento.
- Um `Animatable<Offset>` faz `animateDecay` com `rememberSplineBasedDecay`, a curva de desaceleração do *fling* nativo do Android (a mesma família do `OverScroller`), em pixels.
- Cada quadro manda um `Transformed(panPx = valor − anterior, zoom = 1, centroid = 0)`. A inércia passa pelo mesmo caminho do arraste no ViewModel; a spec 11 previa `AnimationFrame` para a inércia, e a mudança está registrada como desvio ("a conversão pixel → mundo fica toda no VM").
- Só existe um movimento por vez: qualquer toque novo (`awaitFirstDown`) ou evento da roda chama `motion.stop()`, que cancela a coroutine da inércia ou da animação.

**Sem inércia depois de pinça.** `TransformGesture.shouldFling` é `isTransforming && !wasPinch && !wasCanceled`, e `wasPinch` fica verdadeiro se em algum momento do gesto houve mais de um dedo pressionado. O código só diz que "soltar uma pinça deixa o gráfico onde está"; a justificativa usual (interpretação minha) é que os dedos de uma pinça saem da tela em momentos diferentes e o último dedo carrega uma velocidade residual que não é intenção de arrastar. Além disso, o rastreador só olha o primeiro ponteiro, que numa pinça se move em direção oposta ao outro. Também não há inércia se outro detector consumiu o evento (o cursor de leitura começou), caso `wasCanceled`.

| Estratégia de inércia | Modelo | Prós | Contras |
|---|---|---|---|
| Nenhuma | — | Previsível | Sensação "presa" no toque |
| Decaimento exponencial (atrito viscoso) | $v(t) = v_0 e^{-\lambda t}$, desloca $v_0/\lambda$ no total | Fórmula fechada, fácil de ajustar | Cauda longa; não casa com o resto do sistema |
| **Spline do Android** (`SplineBasedDecay`) | Curva física de *fling* da plataforma, dependente da densidade | Mesma sensação das listas e da rolagem do sistema | Opaca (constantes da plataforma) |
| Inércia também no zoom | Decaimento em $\ln W$ | Natural em mapas | Fácil de exagerar; o app opta por não ter |

### 5.6 Animação do viewport

Toque duplo, botões de zoom, enquadrar, ações de acessibilidade e o item da lista de pontos (spec 12) não mudam o viewport na hora: o ViewModel calcula o alvo e emite `GraphUiEffect.AnimateViewportTo(alvo)`. A tela ([`GraphScreen`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/screen/GraphScreen.kt)) chama `motion.animateTo(atual, alvo)`, que anima uma fração de 0 a 1 em 300 ms com `FastOutSlowInEasing` e envia, a cada quadro, `AnimationFrame(lerp(de, para, fração))`. A interpolação é **linear nos quatro limites, no espaço do mundo**:

$$
x_{min}(t) = (1 - u)\,x^{0}_{min} + u\,x^{1}_{min}, \quad u = \mathrm{easing}(t)
$$

e igual para os outros três. Duas propriedades boas:

- **Validade**: a combinação convexa de dois viewports válidos é válida (`xMax(t) > xMin(t)` porque as duas desigualdades valem nas pontas). O KDoc registra isso.
- **Foco fixo no zoom ancorado puro**: se o alvo é um zoom em volta de $f$ com fração $\varphi$, então $x^{1}_{min} = f - \varphi W_1$ e $x^{0}_{min} = f - \varphi W_0$, logo $x_{min}(u) = f - \varphi\,W(u)$. A fração de $f$ fica constante durante toda a animação e o ponto tocado no toque duplo não "escorrega".

O custo é a **velocidade percebida**. A taxa de zoom que o olho percebe é a de $\ln W$, não a de $W$. Com interpolação linear, $\frac{d}{du}\ln W = \frac{W_1 - W_0}{W(u)}$, que varia ao longo da animação na razão $W_1/W_0$. Para o ×2 dos botões, a taxa varia por um fator 2, pouco visível com o *easing* por cima. Para **Enquadrar** a partir de um zoom profundo a diferença é grande: de $W_0 = 10^{-3}$ para $W_1 = 20$, com $u = 0{,}05$ a largura já é ~1, ou seja, 3 das 4,3 décadas acontecem nos primeiros 5% do progresso; o resto da animação parece um zoom pequeno. Interpolar $\ln W$ resolve isso:

$$
W(u) = W_0^{\,1-u}\,W_1^{\,u}
$$

mantendo a fração do foco para preservar o ponto fixo. Para trajetos que combinam pan e zoom, van Wijk e Nuij (2003) derivam o caminho ótimo no espaço $(x, \ln W)$, que afasta, desloca e aproxima de volta, com velocidade percebida uniforme; a função `interpolateZoom` do d3 implementa esse modelo.

| Estratégia de interpolação | Ponto fixo de um zoom ancorado | Velocidade percebida | Pan + zoom combinados | Custo |
|---|---|---|---|---|
| **Linear nos limites** (atual) | Preservado | Varia na razão $W_1/W_0$ | Linha reta no mundo; pode atravessar a região de interesse muito aproximado | Trivial |
| Linear no centro + geométrica na largura | Preservado se a fração do foco for mantida | Uniforme em zoom puro | Pan "rápido demais" quando a janela está pequena | Trivial |
| van Wijk e Nuij (2003) | Não é o objetivo; otimiza o trajeto | Uniforme, com parâmetro $\rho$ de compromisso | Afasta antes de deslocar: o usuário vê o contexto | Fórmulas fechadas com funções hiperbólicas |

Para os casos de uso atuais (×2, ±25% de pan, centrar num ponto), a interpolação linear é adequada. Se o **Enquadrar** a partir de zooms extremos incomodar, a troca para largura geométrica é local a `lerp` em `ViewportMotion.kt`.

### 5.7 "Remover animações"

Os dois movimentos usam APIs do Compose que leem a `MotionDurationScale` do contexto: `animate(…, tween(…))` na animação e `animateDecay` na inércia. Com a escala de animação do sistema em 0, o `AnimationScaleRobolectricTest` (com `createComposeRule(effectContext = MotionDurationScale 0)`) confere que a animação do viewport manda **um único** `AnimationFrame`, com o alvo. A spec 11 registra a verificação manual no marco M4: "com 'Remover animações', enquadrar salta direto". Para a inércia, pelo contrato do Compose o decaimento também deveria terminar no primeiro quadro, saltando para a posição de repouso; não há teste no projeto que confirme isso.

### 5.8 Comportamento nos limites

`Axis.zoomed` limita cada eixo de forma independente. Enquanto nenhum limite atua, o zoom é isotrópico e as unidades continuam quadradas. Quando um eixo chega ao limite e o outro não (por exemplo, `x` em `1e-9` com o canvas em retrato, `y` ainda maior), mais zoom só afeta o outro eixo, e as unidades deixam de ser quadradas. O mesmo vale para `keepingUnits` perto de `MIN_SPAN`/`MAX_SPAN`. É um efeito só nos extremos da faixa de zoom, que sai da leitura do código; nenhum teste trata dele.

## 6. Detector de gestos próprio

[`plotGestures`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/PlotGestures.kt) encadeia quatro `pointerInput`:

```mermaid
flowchart TB
    E[Evento de ponteiro] --> T4["4. detectDragGesturesAfterLongPress<br/>cursor de leitura"]
    T4 --> T3["3. detectTapGestures<br/>toque simples e duplo"]
    T3 --> T2["2. detectScrollZoom<br/>roda do mouse"]
    T2 --> T1["1. detectTransformWithVelocity<br/>arrastar e pinça"]
```

Na passagem principal, o último modificador da cadeia vê o evento primeiro. Assim o cursor de leitura, quando o toque longo acontece, consome os eventos, e o detector de arraste os vê consumidos, cancela o gesto e não dispara inércia.

A spec 11 previa `detectTransformGestures(panZoomLock = false)` mais um `VelocityTracker`. A implementação trocou por um detector próprio (`detectTransformWithVelocity` + `TransformGesture`) porque, nas palavras da spec, "`detectTransformGestures` não expõe o fim do gesto nem a velocidade". O que ele resolve:

| Necessidade | `detectTransformGestures` | Detector próprio |
|---|---|---|
| Saber quando os dedos saíram (para disparar a inércia) | Não há callback de fim | O laço `do … while (algum ponteiro pressionado)` termina no fim do gesto |
| Velocidade de soltura | Não fornece | `VelocityTracker` alimentado a cada evento |
| Distinguir arraste de pinça no gesto inteiro | Não expõe | `wasPinch` fica verdadeiro se houve 2+ dedos em algum momento |
| Saber se outro detector tomou o gesto | Encerra em silêncio | `wasCanceled` quando algum evento chega consumido |
| Parar inércia/animação no novo toque | — | `motion.stop()` logo após `awaitFirstDown` |

O resto segue o detector do Compose: espera o *touch slop* antes de mover (pan acumulado maior que o slop, ou o movimento equivalente do zoom, `|1 − zoom acumulado| × largura/2`), usa `calculatePan`, `calculateZoom` e `calculateCentroid(useCurrent = false)`, e consome as mudanças de posição depois de aplicar. Uma diferença que notei, com a ressalva de que depende da versão do Compose: no detector da biblioteca o movimento do zoom é medido em relação ao tamanho do centróide (distância média dos dedos ao centro), e aqui em relação a metade da largura do canvas. Rotação não é tratada: o plano não gira.

A roda do mouse fica em outro `pointerInput` que escuta `PointerEventType.Scroll`, para cada evento com `scrollDelta.y ≠ 0` manda `Transformed(pan zero, 1,2^(−Δy), posição do ponteiro)` e consome. O caminho no ViewModel é o mesmo da pinça, o que permitiu medir o desempenho do zoom no M4 com rolagem injetada por `adb` (seção 8).

## 7. Acessibilidade do plano

Em [`PlotAccessibility.kt`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/PlotAccessibility.kt) e [`TraceOverlay.kt`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/TraceOverlay.kt):

- **Descrição do canvas** (R6.1): as funções desenhadas e as faixas visíveis, no formato "Gráfico com 2 funções: função 1 igual a sin(x), função 2 igual a x^2. x de −10 a 10, y de −6 a 6". Os limites saem com até 6 algarismos significativos e o separador do locale (`plotValueText`).
- **Ações personalizadas** (R6.2): aproximar, afastar, mover para esquerda/direita/cima/baixo e enquadrar. Elas mandam os mesmos eventos dos botões; o pan acessível anda 25% da largura ou da altura (`PAN_FRACTION`) e também é animado.
- **Botões** **+**, **−** e **Enquadrar** ([`ZoomControls.kt`](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/ZoomControls.kt)) com 48 dp, rótulo e `testTag`: a alternativa à pinça para quem não faz gestos com dois dedos.
- **Cursor de leitura** (R4.3 e R6.3): pressionar e arrastar mostra uma linha vertical no `x` do dedo, um ponto em cada curva definida e visível, e uma etiqueta com `x` e `fₙ(x)` ("indefinido" para `NaN`). A etiqueta é uma região viva educada (`LiveRegionMode.Polite`), então o leitor de tela anuncia os valores enquanto o dedo anda. O `x` vem de `GraphViewport.worldX`, a mesma transformação inversa da seção 2.1.

## 8. Desempenho

Só números registrados nas specs:

| Medição | Resultado | Fonte |
|---|---|---|
| Amostragem de 1080 px (domínio, JVM) | ~0,6 ms (requisito: < 20 ms) | Spec 10, R3.5; tabela §6 de [`ordem-de-execucao.md`](../../.kiro/specs/ordem-de-execucao.md), linha 10 |
| Marco M4: `sin(x)`, `x^2`, `tan(x)`; arrastar, inércia e zoom pela roda (24 passos de `input mouse scroll`), AVD `Pixel_Tablet_Google_Api` 2560 × 1600 com GPU do host | 434 quadros, 1,15% com atraso (5 quadros), p50 17 ms, p90 21 ms, p99 25 ms | [Spec 11, design](../../.kiro/specs/11-plotagem-interativa/design.md), "Desvios"; tabela §6, linha 11 |
| Mesma medição com renderização por software (SwiftShader) | p50 85 ms, descartada | Mesmas fontes |
| "Remover animações" ligado | Enquadrar salta direto; curva nova sai inteira | Spec 11, design |

A pinça real não pode ser injetada com `adb input`; a roda gera o mesmo `Transformed(zoom, centróide)` e percorre o mesmo caminho de ViewModel, amostragem e desenho, e por isso foi usada como substituta. A amostragem roda fora da main, uma `async` por função no dispatcher `DEFAULT`, com `conflate` + `collectLatest`, e cobre 1,5× os pixels por causa da margem de 25% de cada lado (tabela §6, linha 11).

O que mantém o quadro barato, segundo o código: o gesto só troca quatro `Double`s; as marcas são O(número de marcas); a grade desenha, por nível, no máximo ~$E/a$ linhas (o nível mais fino tem espaçamento ≥ $a$). Essas são contas a partir do código, não medições.

## 9. Testes que sustentam o comportamento

| Teste | O que garante |
|---|---|
| [`ViewportTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/model/ViewportTest.kt) | Pan em unidades do mundo; zoom com foco fixo no pixel; limites `1e-9`/`1e9`; janela distinta longe da origem; entradas inválidas; `zoomAxes`; `expandedBy`; `standard` com unidades quadradas |
| [`ScreenMapperTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/viewport/ScreenMapperTest.kt) | Cantos, `y` invertido, ida e volta em 1e-9 relativo, tamanho ≤ 0 |
| [`AxisTicksTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/axis/AxisTicksTest.kt) | Passo 1–2–5, zero incluído, casas decimais, múltiplos exatos, científica por passo e por magnitude, sinal na mantissa, no máximo `alvo + 1` marcas |
| [`GridLevelTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/component/GridLevelTest.kt) | Opacidade proporcional ao espaçamento, saída dos níveis grossos, continuidade em 18 décadas, níveis em razão 10 |
| [`PlotGesturesRobolectricTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/component/PlotGesturesRobolectricTest.kt) | Arraste move com o dedo; inércia após arraste rápido; pinça sem inércia; toque duplo; cursor de leitura sem mover o viewport; roda aproxima e afasta no ponteiro |
| [`GraphViewModelTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphViewModelTest.kt) | Viewport padrão quadrado; arraste no mesmo evento; ponto sob o centróide fixo; alvos de toque duplo, botões, pan acessível e enquadrar; `AnimationFrame`; rotação mantém `x`; margem de 25% |
| [`AnimationScaleRobolectricTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/component/AnimationScaleRobolectricTest.kt) | Com escala 0, a animação do viewport manda só o alvo |
| [`GraphContentRobolectricTest`](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/screen/GraphContentRobolectricTest.kt) | Descrição do canvas, ações personalizadas, botões ≥ 48 dp, etiqueta do cursor, retrato e paisagem |

## 10. Pontos em aberto

- **Animação linear nos limites** dá velocidade de zoom não uniforme em saltos grandes (5.6). A troca para largura geométrica é pequena e local.
- **Foco da pinça**: o centróide anterior com o foco avaliado depois do pan introduz um erro de segunda ordem $(z-1)\Delta$ por evento (5.3). O detector do Compose também entrega o centróide anterior; não é um defeito visível, mas é uma imprecisão conhecida.
- **Unidades quadradas nos limites**: o limite por eixo pode deformar o plano nos extremos do zoom (5.8).
- **Colisão de rótulos**: não há verificação; rótulos científicos longos podem se aproximar com zoom profundo longe da origem (3.4).
- **`zoomAxes`** existe para "pinça anisotrópica opcional" (spec 10, R2.2), mas nenhum gesto o usa; hoje só a rotação (`keepingUnits`) o chama.

## 11. Referências

- HECKBERT, Paul S. Nice numbers for graph labels. In: GLASSNER, Andrew S. (ed.). *Graphics Gems*. Boston: Academic Press, 1990.
- TALBOT, Justin; LIN, Sharon; HANRAHAN, Pat. An extension of Wilkinson's algorithm for positioning tick labels on axes. *IEEE Transactions on Visualization and Computer Graphics*, v. 16, n. 6, 2010 (InfoVis 2010).
- WILKINSON, Leland. *The Grammar of Graphics*. 2. ed. New York: Springer, 2005.
- VAN WIJK, Jarke J.; NUIJ, Wim A. A. Smooth and efficient zooming and panning. In: *IEEE Symposium on Information Visualization (InfoVis 2003)*. IEEE, 2003.
- GOLDBERG, David. What every computer scientist should know about floating-point arithmetic. *ACM Computing Surveys*, v. 23, n. 1, 1991.
- PORTER, Thomas; DUFF, Tom. Compositing digital images. *Computer Graphics (SIGGRAPH '84 Proceedings)*, v. 18, n. 3, 1984.
- FOLEY, James D.; VAN DAM, Andries; FEINER, Steven K.; HUGHES, John F. *Computer Graphics: Principles and Practice*. 2. ed. Reading: Addison-Wesley, 1990 (transformações de janela para *viewport*).
- Specs do projeto: [10 — requisitos](../../.kiro/specs/10-motor-graficos/requirements.md), [10 — design](../../.kiro/specs/10-motor-graficos/design.md), [11 — requisitos](../../.kiro/specs/11-plotagem-interativa/requirements.md), [11 — design](../../.kiro/specs/11-plotagem-interativa/design.md), [ordem de execução](../../.kiro/specs/ordem-de-execucao.md).

## Veja também

- [Expressões numéricas](01-expressoes-numericas.md)
- [Desenho dos gráficos](03-desenho-dos-graficos.md)
- [Análise de funções](04-analise-de-funcoes.md)
- [README](../../../README.md)
