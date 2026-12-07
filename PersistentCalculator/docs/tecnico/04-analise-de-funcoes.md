# Análise de funções: pontos notáveis e tabela de valores

> Como a tela de gráficos encontra raízes, máximos, mínimos e interseções no intervalo visível, por que cada algoritmo foi escolhido, quais são os limites do `Double` e como a tabela de valores evita o erro acumulado. Specs de origem: [10 — Motor de gráficos](../../.kiro/specs/10-motor-graficos/requirements.md) (R5) e [12 — Análise de funções](../../.kiro/specs/12-analise-funcoes/requirements.md) (R1 e R2).

## Sumário

1. [Visão geral do pipeline](#1-visão-geral-do-pipeline)
2. [Raízes](#2-raízes)
3. [Máximos e mínimos locais](#3-máximos-e-mínimos-locais)
4. [Limpeza do x: ShortestDecimal](#4-limpeza-do-x-shortestdecimal)
5. [Interseções](#5-interseções)
6. [Limites, custo e agendamento](#6-limites-custo-e-agendamento)
7. [Estabilidade da seleção entre reanálises](#7-estabilidade-da-seleção-entre-reanálises)
8. [Tabela de valores](#8-tabela-de-valores)
9. [Divergências e pontos em aberto](#9-divergências-e-pontos-em-aberto)
10. [Referências](#10-referências)

Os arquivos citados ficam em `app/src/main/java/com/br/persistentcalculator/feature/graph/`. Os buscadores estão em `domain/analysis/` e trabalham sobre `RealFunction = (Double) -> Double`, uma função anônima. Eles não conhecem ids, cores nem viewport, só `xMin`, `xMax` e o número de intervalos da grade.

---

## 1. Visão geral do pipeline

[FunctionAnalyzer.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/FunctionAnalyzer.kt) recebe as funções visíveis, o viewport e o modo de ângulo. Para cada função ele chama o `RootFinder` e o `ExtremaFinder`, e para cada par de funções chama o `IntersectionFinder`. A classe é pura e síncrona. O `GraphViewModel` a executa no dispatcher `DEFAULT`.

```mermaid
flowchart TD
    A["Funções visíveis + intervalo x visível"] --> G["SampleGrid: 1000 intervalos, 1001 pontos; escala = mediana de abs(f)"]
    G --> R1["Raízes: troca de sinal entre vizinhos"]
    G --> R2["Raízes duplas: mínimo local de abs(f) sem troca de sinal"]
    G --> E1["Extremos: troca de sinal da derivada numérica"]
    R1 --> N["Newton com salvaguarda"]
    R2 --> S1["Seção áurea em abs(f)"]
    E1 --> S2["Seção áurea em f ou -f"]
    N --> F1["Filtro de falsa raiz: abs(f) <= 1e-6 * escala"]
    S1 --> F2["Filtro de raiz dupla: abs(f) < 1e-9 * escala"]
    S2 --> F3["Teste de continuidade: descarta polos"]
    F1 --> D["Ordena, deduplica (1e-9 relativo), teto de 50"]
    F2 --> D
    F3 --> T["Teto de 50"]
    D --> C["ShortestDecimal: x mais curto que é solução tão boa"]
    T --> C
    C --> O["Por função: raízes + extremos ordenados por x, teto de 50, marca truncada"]
```

Quatro fases se repetem nos três buscadores:

| Fase | O que faz | Onde |
|---|---|---|
| Amostragem | Grade uniforme de `samples` intervalos. O último ponto é `xMax` exato, e não `xMin + n·passo`, para não sair do intervalo por arredondamento. | [SampleGrid.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/SampleGrid.kt) |
| Detecção | Acha intervalos da grade que **cercam** um candidato: troca de sinal de $f$, mínimo local de $\lvert f\rvert$ ou troca de sinal de $f'$. | `RootFinder`, `ExtremaFinder` |
| Refinamento | Método local dentro do intervalo cercado (Newton com salvaguarda ou seção áurea). | `RootFinder.refine`, `GoldenSectionSearch` |
| Filtros | Descartam polos, falsas raízes e duplicatas, e limitam a quantidade. | buscadores e `FunctionAnalyzer` |

A grade ([SampleGrid.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/SampleGrid.kt)) devolve `null` quando o intervalo é inválido (`xMax <= xMin` ou limites não finitos) ou quando a função não está definida em nenhum ponto. Ela também calcula a **escala**: a mediana de $\lvert f\rvert$ nos pontos finitos, ou 1 se a mediana for 0. Usar a mediana, e não o máximo, impede que os valores enormes perto de uma assíntota afrouxem as tolerâncias. As tolerâncias de falsa raiz e de raiz dupla são relativas a essa escala, então as decisões não mudam se $f$ for multiplicada por uma constante.

Na versão de produção, `FunctionAnalyzer.SAMPLES = 1000`. O KDoc lembra que isso separa raízes distantes 1/500 da largura visível.

---

## 2. Raízes

Código: [RootFinder.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/RootFinder.kt). Testes: [RootFinderTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/analysis/RootFinderTest.kt).

### 2.1 Três fontes de candidatos

```kotlin
val candidates = exactZeros(grid) + signChangeRoots(function, grid) + doubleRoots(function, grid)
return deduplicate(candidates.sorted()).take(MAX_RESULTS).map { CriticalPoint(CriticalPointType.ROOT, it, function(it)) }
```

1. **Zero exato num ponto da grade** (`ys[i] == 0.0`) já é raiz. Exemplo de teste: `x(x−1)` em $[-1, 2]$ com 3 intervalos devolve `[0.0, 1.0]`, cada raiz uma vez.
2. **Troca de sinal** entre vizinhos finitos e não nulos é refinada por Newton com salvaguarda (§2.2) e passa pelo filtro de falsa raiz (§2.5).
3. **Raiz dupla**: mínimo local estrito de $\lvert f\rvert$, sem troca de sinal e sem zero exato, refinado pela seção áurea (§2.4).

Antes de tudo, `grid.isIdenticallyZero` (todo ponto definido vale exatamente 0) devolve lista vazia. O `RootFinder` só reporta raízes **isoladas**. Os testes `0` e `x-x` não devolvem nada.

### 2.2 Newton com salvaguarda

```kotlin
while (!converged && iterations < MAX_ITERATIONS) {
    val fx = function(x)
    if (fx == 0.0) {
        converged = true
    } else {
        if (fx.sign == signAtA) a = x else b = x
        val candidate = newtonStepOrBisection(function, x, fx, a, b)
        converged = abs(candidate - x) < CONVERGENCE * max(1.0, abs(x))
        x = candidate
    }
    iterations++
}
```

```kotlin
val newton = x - fx / NumericDerivative.at(function, x)
val accepted = newton.isFinite() && newton > a && newton < b && abs(function(newton)) <= abs(fx)
return if (accepted) newton else (a + b) / 2
```

O método começa no ponto médio do intervalo da grade. A cada iteração:

- **Atualiza o cerco**: o ponto atual substitui `a` ou `b` conforme o sinal, então $[a, b]$ sempre contém uma troca de sinal.
- **Tenta Newton**: $x_{k+1} = x_k - f(x_k)/\tilde f'(x_k)$, com $\tilde f'$ a derivada numérica (§2.3).
- **Salvaguarda**: o passo só é aceito se for finito, cair **estritamente dentro** do cerco e não aumentar $\lvert f\rvert$. Senão, faz bisseção. Derivada nula dá passo infinito e cai na bisseção.
- **Parada**: $\lvert x_{k+1}-x_k\rvert < 10^{-12}\cdot\max(1, \lvert x_k\rvert)$, ou $f(x_k) = 0$ exato, ou 100 iterações (`MAX_ITERATIONS`).

**Convergência.** Perto de uma raiz simples $r$ ($f'(r) \neq 0$) e com $f \in C^2$, Newton satisfaz

$$e_{k+1} \approx \frac{f''(r)}{2f'(r)}\, e_k^2,$$

ou seja, convergência quadrática: o número de algarismos corretos dobra a cada passo. Com derivada aproximada, de erro relativo $\eta$, aparece um termo linear: $e_{k+1} \approx C e_k^2 + \eta\, e_k$. Como $\eta \sim \varepsilon^{2/3} \approx 3{,}7\times10^{-11}$ (§2.3), esse termo só importa quando o erro já está perto da precisão da máquina. Longe da raiz, a bisseção reduz o cerco pela metade, e a convergência é ao menos linear com razão 1/2.

Há uma nuance, que o KDoc de `refine` registra desde o PR #20 (antes ele prometia "converge sempre, ao menos linearmente"). Um passo de Newton aceito garante que $\lvert f\rvert$ não aumenta e que o ponto fica dentro do cerco. Ele **não** garante que o cerco encolha pela metade. O `rtsafe` do *Numerical Recipes* usa um critério mais forte: rejeita Newton se o passo não for menor que metade do anterior. Aqui o término é garantido pelo teto de 100 iterações. A redução geométrica do cerco só vale nos passos de bisseção. Em raiz múltipla com troca de sinal, como `x^3`, Newton é aceito e converge linearmente com razão $(m-1)/m = 2/3$, em vez de 1/2.

**Critério de parada.** Na fase quadrática, $\lvert x_{k+1}-x_k\rvert \approx \lvert e_k\rvert$. Parar com passo de $10^{-12}$ deixa um erro da ordem de $C\cdot10^{-24}$, isto é, o ruído do `Double`. Se o último passo foi bisseção, o erro é a própria tolerância. Por isso a [spec 10](../../.kiro/specs/10-motor-graficos/design.md) testa `x²−2` com $10^{-12}$ absoluto e as raízes de `sin` com $10^{-12}\cdot\max(1,\lvert x\rvert)$.

**Custo por iteração.** São 1 avaliação de $f(x)$, mais 2 da derivada central, mais 1 de $f$ no candidato quando ele é finito e cai dentro do cerco (o `&&` curto-circuita). Ao todo, 3 a 4 avaliações. Na iteração seguinte, $f(x_{k+1})$ é recalculado, embora já tenha sido calculado na checagem de aceitação. Essa é uma economia possível que o código não faz.

### 2.3 Derivada numérica

Código: [NumericDerivative.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/NumericDerivative.kt).

```kotlin
private val CBRT_EPSILON = cbrt(1.0.ulp)

fun at(function: RealFunction, x: Double): Double {
    val step = (x + CBRT_EPSILON * max(1.0, abs(x))) - x
    return (function(x + step) - function(x - step)) / (2 * step)
}
```

A diferença central é $D_h f(x) = \dfrac{f(x+h)-f(x-h)}{2h}$. Pelo desenvolvimento de Taylor, $D_h f(x) = f'(x) + \tfrac{h^2}{6}f'''(\xi)$, o que dá erro de truncamento $O(h^2)$. Em ponto flutuante, cada $f$ tem erro relativo da ordem de $\varepsilon$ (com $\varepsilon = 2^{-52} \approx 2{,}22\times10^{-16}$, o `1.0.ulp` do código), e a diferença perde $\sim\varepsilon\lvert f\rvert/h$. O erro total é

$$E(h) \approx \frac{\lvert f'''\rvert}{6}h^2 + \frac{\varepsilon\lvert f\rvert}{h}, \qquad E'(h) = 0 \;\Rightarrow\; h^{*} = \left(\frac{3\varepsilon\lvert f\rvert}{\lvert f'''\rvert}\right)^{1/3} \sim \varepsilon^{1/3},$$

com erro mínimo $E(h^*) \sim \varepsilon^{2/3}$. Para $\lvert f\rvert \sim \lvert f'''\rvert \sim 1$, $\sqrt[3]{\varepsilon} \approx 6{,}06\times10^{-6}$ e $\varepsilon^{2/3} \approx 3{,}7\times10^{-11}$. O fator $\max(1, \lvert x\rvert)$ deixa o passo relativo para $\lvert x\rvert > 1$.

O passo é reajustado para `(x + h) − x`. Assim, o denominador usa a distância que realmente separa os pontos avaliados, não o $h$ pedido, que pode não ser representável perto de $x$. É o mesmo truque descrito em *Numerical Recipes*, §5.7. Se $f$ for indefinida em $x\pm h$, o resultado é `NaN` (teste: `sqrt(x)` em 0).

**Limite perto da origem.** Para $\lvert x\rvert < 1$, o passo é absoluto, $h \approx 6\times10^{-6}$. Se $f$ varia numa escala menor que $h$, a estimativa é dominada pelo termo de truncamento. Para $f(x) = x^3$, a conta é exata em álgebra:

$$D_h(x^3) = \frac{(x+h)^3-(x-h)^3}{2h} = 3x^2 + h^2,$$

e com $x \ll h$ a "derivada" vale $\approx h^2 \approx 3{,}7\times10^{-11}$, não $3x^2$. O passo de Newton fica minúsculo e pode disparar o critério de parada antes de $x$ chegar a 0. O teste de `x^3` exige só $10^{-6}$, e a limpeza do §4 leva o resultado a 0 quando $f(0) = 0$ é "tão bom quanto". Isto é análise do algoritmo, não uma medição.

### 2.4 Raízes duplas: tangência sem troca de sinal

$x^2$ em 0 não troca de sinal, então a bisseção não a vê. O `RootFinder` procura então um **mínimo local estrito de $\lvert f\rvert$** entre três pontos da grade com o mesmo sinal:

```kotlin
left.isFinite() && middle.isFinite() && right.isFinite() && middle != 0.0 &&
    left.sign == middle.sign && middle.sign == right.sign &&
    abs(middle) < abs(left) && abs(middle) <= abs(right)
```

Em seguida minimiza $\lvert f\rvert$ por seção áurea em $[x_{i-1}, x_{i+1}]$ e aceita o ponto se $\lvert f\rvert < 10^{-9}\cdot\text{escala}$ (`DOUBLE_ROOT_TOLERANCE`). A desigualdade assimétrica (`<` à esquerda, `<=` à direita) evita contar duas vezes um platô de dois pontos iguais.

- `x^2` e `(x-3)^2` são reportadas. O teste usa 1000 e 999 intervalos, porque com 999 o 0 não cai na grade.
- `x^2+1` e `x^2+0.001` **não** são reportadas: o mínimo de $\lvert f\rvert$ (0,001) passa de $10^{-9}$ vezes a escala (a mediana de $x^2+0{,}001$ em $[-10, 10]$ fica na casa das dezenas).
- O preço é um falso positivo inevitável. Uma função que **não** toca o eixo, mas chega a menos de $10^{-9}\cdot\text{escala}$ dele, vira raiz dupla. Em `Double` e relativo à escala, as duas situações são indistinguíveis.
- Duas raízes simples no **mesmo** intervalo da grade, como $x^2 - 10^{-12}$ com raízes em $\pm10^{-6}$, também não trocam de sinal entre vizinhos. Na melhor das hipóteses saem como uma raiz só. É a resolução da grade.

### 2.5 Polos que parecem raízes

`1/x` troca de sinal em 0, e `tan(x)` troca em cada assíntota $\pi/2 + k\pi$. O refinamento converge para o polo, porque o cerco continua contendo a troca de sinal. Em `1/x`, o passo de Newton é $x - \frac{1/x}{-1/x^2} = 2x$. Ele diminui $\lvert f\rvert$, mas sai do cerco, então vira bisseção, e a bisseção cerca o polo. Por isso o filtro:

```kotlin
.filter { abs(function(it)) <= FALSE_ROOT_TOLERANCE * grid.scale }   // 1e-6 · mediana de |f|
```

Numa raiz verdadeira, $\lvert f\rvert$ refinado fica perto de $\varepsilon\cdot\text{escala}$. Num polo, fica enorme (ou `NaN`). A margem entre os dois casos é de muitas ordens de grandeza, então o limiar $10^{-6}$ não é crítico. O mesmo filtro elimina **qualquer** salto com troca de sinal, não só polos. Nos testes, `1/x` não tem raízes (com 1000 e 999 intervalos) e `tan(x)` em $[-10, 10]$ tem exatamente as 7 raízes $k\pi$, sem as assíntotas.

### 2.6 Alternativas para achar raízes

A eficiência por avaliação é o índice de Ostrowski, $p^{1/m}$: ordem $p$ com $m$ avaliações por iteração.

| Método | Ordem | Garantia (com cerco) | Avaliações por iteração | Precisa de $f'$? | Raiz múltipla | Implementação | Prós | Contras |
|---|---|---|---|---|---|---|---|---|
| Bisseção | 1 (razão 1/2) | sim | 1 | não | linear, como sempre (precisa de troca de sinal) | trivial | robusta, número de passos previsível: $\lceil\log_2(L/\tau)\rceil$ | lenta: cerca de 1 bit por avaliação |
| Newton puro | 2 (raiz simples) | não | 2 ($f$, $f'$), ou 3 com diferença central | sim | linear, razão $(m-1)/m$ | trivial | muito rápido perto da raiz | diverge, cicla ou sai do intervalo |
| Secante | $\varphi \approx 1{,}618$ | não | 1 | não | linear | trivial | eficiência 1,618 por avaliação | mesmos riscos do Newton |
| Regula falsi | 1 | sim | 1 | não | lenta | simples | mantém o cerco | um extremo fica preso; pode ser mais lenta que a bisseção |
| Illinois (regula falsi modificada) | $\approx 1{,}442$ | sim | 1 | não | lenta | simples | corrige a estagnação da regula falsi | ainda abaixo de Brent |
| Dekker (1969) | superlinear | sim | 1 | não | degrada | média | secante com recuo para bisseção | pior caso pode ser muito pior que a bisseção |
| **Brent (1973)** | $\approx 1{,}84$ (interpolação quadrática inversa) | sim, com cota no pior caso | 1 | não | degrada para bisseção | média/alta | padrão de bibliotecas (`zeroin`, `brentq`) | lógica de decisão sutil |
| Ridders (1979) | 2 por iteração ($\sqrt2$ por avaliação) | sim | 2 | não | degrada | simples | robusto e compacto | 2 avaliações por passo |
| **Newton com salvaguarda (este app)** | 2 perto de raiz simples | sim (cerco preservado; término pelo teto de 100) | 3–4 (derivada central + checagem) | sim (numérica) | linear | simples | fácil de testar; usa a derivada que já existe | eficiência por avaliação $2^{1/4} \approx 1{,}19$, abaixo da secante |
| Métodos intervalares (Newton intervalar, Krawczyk) | 2 | **prova** existência e unicidade | extensão intervalar de $f$ e $f'$ | sim (intervalar) | trata, com mais custo | alta | acha **todas** as raízes com certificado | exige aritmética intervalar no motor de expressões |

### 2.7 Por que esta escolha

- A [spec 10](../../.kiro/specs/10-motor-graficos/requirements.md) (R5.2) pede Newton com salvaguarda, seguindo `docs/algoritmos-calculadora.md`, Parte 2 §2.
- O custo dominante é a grade, não o refinamento. São 1001 avaliações para achar os cercos, contra algumas dezenas por raiz no refinamento (§6.3). Trocar por Brent reduziria a parte menor do custo.
- A precisão final é limitada pelo `Double` e pelo critério de $10^{-12}$, não pelo método: com o cerco preservado, qualquer um dos métodos com garantia chega lá.
- Fica registrado como alternativa razoável: o método de Brent daria a mesma garantia com 1 avaliação por iteração e sem derivada numérica. Isso também elimina o problema de $h$ absoluto perto da origem (§2.3).

---

## 3. Máximos e mínimos locais

Código: [ExtremaFinder.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/ExtremaFinder.kt), [GoldenSectionSearch.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/GoldenSectionSearch.kt). Testes: [ExtremaFinderTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/analysis/ExtremaFinderTest.kt).

### 3.1 Detecção pela troca de sinal da derivada

O buscador calcula $\tilde f'$ em cada um dos 1001 pontos da grade e classifica cada par vizinho:

```kotlin
!left.isFinite() || !right.isFinite() -> null
left > 0.0 && right <= 0.0 -> CriticalPointType.MAXIMUM
left < 0.0 && right >= 0.0 -> CriticalPointType.MINIMUM
```

O lado `≤`/`≥` pega o extremo que cai exatamente num ponto da grade ($\tilde f' = 0$ ali). O par seguinte, que começa em 0, não satisfaz `> 0` nem `< 0`, então o extremo não é contado duas vezes. Pontos não suaves também funcionam: o teste `-abs(x)` acha o máximo em 0. `x^3` não tem extremos, porque $f' \geq 0$ dos dois lados.

### 3.2 Seção áurea

O refinamento minimiza $f$ (mínimo) ou $-f$ (máximo) no intervalo da grade:

```kotlin
while (b - a > RELATIVE_TOLERANCE * max(1.0, max(abs(a), abs(b))) && iterations < MAX_ITERATIONS) {
    if (fc < fd) {
        b = d; d = c; fd = fc
        c = b - INVERSE_PHI * (b - a); fc = function(c)
    } else {
        a = c; c = d; fc = fd
        d = a + INVERSE_PHI * (b - a); fd = function(d)
    }
    iterations++
}
return (a + b) / 2
```

(Trecho condensado: no arquivo, cada atribuição está numa linha.) Constantes: $r = 1/\varphi = (\sqrt5-1)/2 \approx 0{,}618$, `RELATIVE_TOLERANCE = 1e-10` e `MAX_ITERATIONS = 200`.

**Por que um ponto é reaproveitado.** Num intervalo $[a,b]$ de largura $L$, os pontos internos são $c = b - rL$ e $d = a + rL$. Se $f(c) < f(d)$, o mínimo (de uma função unimodal) está em $[a, d]$, de largura $rL$. O novo ponto da direita teria de ser

$$d' = a + r\cdot(rL) = a + r^2 L.$$

Como $r$ é raiz de $r^2 + r - 1 = 0$, vale $r^2 = 1 - r$, e então $d' = a + (1-r)L = b - rL = c$. O antigo $c$ já é o novo $d$, e seu valor $f(c)$ é reaproveitado. O caso simétrico é igual. Por isso a seção áurea gasta **uma avaliação por passo** e reduz o intervalo pelo fator $0{,}618$ a cada avaliação. A razão áurea é a única proporção fixa com essa propriedade, e Kiefer (1953) mostrou que a busca de Fibonacci, da qual a áurea é o limite, é ótima entre as buscas sequenciais sem derivada para funções unimodais.

**Quantas iterações.** São $n = \lceil \ln(L/\tau)/\ln\varphi \rceil$, com $\tau = 10^{-10}\max(1,\lvert a\rvert,\lvert b\rvert)$. Com a largura visível padrão de 20, o intervalo da grade é $L = 0{,}02$, o que dá $\ln(2\times10^8)/\ln\varphi \approx 39{,}7$, ou seja, 40 iterações e 42 avaliações. Para raiz dupla o intervalo tem dois passos ($L = 0{,}04$), o que dá 42 iterações.

**Empates e `NaN`.** A comparação é estrita (`fc < fd`), então um empate descarta a parte da esquerda. Na zona onde $f$ é plana em `Double` (§3.4), todas as comparações empatam, e o ponto final depende de onde o intervalo entrou nessa zona. Na prática ele é arbitrário dentro do platô. Com `NaN`, a regra é descartar o lado indefinido. `keepsLeft(fc, fd)` vale `fc < fd || (fd.isNaN() && !fc.isNaN())`:
- com `NaN` em `c`, toda comparação dá falso e a esquerda sai;
- com `NaN` só em `d`, a direita sai;
- com os dois indefinidos, sai a esquerda.

Até o PR #20 a condição era só `fc < fd`, e um `NaN` em `d` fazia o código descartar a **esquerda**, mantendo o lado indefinido. O [GoldenSectionSearchTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/analysis/GoldenSectionSearchTest.kt) cobre os dois lados (`(x − 0,3)²` indefinida para x > 0,5, e o espelho).

### 3.3 Teste de continuidade: polos com derivada que troca de sinal

Em `1/x^2`, $\tilde f'$ é positiva à esquerda de 0 e negativa à direita, e o par é classificado como máximo. A seção áurea corre para o polo. Valor e derivada no ponto, sozinhos, não distinguem um polo de um pico estreito e finito. O teste distingue pela forma como $f$ varia em volta:

```kotlin
val tolerance = CONTINUITY_TOLERANCE * max(abs(point.y), scale)   // 0,1 · max(|f(x*)|, escala)
return point.y.isFinite() &&
    abs(function(point.x - delta) - point.y) <= tolerance &&
    abs(function(point.x + delta) - point.y) <= tolerance
```

Aqui $\delta = 10^{-3}\cdot\text{passo da grade}$. Num extremo suave, $f(x^*\pm\delta) - f(x^*) \approx \tfrac12 f''\delta^2$, uma variação minúscula. Num polo, $f$ despenca. O teste de `1/(x^2+0.000001)` (pico de altura $10^6$, largura $\sim10^{-3}$) mostra o caso de fronteira: com $\delta = 2\times10^{-5}$, a variação relativa é $\approx \delta^2/10^{-6} = 4\times10^{-4}$, bem abaixo de 10%, e o pico é mantido. `1/x^2` e `-1/x^2` (este com 999 intervalos) são descartados.

### 3.4 Limite fundamental: perto de um extremo, $f$ é plana

Seja $x^*$ um mínimo com $f''(x^*) \neq 0$. Pela expansão de Taylor,

$$f(x^*+h) - f(x^*) \approx \tfrac12 f''(x^*)\,h^2 .$$

Em `Double`, dois valores de $f$ só se distinguem se diferirem em pelo menos $\sim\varepsilon\lvert f(x^*)\rvert$. Logo, todos os $x$ com

$$\tfrac12\lvert f''\rvert h^2 < \varepsilon\lvert f(x^*)\rvert \quad\Longleftrightarrow\quad \lvert h\rvert < \sqrt{\frac{2\varepsilon\lvert f(x^*)\rvert}{\lvert f''(x^*)\rvert}}$$

têm o **mesmo** valor de $f$ arredondado. Para $\lvert f\rvert \sim \lvert f''\rvert \sim 1$, isso dá $\sqrt{2\varepsilon} \approx 2\times10^{-8}$. Nenhum método que só compara valores de $f$ (seção áurea, busca ternária, Brent) acha $x^*$ com erro relativo melhor que $O(\sqrt\varepsilon)$. Essa é a observação clássica de *Numerical Recipes*, §10.1. Encolher o intervalo até $10^{-10}$ não ganha algarismos: só escolhe um ponto ao acaso no platô.

Os dois casos reais que motivaram a limpeza do §4 (registrados na [ordem de execução, §6](../../.kiro/specs/ordem-de-execucao.md), linha 12, e no KDoc de `ShortestDecimal`):

- **Mínimo de `x^2-4`.** No AVD, o cartão mostrava $x = -4{,}37\times10^{-11}$ em vez de 0. Em binary64, `x*x - 4` vale exatamente $-4$ para $\lvert x\rvert \lesssim 1{,}49\times10^{-8}$. A conta: $x^2$ some ao ser somado a $-4$ quando é menor que meio ulp de 4, que é $2{,}2\times10^{-16}$, isto é, $\lvert x\rvert < \sqrt{2{,}2\times10^{-16}} \approx \sqrt\varepsilon$. O ponto $-4{,}37\times10^{-11}$ está dentro desse platô.
- **Máximo de `sin`.** Segundo o KDoc, sem limpeza o cartão mostraria $1{,}5707963397$, enquanto $\pi/2 = 1{,}5707963267\ldots$ O erro é de $1{,}29\times10^{-8}$: o valor diverge a partir da 8ª casa decimal (9º algarismo significativo). A fórmula prevê $\sqrt{2\varepsilon\cdot1/1} \approx 2{,}1\times10^{-8}$, e o erro cabe nesse limite. Em binary64, $\sin(1{,}5707963397) = 1 - 2^{-53}$, que é o `Double` imediatamente abaixo de 1: a diferença para o máximo verdadeiro está no último bit.

Estes números são deduções e contas em binary64, não medições novas no app. Os valores de cartão vêm dos registros citados: o do AVD para `x^2-4` e o do KDoc para `sin`.

### 3.5 Alternativas para extremos

| Método | Ordem | Avaliações por iteração | Derivadas | Garantia | Precisão alcançável em $x$ | Implementação | Prós | Contras |
|---|---|---|---|---|---|---|---|---|
| **Seção áurea (este app)** | 1 (razão 0,618 por avaliação) | 1 | nenhuma | sim, se unimodal no intervalo | $O(\sqrt\varepsilon)$ relativo | trivial | robusta, aceita cantos (`-abs(x)`) | lenta perto do fim; passos inúteis dentro do platô |
| Busca ternária | 1 (razão 2/3 por iteração) | 2 | nenhuma | sim, se unimodal | $O(\sqrt\varepsilon)$ | trivial | fácil de explicar | $(2/3)^{1/2} \approx 0{,}816$ por avaliação, pior que 0,618 |
| Brent para minimização (1973, `fmin`) | $\approx 1{,}32$ (parabólica) | 1 | nenhuma | sim (recua para a áurea) | $O(\sqrt\varepsilon)$ | média | padrão de bibliotecas; rápido em $f$ suave | mais estado e casos; mesmo limite de precisão |
| Interpolação parabólica pura | $\approx 1{,}32$ | 1 | nenhuma | não | $O(\sqrt\varepsilon)$ | simples | rápida em $f$ quase quadrática | instável longe do mínimo |
| Newton em $f'$ | 2 | $f'$ e $f''$ | $f'$ e $f''$ | não | $O(\varepsilon)$ com derivadas exatas | simples | resolve $f'=0$, não compara $f$ | $f''$ numérica tem erro $\sim\varepsilon^{1/2}$; não há derivadas exatas |
| Raiz de $\tilde f'$ (bisseção/Brent na derivada central) | 1 a 1,84 | 2 por $\tilde f'$ | numérica | sim (o cerco já existe) | $\sim\varepsilon^{2/3}\lvert f\rvert/\lvert f''\rvert$ | simples | aproveita a troca de sinal que a detecção já achou | mais avaliações; a limpeza do §4 descartaria os algarismos extras |
| Derivada simbólica | — | — | exata | — | $O(\varepsilon)$ | alta | elimina o problema | o app não tem CAS: o motor compila e avalia, não deriva |

Uma conclusão vale ser registrada. Achar o zero de $f'$ é intrinsecamente mais preciso que minimizar $f$, porque $f'$ cruza o zero com inclinação $f''$ em vez de tocar o mínimo com inclinação nula. Com a derivada central, o erro em $x$ cairia para algo da ordem de $\varepsilon^{2/3}$ (análise, não medição). Mas o critério da limpeza do §4 compara valores de $f$ e aceitaria de volta qualquer ponto do platô. Para a tela, que mostra até 12 algarismos, a seção áurea seguida da limpeza é suficiente e mais simples.

---

## 4. Limpeza do x: ShortestDecimal

Código: [ShortestDecimal.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/ShortestDecimal.kt), usado em `FunctionAnalyzer.cleanRoot`, `cleanExtremum` e `cleanIntersection`. Testes: [ShortestDecimalTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/analysis/ShortestDecimalTest.kt) e [FunctionAnalyzerTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/analysis/FunctionAnalyzerTest.kt).

```kotlin
fun near(x: Double, maxShift: Double, isAsGood: (Double) -> Boolean): Double {
    if (!x.isFinite()) return x
    val rounded = (1..MAX_DIGITS).asSequence().map { BigDecimal(x).round(MathContext(it, RoundingMode.HALF_EVEN)).toDouble() }
    return (sequenceOf(0.0) + rounded).firstOrNull { abs(it - x) <= maxShift && isAsGood(it) } ?: x
}
```

Os candidatos são testados em ordem: primeiro 0, depois $x$ arredondado a 1, 2, …, 17 algarismos significativos. `BigDecimal(x)` é o valor binário exato do `Double`, então o arredondamento decimal é correto. O 0 vem à parte porque arredondar $-4{,}37\times10^{-11}$ a um algarismo dá $-4\times10^{-11}$, e não 0. Com 17 algarismos, o candidato é o próprio $x$: 17 algarismos significativos identificam qualquer binary64. O predicado sempre aceita o próprio $x$, então o `?: x` só serve aos testes com predicado sempre falso.

**Duas travas.**

- **Deslocamento**: $\lvert c - x\rvert \leq 10^{-6}\cdot\text{largura visível}$ (`MAX_SHIFT_FRACTION`). É um milésimo do passo da grade e fica muito abaixo de um pixel, então o marcador não se move visivelmente.
- **Qualidade**: o candidato tem de ser "solução tão boa quanto". O critério muda com o tipo do ponto:

| Tipo | Critério `isAsGood(c)` | $y$ final |
|---|---|---|
| Raiz | $\lvert f(c)\rvert \leq \lvert f(x)\rvert$ (resíduo não piora) | `0.0` exato |
| Mínimo | $f(c) \leq f(x) + 16\cdot\mathrm{ulp}(f(x))$ | $f(c)$ |
| Máximo | $f(c) \geq f(x) - 16\cdot\mathrm{ulp}(f(x))$ | $f(c)$ |
| Interseção | $\lvert f(c)-g(c)\rvert \leq \lvert f(x)-g(x)\rvert$ | $f(c)$ |

A folga de 16 ulps (`NOISE_ULPS`) só existe para extremos. Ela reconhece que, dentro do platô do §3.4, diferenças de alguns ulps em $f$ são ruído de arredondamento da própria avaliação, e não informação sobre $x$. Raízes simples refinadas a $10^{-12}$ quase nunca ganham com candidatos mais curtos, porque o resíduo $\lvert f\rvert$ cresce linearmente com o deslocamento, e "ficam como estão" (KDoc). O teste `sin`/`cos` em $[2,4]$ exige $\pi$ e $5\pi/4$ a $10^{-13}$. A raiz de uma raiz dupla, por outro lado, tem resíduo quadrático e vai para o decimal curto: `x^2` vira `[0.0, 0.0]` (raiz e mínimo no mesmo $x$, que são dois pontos de tipos diferentes), e o mínimo de `(x-1)^2` vira `1.0`.

**Exemplo trabalhado (máximo de `sin` com largura 3).** Tome $x = 1{,}5707963397128326$ (o valor do `ShortestDecimalTest`), $\text{maxShift} = 3\times10^{-6}$, $f(x) = 1 - 2^{-53}$ e folga $16\cdot2^{-53} \approx 1{,}8\times10^{-15}$:

| Candidato | Deslocamento | Dentro da trava? | $1 - \sin(c)$ | Aceito? |
|---|---|---|---|---|
| 0, 2, 1,6, 1,57, 1,571 | $\geq 2\times10^{-4}$ | não | — | não |
| 1,5708 | $3{,}66\times10^{-6}$ | não | — | não |
| 1,570796 | $3{,}4\times10^{-7}$ | sim | $\approx 5{,}3\times10^{-14}$ | não (passa da folga) |
| **1,5707963** | $4{,}0\times10^{-8}$ | sim | $\approx 3{,}3\times10^{-16}$ | **sim** |

O resultado tem 8 algarismos, coerente com o teste do `FunctionAnalyzer`, que exige no máximo 10 algarismos e $\pi/2$ a $10^{-7}$. As contas de $\sin$ foram feitas em binary64 fora do app. O `sin` do motor pode diferir no último ulp, o que não muda a conclusão.

**Relação com o problema clássico de imprimir floats.** Steele e White (1990), e depois Grisu (Loitsch, 2010) e Ryu (Adams, 2018), resolvem um problema de estrutura parecida: achar o decimal **mais curto** dentro de um intervalo. O intervalo deles é o de arredondamento do `Double` ($\pm$ meio ulp), e o critério é de **identidade**: o decimal tem de voltar ao mesmo `Double`. Aqui o intervalo é o conjunto de $x$ que são **solução tão boa quanto**, intersectado com a trava de deslocamento. Ele é muito mais largo que um ulp: no mínimo de `x^2-4`, contém todo $\lvert x\rvert \lesssim 1{,}5\times10^{-8}$ e, portanto, o 0. Há duas diferenças de algoritmo:

1. O conjunto aceito não é suposto convexo. Por isso o código testa candidatos com um predicado, em vez de calcular limites. O custo é de no máximo 18 avaliações (só os candidatos dentro da trava chamam `isAsGood`).
2. Só os **arredondamentos de $x$** são tentados. Se o conjunto aceito contiver um decimal curto que não é o arredondamento de $x$ (por exemplo, aceito $\subset [1{,}147;\,1{,}21]$ com $x = 1{,}149$: 1,1 é rejeitado, mas 1,2 nunca é tentado), ele não é achado. Os algoritmos de impressão garantem o mais curto do intervalo. Aqui a garantia é mais fraca: "o arredondamento mais curto de $x$ que é aceito".

Depois da limpeza, o cartão ([CriticalPointCard.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/CriticalPointCard.kt)) mostra até 12 algarismos significativos e troca por 0 valores com $\lvert v\rvert < 10^{-12}$ (`PointFormat.ZERO_BELOW`).

---

## 5. Interseções

Código: [IntersectionFinder.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/IntersectionFinder.kt). Testes: [IntersectionFinderTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/analysis/IntersectionFinderTest.kt).

```kotlin
val difference: RealFunction = { x -> f(x) - g(x) }
return rootFinder.find(difference, xMin, xMax, samples)
    .map { CriticalPoint(CriticalPointType.INTERSECTION, it.x, f(it.x)) }
```

As interseções são as raízes de $h = f - g$ e herdam tudo do `RootFinder`: Newton com salvaguarda, descarte de polos, tangência como raiz dupla e teto de 50. O $y$ reportado é $f(x)$, não $h(x)$.

- `x^2` e `x+2` se cruzam em $(-1, 1)$ e $(2, 4)$, a $10^{-12}$. O par `x^2-4` e `x` do `FunctionAnalyzerTest` dá $x = (1\pm\sqrt{17})/2$, com $y = x$.
- `sin` e `cos` em $[-10, 10]$ se cruzam em 6 pontos, $\pi/4 + k\pi$, a $10^{-12}\max(1,\lvert x\rvert)$.
- `x^2` e `2x-1` são tangentes em $(1, 1)$. Sem troca de sinal de $h$, o ponto sai pelo caminho de raiz dupla.
- `1/x` e `0` não se cruzam: o polo de $h$ cai no filtro de falsa raiz.
- `sin` e `sin` (funções iguais) não dão nenhuma interseção. $h \equiv 0$ na grade, e `isIdenticallyZero` devolve lista vazia. Antes dessa regra, eram 50 "interseções" (desvio registrado na [spec 10](../../.kiro/specs/10-motor-graficos/design.md) e na [ordem de execução](../../.kiro/specs/ordem-de-execucao.md), linha 10).

O `FunctionAnalyzer` percorre cada par $(i, j)$ com $i < j$ das funções visíveis. Com o limite de 6 funções (`GraphUiState.MAX_FUNCTIONS`), são até 15 pares. A interseção é limpa pelo critério do resíduo $\lvert f-g\rvert$ e leva os dois ids em `functionIds`.

---

## 6. Limites, custo e agendamento

### 6.1 Teto de 50 e truncamento

Cada buscador devolve no máximo 50 resultados, os mais à esquerda, porque a lista é ordenada antes do `take`. No `FunctionAnalyzer`:

```kotlin
if (roots.size >= MAX_POINTS_PER_FUNCTION || extrema.size >= MAX_POINTS_PER_FUNCTION) truncated += id
val all = (roots.map { cleanRoot(it, f, maxShift) } + extrema.map { cleanExtremum(it, f, maxShift) })
    .map { it.copy(functionIds = setOf(id)) }
    .sortedBy { it.x }
if (all.size > MAX_POINTS_PER_FUNCTION) truncated += id
all.take(MAX_POINTS_PER_FUNCTION)
```

- **Corretude do corte**: os 50 pontos mais à esquerda da união (raízes e extremos) estão sempre entre os 50 mais à esquerda de cada tipo. Cortar cada buscador em 50 antes de juntar não perde nenhum deles.
- **Marca conservadora**: um buscador que devolve exatamente 50 marca a função como truncada, mesmo que existam exatamente 50 pontos. Para o buscador, "50" e "mais de 50" são indistinguíveis. A UI então mostra o aviso "Muitos pontos; aproxime para ver todos" (R1.6).
- **Interseções**: um par que chega a 50 marca as duas funções. A lista de interseções não tem teto global além de 50 por par.
- **Exemplos**: a spec cita `sin(1/x)` (R1.6). O teste do analisador usa `sin(10*x)` em $[-10, 10]$, que tem cerca de 64 raízes e outros tantos extremos: os primeiros 50 começam em $x < -9{,}5$, e a função sai marcada. Em `sin(1/x)` há também um limite de amostragem: perto de 0 as oscilações ficam mais curtas que o passo da grade, e nenhum método baseado em amostras as resolve (é aliasing). A marca de truncamento e a sugestão de aproximar são a resposta honesta.

### 6.2 Ordenação e deduplicação

Os candidatos de raiz vêm de três caminhos que podem achar o mesmo ponto. Eles são ordenados e juntados quando a distância a seu vizinho é $\leq 10^{-9}\max(1,\lvert x\rvert)$ (`DUPLICATE_TOLERANCE`). Os extremos não precisam disso: a regra assimétrica do §3.1 já evita a duplicata. Por função, raízes e extremos são entregues juntos e ordenados por $x$. Uma raiz dupla e o extremo no mesmo $x$ continuam como dois pontos, porque têm tipos diferentes.

### 6.3 Custo em avaliações de $f$

As contagens abaixo vêm do código (não de medições de tempo), para uma largura visível $W$ e `SAMPLES = 1000`:

| Etapa | Avaliações |
|---|---|
| Grade do `RootFinder` | 1001 |
| Grade do `ExtremaFinder` (outra `SampleGrid`, mesmos pontos) | 1001 |
| Derivada nos pontos da grade | $2\times1001 = 2002$ |
| Por raiz com troca de sinal | 1 (sinal em $a$) + 3–4 por iteração + 1 (filtro) + 1 (resultado) |
| Por candidato a raiz dupla | $\approx 2 + 42$ (seção áurea, $W = 20$) + 1 (filtro) |
| Por extremo | $\approx 2 + 40$ (seção áurea, $W = 20$) + 1 + 2 (continuidade) |
| Limpeza (`ShortestDecimal`) | 1–2 para o resíduo, até 18 candidatos, + 1 para o $y$ |
| Por par de funções | grade de $h$: 1001 avaliações de $h$ = 2002 de $f$ e $g$, mais o refinamento de cada interseção |

A base por função fica perto de 4000 avaliações, e por par perto de 2000. No pior caso de 6 funções: $6\times4004 + 15\times2002 \approx 54\,000$ avaliações antes de qualquer refinamento. Há duas economias possíveis que o código não faz: a grade é calculada duas vezes por função (`RootFinder` e `ExtremaFinder`), e o Newton recalcula $f$ no candidato aceito (§2.2).

### 6.4 Quando a análise roda: 300 ms parado e resultado obsoleto descartado

Código: [GraphAnalysis.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphAnalysis.kt). Testes: [GraphViewModelAnalysisTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphViewModelAnalysisTest.kt).

```kotlin
combine(requests, isEnabled) { request, isEnabled -> request.takeIf { isEnabled } }
    .collectLatest { request ->
        delay(ANALYSIS_DELAY_MILLIS)                       // 300 ms
        val previousWidth = _result.value?.request?.viewport?.width ?: 0.0
        val analyzed = request?.takeIf { it.inputs.isNotEmpty() }?.let { analyze(it) }   // withContext(DEFAULT)
        _result.value = analyzed
        _selected.value = _selected.value?.let { point -> analyzed?.let { follow(point, it, previousWidth) } }
    }
```

O pedido (`AnalysisRequest`) combina as funções desenhadas, o viewport (com `distinctUntilChanged`) e o modo de ângulo. Durante um gesto de pinça ou arraste chegam dezenas de viewports por segundo. A cada emissão, `collectLatest` **cancela** o bloco anterior e começa outro. Por isso:

- **Espera de 300 ms**: se o bloco anterior estava no `delay`, o cancelamento é imediato. Só um viewport que fica parado 300 ms chega ao `analyze`. O teste com 10 quadros a cada 100 ms verifica que nenhuma análise nova roda durante o gesto, e que roda exatamente uma, com o viewport final, 300 ms após o último quadro. Com ~54 000 avaliações por análise no pior caso, analisar a cada quadro seria inviável (decisão D3 da spec 12).
- **Descarte do obsoleto**: se o bloco anterior já estava no `withContext(defaultDispatcher)`, o `withContext` lança `CancellationException` ao terminar, e o resultado nunca é atribuído a `_result`. O teste "older request never runs" usa um dispatcher de teste em que a análise antiga fica pendente e confirma que ela nunca é executada.
- **Cancelamento cooperativo**: o `FunctionAnalyzer` é código puro e síncrono, mas `analyze` recebe `checkCancelled`, que ele chama antes de cada buscador (raízes e extremos de cada função, interseções de cada par). O `GraphAnalysis` passa `ensureActive`. Uma análise que ficou obsoleta para no próximo buscador, em vez de rodar até o fim e só então ser descartada, como acontecia até o PR #20. O domínio continua sem depender de corrotinas: quem decide o que é "cancelado" é quem chama.
- A spec de design previa `debounce(300).mapLatest`. A implementação usa `collectLatest` + `delay`, que tem o mesmo efeito sem a API `FlowPreview` (registrado na ordem de execução, linha 12).

```mermaid
sequenceDiagram
    participant G as Gesto
    participant C as collectLatest
    participant D as Dispatcher DEFAULT
    G->>C: viewport v1
    C->>C: delay(300)
    G->>C: viewport v2 (antes de 300 ms)
    C--xC: cancela a espera de v1
    C->>C: delay(300)
    C->>D: analyze(v2)
    G->>C: viewport v3 (durante a análise)
    C--xD: cancela; o resultado de v2 é descartado
    C->>C: delay(300)
    C->>D: analyze(v3)
    D-->>C: FunctionAnalysis
    C->>C: _result = v3; o cartão acompanha o ponto
```

Quando a análise fica pronta, ela só é mostrada se ainda vale para as funções e o modo de ângulo atuais (`GraphAnalysis.toUi`). Uma função editada perde os marcadores na hora, sem esperar a próxima análise. O viewport pode ter andado, porque os pontos estão em coordenadas do mundo.

---

## 7. Estabilidade da seleção entre reanálises

Quando o gráfico anda, a grade se desloca junto: $x_i = x_\text{min} + i\cdot\text{passo}$. A seção áurea começa de outro intervalo, termina em outro ponto do platô (§3.4) e a limpeza (§4) escolhe outro representante. Os últimos algarismos mudam. No teste do ViewModel, o máximo de `sin(x)+x/3` passa de $x = 8{,}1938186$ para $8{,}1938185$ com o gráfico deslocado 0,37 para a direita.

**Por que os dois valores são legítimos.** O máximo verdadeiro está em $\cos x = -1/3$ com $\sin x > 0$: $x^* = \arccos(-1/3) + 2\pi \approx 8{,}1938185434$, com $f(x^*) \approx 3{,}674$ e $\lvert f''\rvert = \sin x^* = \sqrt{8/9} \approx 0{,}943$. A folga de 16 ulps de 3,674 é $\approx 7{,}1\times10^{-15}$, e a meia-largura do conjunto aceito é

$$h \approx \sqrt{\frac{2\cdot 7{,}1\times10^{-15}}{0{,}943}} \approx 1{,}2\times10^{-7}.$$

$8{,}1938185$ está a $4{,}3\times10^{-8}$ de $x^*$, e $8{,}1938186$ a $5{,}7\times10^{-8}$. Os dois estão dentro, e qual deles sai depende de o $x$ da seção áurea cair acima ou abaixo de $8{,}19381855$. Com 7 algarismos, $8{,}193819$ fica a $4{,}6\times10^{-7}$ e é rejeitado. As contas são em binary64, fora do app.

Se o cartão comparasse o ponto selecionado por igualdade, ele fecharia a cada deslocamento. O `GraphAnalysis` troca a seleção pelo **mesmo ponto recalculado** ([AnalysisUi.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/state/AnalysisUi.kt)):

```kotlin
fun pointMatching(point: CriticalPointUi, tolerance: Double): CriticalPointUi? = allPoints.firstOrNull { it == point } ?: allPoints
    .filter { it.type == point.type && it.colorIndexes == point.colorIndexes && abs(it.x - point.x) <= tolerance }
    .minByOrNull { abs(it.x - point.x) }
```

A busca tenta primeiro a igualdade. Se não houver, pega o ponto mais próximo do mesmo tipo e das mesmas funções a até `tolerance`, que é $10^{-4}\cdot\max(\text{largura anterior}, \text{largura nova})$ (`SELECTION_MATCH_FRACTION`). Usar a maior das duas larguras cobre o caso de zoom forte: a largura antiga é a que mede o erro do ponto antigo. Por que $10^{-4}$:

- É um décimo do passo da grade ($W/1000$). Dois pontos distintos do mesmo tipo e da mesma função raramente ficam tão perto, porque extremos do mesmo tipo vêm de intervalos de grade diferentes.
- Num canvas de ~1000 px, é cerca de 0,1 pixel. O usuário não distingue os dois pontos.
- É muitas ordens de grandeza maior que a deriva real ($\sim10^{-7}$ no exemplo, contra $2\times10^{-3}$ de tolerância com $W = 20$).

Se o ponto deixou de existir (saiu da tela, ou a função mudou), a seleção vira `null` e o cartão fecha. O [AnalysisUiTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/presentation/state/AnalysisUiTest.kt) cobre quatro casos: igualdade, recálculo com deslocamento de $10^{-8}$, tipo diferente ou longe demais (nenhum resultado) e interseção que exige o mesmo par de funções.

**Marcadores e toque.** [CriticalPointMarkers.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/component/CriticalPointMarkers.kt) desenha cada ponto com a cor da função e uma **forma por tipo**: círculo para raiz, triângulo para cima para máximo, triângulo para baixo para mínimo, losango para interseção (preenchido com a cor da primeira função e contornado com a da segunda). A cor não é a única pista (decisão D4). O toque é resolvido por `tappedPoint`: o marcador visível mais próximo a até `hitRadiusPx`, que o `PlotCanvas` define como 24 dp (alvo de 48 dp de diâmetro). Os marcadores entram com uma animação de escala de 250 ms, que respeita a escala de animação do sistema.

---

## 8. Tabela de valores

Código: [ValueTableBuilder.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/analysis/ValueTableBuilder.kt), [ValueTable.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/domain/model/ValueTable.kt), [GraphValueTable.kt](../../app/src/main/java/com/br/persistentcalculator/feature/graph/presentation/viewmodel/GraphValueTable.kt). Testes: [ValueTableBuilderTest.kt](../../app/src/test/java/com/br/persistentcalculator/feature/graph/domain/analysis/ValueTableBuilderTest.kt).

```kotlin
val xs = generateSequence(0) { it + 1 }
    .map { k -> start + step * BigDecimal(k) }
    .takeWhile { it <= end }
    .take(MAX_ROWS + 1)
    .toList()
val rows = xs.take(MAX_ROWS).map { x -> ValueTableRow(x, reals.map { f -> f(x.toDouble()) }) }
return ValueTable(functionIds = visible.map { it.id }, rows = rows, isTruncated = xs.size > MAX_ROWS)
```

**Por que `BigDecimal` e por que $\text{início} + k\cdot\text{passo}$.** 0,1 não tem representação binária finita. Em binary64, `0.1` vale $0{,}1000000000000000055\ldots$, e os erros aparecem nos algarismos que a tabela mostraria:

| Forma de gerar o 14º $x$ (início $-1$, passo $0{,}1$) | Resultado em binary64 |
|---|---|
| `-1 + 13 * 0.1` | `0.30000000000000004` |
| somar `0.1` treze vezes a partir de `-1` | `0.2999999999999999` |
| `BigDecimal("-1") + BigDecimal("0.1") * 13` | `0.3` (exato) |

(As duas primeiras linhas são contas em binary64. A terceira é o que o código faz.) Somar o passo repetidamente acumula até $k$ arredondamentos: o erro cresce com $O(k\,\varepsilon\max\lvert x\rvert)$ no pior caso. A forma $\text{início} + k\cdot\text{passo}$ tem no máximo dois arredondamentos em `Double`. Em `BigDecimal`, sem `MathContext`, soma e produto são **exatos**: o $x$ mostrado é o decimal exato pedido. A função é avaliada no `Double` mais próximo desse decimal (`x.toDouble()`), o mesmo que se obteria digitando o número. O `ValueTableBuilderTest` confere que a linha 13 é `0.3` e que há 21 linhas de $-1$ a $1$.

Os campos também evitam o `Double` na entrada. O início e o fim vêm dos **rótulos** das marcas do eixo (`BigDecimal(ticks.first().label)`), e o passo vem de `BigDecimal.valueOf(xAxis.step)`, que passa por `Double.toString` e dá `0.1`, e não o binário exato $0{,}1000000000000000055\ldots$

**Regras.**

- Uma coluna por função **visível**, na ordem da lista. A spec previa "função selecionada ou todas", mas a tela não tem seleção de função (desvio registrado).
- De `início` até `fim` **inclusive**. O fim é a maior marca visível no momento em que a tabela abriu e não muda ao editar os campos. Fim antes do início dá tabela vazia.
- No máximo 200 linhas (`MAX_ROWS`). O construtor gera uma 201ª só para saber se truncou, e exatamente 200 linhas não é truncamento (teste de 1 a 200 com passo 1). O teste com passo 0,001 de 0 a 10 para em `0.199` e marca truncado.
- `NaN` (fora do domínio, como `sqrt(-1)`) e valores infinitos aparecem como **indefinido**: `plotValueText` devolve `null` para não finitos, e a folha mostra o texto `graph_trace_undefined`. Os valores finitos saem com 6 algarismos significativos.
- **Validação**: os campos aceitam `,` ou `.` e `-` ou `−`. Texto vazio ou inválido no início dá `INVALID_START`. Passo inválido, zero ou negativo dá `INVALID_STEP`. Com erro, a tabela fica vazia e a mensagem aparece. O `ValueTableBuilder` também tem `require(step.signum() > 0)`, como defesa em profundidade: o teste confirma `IllegalArgumentException` para passo 0 e $-0{,}5$.
- O modo de ângulo vale também na tabela: `sin(90)` em graus dá 1.

---

## 9. Divergências e pontos em aberto

**Código diferente da spec** (todos conferidos no código; os quatro primeiros já estão registrados na spec ou na ordem de execução):

1. A [spec 12, design](../../.kiro/specs/12-analise-funcoes/design.md) prevê `debounce(300).mapLatest`. O código usa `collectLatest` + `delay` (§6.4).
2. O design de `ValueTableBuilder.build(functions, start, step, angleMode)` não tem `end` e fala em "k < 200". O código recebe `end` e gera até 201 linhas para detectar o truncamento.
3. O design liga `IntersectionFinder()` sem argumentos. O código recebe um `RootFinder`.
4. A R2.1 fala em "função selecionada (ou todas)". O código usa todas as visíveis.
5. O pseudocódigo do Newton na [spec 10](../../.kiro/specs/10-motor-graficos/design.md) atualiza o cerco **depois** de calcular o candidato. O código atualiza **antes**, então o candidato de Newton é testado contra o cerco já encolhido. O efeito é equivalente ou mais estrito.

**Comentários do código que não batiam exatamente** (corrigidos no PR #20, junto com o código do item 7):

6. O KDoc de `ShortestDecimal` dizia que $f(x) = x^2 - 4$ é exatamente $-4$ para $\lvert x\rvert < 3\times10^{-8}$. Em binary64, com `x*x - 4` (ou `pow` corretamente arredondado), o limite é $\approx 1{,}49\times10^{-8}$ (§3.4). O KDoc agora diz 1,49e-8.
7. O KDoc de `GoldenSectionSearch` dizia que o lado indefinido era descartado. Isso valia com `NaN` em `c`, mas com `NaN` em `d` o código descartava a esquerda (§3.2). Na prática o `ExtremaFinder` só refina intervalos com derivada finita nas duas pontas, o que torna o caso raro. O código foi corrigido (`keepsLeft`, §3.2).
8. O KDoc de `RootFinder.refine` dizia "converge sempre (ao menos linearmente)". A redução geométrica do cerco só é garantida nos passos de bisseção. O término é garantido pelo teto de 100 iterações (§2.2). O KDoc agora diz isso.
9. O KDoc de `ShortestDecimal` dizia "errado do 8º algarismo em diante" para $1{,}57079633971$. O primeiro algarismo errado é a 8ª casa decimal, que é o 9º algarismo significativo. O KDoc agora diz "8ª casa decimal".

**Lacunas de teste ou de exemplo:**

10. Até o PR #20 não havia `GoldenSectionSearchTest`; a seção áurea só era coberta indiretamente pelo `ExtremaFinderTest` e pelos testes de raiz dupla do `RootFinderTest`. Agora há 5 casos diretos: parábola, mínimo na borda, mínimo longe de 0 e `NaN` de cada lado.
11. `sin(1/x)` aparece só como exemplo na R1.6. Os testes de truncamento usam `sin(10*x)` no analisador e `sin(x)` em $[-200, 200]$ com 4000 intervalos nos buscadores.
12. Nenhum número de tempo de análise foi medido para este documento. A ordem de execução registra só o tempo da amostragem do desenho (~0,6 ms para 1080 px), que é outro caminho de código.

---

## 10. Referências

- Brent, R. P. *Algorithms for Minimization without Derivatives*. Englewood Cliffs: Prentice-Hall, 1973. (Cap. 4: zero de função com cerco; cap. 5: minimização com interpolação parabólica e seção áurea.)
- Dekker, T. J. "Finding a zero by means of successive linear interpolation". In: Dejon, B.; Henrici, P. (eds.). *Constructive Aspects of the Fundamental Theorem of Algebra*. London: Wiley-Interscience, 1969.
- Ridders, C. J. F. "A new algorithm for computing a single root of a real continuous function". *IEEE Transactions on Circuits and Systems*, 26(11), 1979.
- Kiefer, J. "Sequential minimax search for a maximum". *Proceedings of the American Mathematical Society*, 4(3), 1953.
- Press, W. H.; Teukolsky, S. A.; Vetterling, W. T.; Flannery, B. P. *Numerical Recipes: The Art of Scientific Computing*. 3. ed. Cambridge University Press, 2007. (§5.7 derivadas numéricas; cap. 9 raízes: bisseção, regula falsi, Ridders, Brent, `rtsafe`; §10.1–10.3 seção áurea, Brent e o limite $\sqrt\varepsilon$.)
- Burden, R. L.; Faires, J. D. *Numerical Analysis*. Boston: Brooks/Cole (várias edições). (Cap. 2: bisseção, Newton, secante, regula falsi, ordem de convergência e raízes múltiplas.)
- Goldberg, D. "What Every Computer Scientist Should Know About Floating-Point Arithmetic". *ACM Computing Surveys*, 23(1), 1991.
- Steele, G. L.; White, J. L. "How to Print Floating-Point Numbers Accurately". *Proceedings of the ACM SIGPLAN 1990 Conference on Programming Language Design and Implementation (PLDI)*, 1990.
- Loitsch, F. "Printing Floating-Point Numbers Quickly and Accurately with Integers" (Grisu). *PLDI*, 2010.
- Adams, U. "Ryū: Fast Float-to-String Conversion". *PLDI*, 2018.
- Moore, R. E.; Kearfott, R. B.; Cloud, M. J. *Introduction to Interval Analysis*. Philadelphia: SIAM, 2009. (Newton intervalar e certificação de raízes.)

## Veja também

- [Expressões numéricas](01-expressoes-numericas.md)
- [Plano cartesiano e zoom](02-plano-cartesiano-e-zoom.md)
- [Desenho dos gráficos](03-desenho-dos-graficos.md)
- [README](../../../README.md)
