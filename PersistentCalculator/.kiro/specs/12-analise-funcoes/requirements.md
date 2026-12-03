# 12 — Análise de funções — Requisitos

## Introdução

Completa a "análise de gráficos de funções": o gráfico da spec 11 passa a **mostrar e explicar** pontos notáveis (raízes, máximos, mínimos e interseções entre funções), oferece uma **tabela de valores** e **persiste** as funções e o enquadramento entre aberturas do app, em linha com a proposta de calculadora persistente. Usa os algoritmos da spec 10.

## Requisitos

### R1 — Pontos notáveis
1. Uma alternância **Analisar** na barra SHALL ligar/desligar a análise. Ligada, o app SHALL calcular, para o intervalo `x` visível: raízes e extremos de cada função visível e interseções de cada par de funções visíveis.
2. O cálculo SHALL rodar fora da main (`FunctionAnalyzer`, classe de domínio da feature, chamada pelo `GraphViewModel` no dispatcher `named(DispatcherNames.DEFAULT)`; sem UseCase) e só depois que o viewport parar de mudar por 300 ms (não durante o gesto); resultado obsoleto SHALL ser descartado.
3. Os pontos SHALL ser desenhados sobre as curvas com **forma** por tipo (círculo = raiz, triângulo para cima = máximo, triângulo para baixo = mínimo, losango = interseção) além da cor da função, aparecendo com animação de escala (sem animação com a escala do sistema em 0).
4. Tocar num ponto (alvo ≥ 48 dp em volta) SHALL abrir um cartão com tipo, função(ões), `x` e `y` formatados (12 dígitos significativos) e a ação **Copiar**.
5. Uma **lista de pontos** (painel) SHALL apresentar os mesmos pontos em texto, agrupados por função; tocar num item SHALL centralizar o viewport nele com animação. A lista é também a alternativa acessível aos marcadores.
6. Com mais de 50 pontos por função (ex.: `sin(1/x)`), SHALL mostrar os 50 primeiros e o aviso "Muitos pontos; aproxime para ver todos".

### R2 — Tabela de valores
1. Para a função selecionada (ou todas as visíveis, uma coluna por função), SHALL existir uma tabela `x | f₁(x) | f₂(x) …` com início e passo editáveis (padrão: início no menor tick visível, passo = passo dos ticks).
2. A tabela SHALL ter no máximo 200 linhas, valores formatados e `indefinido` para `NaN`; validação de início/passo com mensagem (passo > 0).

### R3 — Persistência
1. As funções (texto, cor, visibilidade, ordem) SHALL ser gravadas num banco Room **da própria feature** (`graph.db`, tabela `graph_functions`), com escrita adiada 500 ms após a última mudança.
2. O último viewport, o modo de ângulo do gráfico e a alternância **Analisar** SHALL ser gravados no DataStore único (`core.datastore`).
3. Ao abrir a tela, SHALL restaurar funções e preferências do armazenamento (o `SavedStateHandle` da spec 11 continua cobrindo a morte do processo e tem prioridade quando presente).
4. Uma ação **Limpar gráficos** (menu) SHALL apagar as funções gravadas, com confirmação.
