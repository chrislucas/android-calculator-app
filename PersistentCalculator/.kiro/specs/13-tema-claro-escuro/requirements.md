# 13 — Tema claro e escuro — Requisitos

## Introdução

Hoje o app só tem cara escura: 21 arquivos de tela usam cores fixas (`CalculatorBackground`, `ButtonBackground`, `CalculatorPurple`, `CalculatorBeige`, `CalculatorRed`, `Color.White`), e o `PersistentCalculatorTheme` (cor dinâmica + tema do sistema) não chega a nenhuma tela. Esta spec cria um **tema claro** e um **tema escuro** de verdade, com um botão na barra da calculadora para alternar, e grava a escolha num **booleano no DataStore** do app.

A troca usa o efeito de **revelação circular** estudado em `android-interviews/switch-dark-and-light-theme-android` (`CircularRevealThemeWrapper`): o tema novo aparece dentro de um círculo que nasce no botão tocado e cresce até cobrir a tela inteira, de escuro para claro e de claro para escuro.

Decisões do autor (2026-12-06): sem escolha gravada, o app **segue o tema do sistema**; o botão fica na **barra da calculadora** e o círculo **nasce nele**; a spec roda **antes da 12**, para a análise de funções já nascer com os tokens de tema.

## Requisitos

### R1 — Tokens de cor e paletas
1. O design system SHALL expor as cores do app por **papel** (fundo, superfície das teclas, superfície das teclas de função, conteúdo, conteúdo atenuado, destaque, conteúdo sobre o destaque, destaque secundário, erro e conteúdo sobre o erro, contorno), num `CalculatorColors` imutável lido por `CompositionLocal`, com uma paleta **escura** e uma **clara**.
2. A paleta escura SHALL reproduzir a aparência atual (fundo preto, teclas `#262626`, roxo `#BB86FC`, bege `#D4B99D`, vermelho `#F44336`, texto branco): ninguém deve notar diferença no tema escuro.
3. A paleta clara SHALL ser desenhada para o fundo claro, com a mesma identidade (roxo e bege escurecidos para contraste), e **contraste** verificado em teste: texto normal ≥ 4,5:1 sobre fundo e superfícies; texto grande (rótulos das teclas), ícones e contornos ≥ 3:1 (WCAG 2.1 AA), nas duas paletas.
4. O `MaterialTheme.colorScheme` SHALL ser montado a partir dos mesmos tokens (fundo, superfície, conteúdo, primária, erro), para os componentes do Material 3 (campos, chips, Snackbar, menus, diálogos) seguirem o tema sem cor manual.
5. A **cor dinâmica** (Material You) SHALL ser removida: a identidade preto/roxo/bege é a marca do app.
6. **Nenhuma** tela SHALL usar cor fixa: as constantes antigas saem do design system e `Color.White`/`Color(0x…)` não aparecem fora de `core.designsystem` (exceto `PlotPalette`, que já escolhe a variante pela luminância do fundo).
7. Todas as telas existentes (calculadora, painel científico, fita, faixa de continuação, histórico, detalhe, cadeia, gráficos) SHALL funcionar e ficar legíveis nos dois temas.

### R2 — Persistência
1. A escolha SHALL ser gravada como **um booleano** (`true` = escuro) no DataStore único do app (`core.datastore`, arquivo `calculator_settings`), chave `theme_is_dark` (prefixo por feature, como `calculator_` e `graph_`).
2. **Sem chave gravada** o app SHALL seguir o tema do sistema (`isSystemInDarkTheme()`), e acompanhar mudanças do sistema enquanto não houver escolha.
3. Depois do primeiro toque no botão, o valor gravado SHALL valer, independente do sistema, e sobreviver a fechar o app, à morte do processo e à rotação.
4. Falha de leitura SHALL cair no tema do sistema e registrar no log, sem travar o app; falha de gravação SHALL manter o tema escolhido na sessão.

### R3 — Alternância
1. A barra da calculadora SHALL ter um botão de tema (ícone de **lua** no tema claro, de **sol** no escuro), ao lado de histórico e gráficos.
2. Tocar SHALL trocar para o tema oposto ao que está **visível** (inclusive quando ele vem do sistema) e gravar a escolha.
3. O tema SHALL valer para o app inteiro (todas as telas e destinos), não só para a calculadora.

### R4 — Transição com revelação circular
1. Ao trocar, o tema novo SHALL aparecer dentro de um **círculo que nasce no centro do botão** e cresce até cobrir a tela inteira, inclusive a área atrás das barras do sistema (edge-to-edge); fora do círculo continua o tema antigo.
2. O raio final SHALL ser exatamente a distância do centro até o canto mais distante, para o círculo terminar de cobrir a tela no fim da animação (sem tempo "parado").
3. A animação SHALL durar **500 ms**.
4. Um novo toque durante a animação SHALL ser ignorado, e girar a tela durante a animação SHALL terminar no tema novo sem travar.
5. Com a escala de animação do sistema em 0 ("Remover animações"), a troca SHALL ser instantânea.
6. A transição SHALL ser fluida: sem engasgos visíveis no emulador de referência (marco M5).

### R5 — Integração com o sistema
1. Os ícones da barra de status e de navegação SHALL acompanhar o tema do **app** (claros no escuro, escuros no claro), e não o do sistema.
2. A abertura do app SHALL acontecer sem mostrar conteúdo no tema errado: enquanto a preferência não é lida, nada é desenhado sobre o fundo da janela, que segue o tema do sistema (`values` e `values-night`).

### R6 — Acessibilidade
1. O botão SHALL ser um **alternador** acessível: papel de chave, estado falado ("Tema escuro, ativado"/"Dark theme, on"), rótulo de ação, `testTag`, alvo ≥ 48 dp, strings en e pt-BR.
2. A troca de tema SHALL ser anunciada pelo estado do alternador; a animação não pode roubar o foco do leitor de tela.
