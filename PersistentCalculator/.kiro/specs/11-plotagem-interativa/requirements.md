# 11 — Plotagem interativa — Requisitos

## Introdução

Tela de gráficos de funções, **animada e interativa**, sobre o motor da spec 10: várias funções ao mesmo tempo, desenho animado do traçado, arrastar, pinça, toque duplo, cursor de leitura e enquadrar. Desenho com `Canvas` do Compose, sem biblioteca externa. A análise visual (raízes, extremos, interseções, tabela) e a persistência das funções vêm na spec 12.

## Requisitos

### R1 — Funções
1. O usuário SHALL poder adicionar até **6** funções `f(x)`, cada uma num campo de texto com cor própria (ponto colorido + rótulo `f₁ … f₆`), alternar visibilidade e remover.
2. O campo SHALL aceitar o teclado do sistema e oferecer atalhos (chips) para `x`, `^`, `(`, `)`, `π`, `e`, `sin(`, `cos(`, `tan(`, `√(`, `ln(`, `abs(`.
3. A validação SHALL acontecer enquanto digita (com espera de 300 ms): erro mostra a mensagem do motor abaixo do campo (`ExpressionErrorMessages`) e a curva anterior some; expressão válida substitui a curva.
4. As cores SHALL vir de uma paleta de 6 cores do design system (`PlotPalette`), distinguíveis por daltônicos e com contraste nos temas claro e escuro; a cor nunca é a única pista (rótulo `fₙ` também aparece junto da curva no cursor de leitura).
5. O gráfico SHALL ter seu próprio modo de ângulo, padrão **RAD**, com alternância na barra.

### R2 — Desenho
1. O `Canvas` SHALL desenhar: grade leve nas marcas, eixos x e y (quando visíveis; senão rótulos presos à borda), rótulos das marcas (`AxisTicks` + `TextMeasurer`) e as curvas de todas as funções visíveis.
2. A amostragem SHALL rodar fora da main (o `GraphViewModel` chama `FunctionSampler` direto no dispatcher `named(DispatcherNames.DEFAULT)`, uma `async` por função visível), com `conflate`/`mapLatest` para nunca enfileirar trabalho obsoleto. Sem UseCase: só o gráfico amostra.
3. Descontinuidades SHALL aparecer como quebras, sem linha vertical (spec 10).

### R3 — Animação
1. Função nova ou alterada SHALL ser **traçada da esquerda para a direita** em 800 ms (revelação progressiva do caminho), com *easing* suave.
2. **Enquadrar**, **toque duplo** e os botões de zoom SHALL animar o viewport (300 ms) em vez de saltar.
3. Arrastar SHALL ter inércia (*fling* com decaimento) ao soltar com velocidade.
4. Com a escala de animação do sistema em 0 ("Remover animações"), tudo SHALL aparecer no estado final sem animar.

### R4 — Interação
1. **Arrastar** (um dedo) SHALL mover o viewport; **pinça** SHALL aplicar zoom ancorado no centroide dos dedos; ambos acompanham o dedo sem atraso perceptível (o viewport muda no mesmo quadro; a nova amostragem chega logo depois).
2. **Toque duplo** SHALL aproximar ×2 no ponto tocado.
3. **Pressionar e arrastar** SHALL mostrar o **cursor de leitura**: linha vertical no `x` do dedo, um ponto em cada curva visível e uma etiqueta com `x` e `fₙ(x)` de cada função (valores formatados; `indefinido` quando `NaN`).
4. Botões flutuantes SHALL oferecer **+**, **−** e **Enquadrar** (volta ao viewport padrão com proporção quadrada).

### R5 — Estado e navegação
1. O botão de gráficos da calculadora SHALL abrir `GraphRoute` (remove o lambda vazio da spec 03).
2. A tela SHALL seguir MVVM + MVI: `GraphUiState` (`Ready`), `GraphUiEvent` em famílias (`FunctionEvent`, `ViewportEvent`, `TraceEvent`, `ModeEvent`), `GraphUiEffect` (`AnimateViewportTo`, `ShowMessage`).
3. Funções (texto, visibilidade, cor) e o viewport SHALL sobreviver à rotação e à morte do processo (`SavedStateHandle`).

### R6 — Acessibilidade
1. O gráfico SHALL ter descrição resumida ("Gráfico com 2 funções: f₁ = sin(x), f₂ = x². x de −10 a 10, y de −6 a 6").
2. SHALL oferecer **ações de acessibilidade personalizadas**: aproximar, afastar, mover para esquerda/direita/cima/baixo, enquadrar.
3. Os botões e campos SHALL ter `testTag`, rótulos e alvo ≥ 48 dp; a etiqueta do cursor de leitura SHALL ser anunciada (`liveRegion`).

### R7 — Desempenho
1. Com 3 funções (`sin(x)`, `x^2`, `tan(x)`), arrastar e pinçar SHALL manter a fluidez no emulador de referência (sem engasgos visíveis; verificar com o *Profile GPU Rendering* ou o Perfetto se houver dúvida). Resultado registrado no PR (marco M4).
