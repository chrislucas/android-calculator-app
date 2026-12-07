# 13 — Tema claro e escuro — Tarefas

- [x] 1. Geometria do reveal (TDD): `RevealGeometryTest` com os casos da referência, depois `calculateRevealRadius` e `resolveRevealOrigin` em `core.designsystem.reveal` (R4.2).
- [x] 2. Tokens (TDD): `CalculatorColorsContrastTest`, depois `CalculatorColors`, `CalculatorPalettes` (escura = hex atuais, clara da tabela do design), `LocalCalculatorColors`, `CalculatorTheme.colors` e `PersistentCalculatorTheme(darkTheme)` com o `colorScheme` derivado e **sem** cor dinâmica. `Color.kt` continua por enquanto (as telas ainda usam as constantes) (R1.1–R1.5).
- [x] 3. Migrar a feature da calculadora (teclado básico e científico, visor, barra, fita, faixa de continuação, tela) para `CalculatorTheme.colors`; previews com `@PreviewLightDark` (R1.6, R1.7).
- [x] 4. Migrar histórico, detalhe e cadeia (inclui os `SECONDARY_TEXT` e o fundo vermelho de excluir com `onError`); previews nos dois temas (R1.6, R1.7).
- [x] 5. Migrar gráficos (fundo, `AxisStyle` com `gridLine`/`axisLine`/`contentMuted`, `PlotPalette.colorsFor(colors.background)`, chips, campos, controles de zoom, etiqueta do cursor com `overlaySurface`); previews nos dois temas. Apagar `Color.kt`; a busca de R1.6 volta vazia (R1.6, R1.7).
- [x] 6. `values/themes.xml` e `values-night/themes.xml` com pai e `windowBackground` por tema (R5.2).
- [x] 7. `feature.theme` dados: `ThemePreferencesRepository`, `DataStoreThemePreferencesRepository` (chave `theme_is_dark`, `IOException` → `null` + log), `themeModule` em `AppModules`, `KoinModulesVerificationTest` verde, `DataStoreThemePreferencesRepositoryTest` (R2.1, R2.4).
- [x] 8. `ThemeViewModel` (TDD): `ThemeUiState`, `ThemeUiEvent.Toggled`, troca otimista com `sessionOverride` no `SavedStateHandle`, falha de gravação mantém o tema; `ThemeViewModelTest` (R2.2–R2.4, R3.2).
- [x] 9. `CircularThemeReveal` + `CircularThemeRevealHost` (foto do tema antigo, recorte fora do círculo, 500 ms, toque ignorado durante a animação, falha na foto troca sem animação, semântica `ThemeRevealRunning`/`ThemeRevealRadiusFraction`); `CircularThemeRevealRobolectricTest`, incluindo escala 0 (R4.1–R4.5).
- [x] 10. `AppTheme` + `SystemBarsAppearanceEffect` na raiz (`MainActivity`): `Loading` sem conteúdo, `null` segue o sistema, ícones das barras pelo tema do app; `AppThemeRobolectricTest` (R2.2, R3.3, R5).
- [x] 11. `ThemeToggleButton` na `CalculatorToolbar` (sol/lua, centro do botão, papel `Switch`, estado falado) e o callback `onToggleTheme` por `CalculatorScreen` → `calculatorDestination` → `AppNavHost` → `AppTheme`; strings en/pt-BR; `SemanticsTags.THEME_TOGGLE`; `ThemeToggleButtonRobolectricTest` (R3.1, R3.2, R6).
- [x] 12. Ponta a ponta com `MainActivity`: alternar, recriar a Activity e continuar no tema escolhido; abrir histórico e gráficos no mesmo tema (R2.3, R3.3).
- [x] 13. Atualizar o steering: `arquitetura.md` (cores só por `CalculatorTheme.colors`, `feature.theme`, previews `@PreviewLightDark`) e `criterios-de-aceite.md` §4 (cor fixa proibida fora do design system; previews nos dois temas).
- [x] 14. Marco **M5** no AVD com GPU do host (`-gpu host`): alternar 10 vezes na calculadora e uma vez no gráfico com 3 funções, medir com `dumpsys gfxinfo`; capturas no meio da animação nos dois sentidos; repetir com "Remover animações"; conferir os ícones das barras com o sistema no tema oposto ao do app (R4.6, R5.1).
- [x] 15. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [x] Paleta escura idêntica à aparência atual e contraste das duas paletas dentro dos limites (teste).
- [x] Nenhuma cor fixa fora de `core.designsystem` (busca de R1.6 vazia, colada no PR).
- [x] Todas as telas com previews nos dois temas; capturas das telas principais no tema claro no PR.
- [x] Sem escolha gravada o app segue o sistema; depois do toque o valor gravado vence o sistema e sobrevive a recriar a Activity (testes).
- [x] Falha de leitura cai no sistema; falha de gravação mantém o tema na sessão (testes).
- [x] O círculo nasce no centro do botão, cobre a tela inteira (inclusive atrás das barras) em 500 ms e termina exatamente no canto mais distante (testes de geometria e de animação + capturas do M5).
- [x] Toque durante a animação ignorado; escala 0 troca na hora (testes).
- [x] Ícones das barras do sistema seguem o tema do app (M5).
- [x] Botão com papel de chave, estado falado en/pt-BR e 48 dp (teste).
- [x] Marco M5 executado (fluidez medida).
