# 17 — Conversor de unidades: velocidade e menu lateral — Tarefas

- [ ] 1. Domínio da conversão com **TDD** (teste primeiro): `ExactFactor`, `MeasurementUnit`, `DistanceUnit`, `TimeUnit`, `SpeedUnit`, `UnitCategory`, `UnitConverter` em `feature.converter.domain`; `ExactFactorTest`, `SpeedUnitTest` e `UnitConverterTest` com a tabela de referência, as 37 identidades e a ida e volta dos 1 332 pares (design §7). Regra de cobertura ≥ 90% para `feature.converter.domain` no `coverageRules` (R1, R2, R6.1).
- [ ] 2. Entrada com **TDD**: `ConversionInput` e `ConversionInputTest` (R3).
- [ ] 3. Dados: `ConverterPreferencesRepository` no domínio; `DataStoreConverterPreferencesRepository` com as chaves `converter_<categoria>_from/_to` no DataStore único; teste Robolectric com id desconhecido e par repetido (R7.2, R7.3).
- [ ] 4. Apresentação: `ConverterRoute(categoryId)`, `ConverterUiState/Event/Effect`, `ConverterViewModel` (sem UseCase) e `ConverterViewModelTest`; `SavedStateHandle` com as chaves do design §4.1 (R4, R5, R6.2, R7.1).
- [ ] 5. Textos e ícones:
  - strings da tela, das 9 distâncias, dos 4 tempos, da luz, dos apelidos e da composição (`unit_speed_symbol`, `unit_speed_name`), em en e pt-BR, `translatable="false"` nos símbolos iguais;
  - `UnitLabels` com `when` exaustivo;
  - `ic_menu`, `ic_calculator`, `ic_speed`, `ic_swap_vert` e a entrada em `docs/FONTES.md` (R1.4, R9.3).
- [ ] 6. Tela do conversor: `ConverterScreen`, `ConverterContent` stateless, `SpeedUnitSelector`, `ConversionResultCard`, `AllUnitsList` com filtro de tempo, `ConverterKeypad` com `CalculatorButton`; `ConverterToolbar` (☰, título, inverter, copiar) entre a lista e o teclado, sem barra de topo; layout de paisagem/tela larga; `testTag`s em `SemanticsTags`; previews por estado nos dois temas (inicial, `c` escolhido, valor com notação científica, pt-BR) (R3.1, R4, R5, R9).
- [ ] 7. Navegação e DI: `converterDestination(onOpenDrawer)`, `converterModule` em `AppModules` e no `KoinModulesVerificationTest` (R6.2).
- [ ] 8. Menu lateral: `AppDrawer` e `AppDrawerItem` em `app`, seleção pela pilha, arraste só na calculadora, voltar fecha; regras de pilha do design §5.2 no `AppNavHost`; `AppDrawerRobolectricTest` e casos novos no `AppNavigationRobolectricTest`; previews do menu nos dois temas, com cada item selecionado (R8.1, R8.2, R8.4, R8.5).
- [ ] 9. Linha de ferramentas da calculadora: ☰ no lugar do botão de gráficos (histórico fica), na mesma linha entre o visor e o teclado, sem barra de topo e sem mudar o `PortraitKeyLayout`, `calculatorDestination(onOpenDrawer, …)`, tags; helper `openDrawerItem(tag)` em `core.testing` e migração dos testes que tocavam `TOOLBAR_GRAPH`, sem mudar as asserções (listar no PR); preparo do MC-3 e `GraphProfileGenerator` da spec 15, se ela já estiver mergeada (R8.3, R8.6, R8.7).
- [ ] 10. Robolectric da tela do conversor (en e pt-BR) e ponta a ponta com a `MainActivity` (design §7).
- [ ] 11. Emulador (AVD de 360 dp e de 411 dp, fonte 200%, paisagem, tema claro e escuro): abrir o menu pelo ☰ e pelo arraste, ir a Histórico, Gráficos e Velocidade e voltar à calculadora com a expressão; converter `100 km/h`, `1 m/min → m/s`, `1 km/s → m/h`; escolher `c`; trocar o filtro da lista; inverter; copiar; girar a tela; matar o processo (`adb shell am kill`) e reabrir. Anotar no PR. TalkBack real, se possível.
- [ ] 12. Documentação:
  - `steering/arquitetura.md`: `feature/converter/` e o menu lateral em `app/` na árvore de §3, prefixo `converter_` em §2, linha em §9;
  - `docs/tecnico/06-conversao-de-unidades.md`: frações exatas, unidades compostas, a divisão única e a tabela de referência;
  - README do projeto: navegação pelo menu lateral, conversor e total de testes.
- [ ] 13. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] `36 km/h` dá exatamente `10 m/s`, `1 km/s` dá exatamente `3 600 000 m/h` e `1 nmi/h` dá exatamente `1,852 km/h` (teste e emulador).
- [ ] As 37 unidades (9 distâncias × 4 tempos + `c`) convertem entre si: identidade e ida e volta verdes nos 1 332 pares (teste parametrizado).
- [ ] A tela abre com `1 km/h → m/s`; o primeiro dígito substitui o `1`; o filtro da lista começa em `/s` e mostra 9 distâncias e `c`, sem a origem.
- [ ] Par de unidades restaurado depois de matar o processo e depois de reabrir o app; valor digitado restaurado só depois de matar o processo.
- [ ] Menu lateral com Calculadora, Histórico, Gráficos e Conversores › Velocidade; item atual selecionado; voltar de qualquer área retorna à calculadora com a expressão intacta.
- [ ] Linha de ferramentas da calculadora com 7 botões (☰, histórico, tema, científico | desfazer, refazer, apagar), no mesmo lugar, nenhum alvo menor que 48 dp em 360 dp; histórico a um toque; nenhum teste existente perdeu asserção na migração do gráfico para o menu.
- [ ] Nenhuma barra de topo nova; `git diff main -- '*PortraitKeyLayout*'` vazio e as alturas das teclas iguais às de antes, com o painel aberto e fechado (teste e emulador em 411 × 891 dp).
- [ ] `feature.converter.domain` sem `android.*`, com os testes escritos antes do código (histórico de commits).
- [ ] Nenhuma conversão gravada no banco de operações.
