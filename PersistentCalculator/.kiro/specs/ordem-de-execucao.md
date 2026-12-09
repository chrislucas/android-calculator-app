# Ordem de execução das specs (plano passo a passo)

> Documento vivo. Responde: **em que ordem executar**, **por quê**, **quem depende de quem** e **o que pode rodar em paralelo**. Atualizar ao final de cada spec (§6). Índice: [`README.md`](./README.md).

## 0. Antes do passo 1: estado de partida

Resolvido antes da spec 00: o trabalho sem commit da estrutura inicial foi decidido pelo autor e a spec 01 apagou ou substituiu os stubs. As specs 00 a 13 foram mergeadas na `epic/calculadora-final`, que entrou na `main` pelos PRs #16 e #21. As specs 14 e 15 partem da `main` e abrem PR contra ela, com CI.

## 1. Passo a passo (um desenvolvedor, em sequência)

| Passo | Spec | Depende de | Por que nesta posição | Resultado visível |
|---|---|---|---|---|
| 1 | `00-build-logic-qualidade` | — | Pedido explícito: qualidade **antes** de qualquer funcionalidade. Todo código seguinte já nasce verificado por detekt, ktlint e Lint, no pre-commit e no pre-push (a CI só roda no PR da epic para a `main`) | `./gradlew ktlintCheck detekt :app:lintDebug` verde; CI no GitHub |
| 2 | `01-fundacao-projeto` | 00 | Limpa o `:app` (dependências mortas, stubs, JUnit5), põe tudo no catálogo, configura Koin, navegação, pacotes `core`/`feature`, utilitários de teste e liga a trava de avisos. Todas as telas dependem disso | App abre na tela da calculadora (ainda sem lógica) via `AppNavHost` |
| 3 | `02-motor-expressoes` | 01 | Coração do produto e maior risco de regra. Puro e testável na JVM: TDD sem depender de UI. Calculadora (03) e gráficos (10) dependem dele | Suíte de testes do motor verde (centenas de casos) |
| 4 | `03-calculadora-basica` | 01, 02 | Primeiro ciclo vertical: tecla → ViewModel → motor de expressões → visor | Calculadora básica funcional com resultado ao vivo |
| 5 | `04-modo-cientifico` | 03 | Mesmo ViewModel/tela da 03 (corrente Calculadora); o motor já sabe as funções | Teclado científico, DEG/RAD persistido |
| 6 | `05-persistencia-operacoes` | 03 | Base de dados de 06, 07 e 08 e convention `persistentcalculator.room` (usada também pela 12). Liga o `=` ao Room | Operações gravadas no banco |
| 7 | `06-sessao-desfazer-refazer` | 05 | Usa `Operation` (05) e o ViewModel da calculadora (corrente Calculadora) | Desfazer/refazer e fita da sessão |
| 8 | `07-historico-operacoes` | 05, 06 | Primeira tela que lê o banco; o "limpar tudo" limpa também a fita da sessão (06) | Lista de operações |
| 9 | `08-cadeias-operacoes` | 07, 06 | Edita o histórico (07) e a entrada da calculadora (rota com `continueFromOperationId`) | Continuar de uma operação e navegar pela linhagem |
| 10 | `09-agrupadores-autocompletar` | 02, 03 (06 por conflito) | Estende o motor (tokens novos) e o editor da calculadora; depois da 06 para não conflitar no `CalculatorViewModel` | `{[()]}` e parênteses fantasmas |
| 11 | `10-motor-graficos` | 02 | Domínio puro dos gráficos (TDD); só precisa do motor com variáveis | Testes de amostragem, raízes, extremos |
| 12 | `11-plotagem-interativa` | 10, 01 | Tela, animação e gestos | Gráficos animados e interativos |
| 13 | `13-tema-claro-escuro` | 11, 04 (e todas as telas: 03–09) | Pedido do autor (2026-12-06). Migra as cores fixas de todas as telas para tokens; antes da 12 para a análise já nascer com os tokens. Usa o `core.datastore` da 04 | Tema claro/escuro com revelação circular, escolha persistida |
| 14 | `12-analise-funcoes` | 11, 05, 04, 13 | Marca raízes/extremos/interseções e persiste as funções num banco próprio da feature (usa a convention Room da 05) | Análise completa |
| 15 | `14-modularizacao` | 00–13 | A 15 precisa medir no aparelho com o Microbenchmark, que exige módulos de biblioteca; refatoração pura, isolada num PR próprio | Três módulos; 925 testes iguais |
| 16 | `15-benchmarks-desempenho` | 14 | Mede tudo o que as specs anteriores construíram; precisa de aparelho físico para as tasks 13 e 14 | Linha de base, metas, Baseline Profile e achados em `docs/tecnico/05-desempenho.md` |
| 17 | `16-autocompletar-graficos` | 14, PR #26 | A regra nova nasce no módulo `:feature:graph:domain` da 14; usa as grafias `sen`/`tg` e os textos dos chips do PR #26. Pode rodar em paralelo à 15 | Sugestões de funções e constantes ao digitar no campo do gráfico |
| 18 | `17-conversor-velocidade` | 14 (e 03, 04, 08, 13, já mergeadas) | Feature nova; depois da 14 só porque a 14 move pacotes e exige nenhuma spec aberta. Cria o menu lateral em `app`, troca o botão de gráficos da barra da calculadora pelo ☰ (corrente Calculadora) e migra os testes que tocavam esse botão. Pode rodar em paralelo à 15 e à 16 (ver §5) | Menu lateral; conversor de velocidade com todas as combinações distância ÷ tempo |
| 19 | `18-conversor-armazenamento-dados` | 17 | Só acrescenta uma categoria sobre a base da 17; prova que a categoria entra sem mudar a regra nem o ViewModel | Bits e bytes, SI e IEC, no item Armazenamento de dados do menu |

**Critérios usados, em ordem de peso:** (1) dependência de código; (2) risco técnico cedo (motor de expressões e combinação AGP 9 + KSP + Room); (3) feedback vertical rápido; (4) conflito de arquivos (specs que editam o mesmo ViewModel ficam em sequência).

**Marcos de validação manual (aparelho/emulador):**
- **M1, após a 03:** digitar `2(3+4)×5−8÷2` e conferir o resultado ao vivo; girar a tela e conferir que a expressão permanece.
- **M2, após a 05:** calcular, matar o app (`adb shell am kill`), reabrir e conferir que a operação está no banco (`adb shell run-as com.br.persistentcalculator sqlite3 …` ou App Inspection do Android Studio).
- **M3, após a 08:** continuar de uma operação antiga, calcular, abrir a linhagem e conferir pai → filha.
- **M4, após a 11:** plotar `sin(x)`, `x^2` e `tan(x)`; arrastar, pinçar e tocar duas vezes; conferir fluidez (sem engasgos visíveis) e a ausência de linha vertical nas assíntotas de `tan`. Repetir com "Remover animações" ligado nas opções do desenvolvedor.
- **M6, após a 18:** num AVD de 360 dp, abrir o menu lateral pelo ☰; Velocidade: `36 km/h` → `10 m/s`, `1 km/s` → `3.600.000 m/h`; Armazenamento de dados: `1 TB` → `931,322574615 GiB`; voltar e conferir a expressão da calculadora; matar o processo (`adb shell am kill`) e reabrir: pares de cada categoria restaurados.
- **M5, após a 13:** alternar o tema 10 vezes na calculadora e uma vez no gráfico com 3 funções (GPU do host, `dumpsys gfxinfo`); capturar o círculo no meio da animação nos dois sentidos; conferir os ícones das barras com o sistema no tema oposto ao do app; repetir com "Remover animações".

## 2. Grafo de dependências

```
00 ─► 01 ─► 02 ─┬─► 03 ─┬─► 04
                │       ├─► 05 ─┬─► 06 ─┐
                │       │       ├─► 07 ─┴─► 08
                │       │       └──────────────────┐
                │       └─► 09 (depois da 06)      │
                └─► 10 ─► 11 ─► 13 ─► 12 ◄─────────┘
                                       │
                         (00–13) ─► 14 ─┬─► 15
                                        ├─► 16 (com o PR #26)
                                        └─► 17 ─► 18
```

A 13 também depende de todas as telas existentes (03–09), que ela migra para os tokens de cor, e do `core.datastore` (04).

**Correntes de arquivos** (sequenciais dentro da corrente; independentes entre si):

| Corrente | Specs | Arquivos compartilhados |
|---|---|---|
| Calculadora | 03 → 04 → 06 → 09 (e a entrada da 08) | `CalculatorViewModel`, `CalculatorUiState`, `CalculatorUiEvent`, `CalculatorScreen`, `ExpressionEditor` |
| Motor | 02 → 09 (tokens) | `core.expression.*` |
| Histórico | 07 → 08 | `HistoryViewModel`, `HistoryScreen`, `history/navigation` |
| Gráficos | 10 → 11 → 12 | `feature.graph.*` |
| Persistência | 05 → 07 → 08 (consultas novas no DAO) | `OperationDao`, `CalculatorDatabase`, schemas |
| Conversor | 17 → 18 (e a barra da calculadora e o menu lateral, na 17) | `feature.converter.*`, `app.AppDrawer`, `AppNavHost`, `CalculatorToolbar`, testes de navegação |
| Tema | 13 (toca todas as correntes de UI) | `core.designsystem.theme`, todos os arquivos de tela, `MainActivity`, `AppNavHost`, `CalculatorToolbar` |

## 3. Dependências entre tasks (cruzam specs)

| Task | Precisa de | Detalhe |
|---|---|---|
| todas, depois da 00 | 00.t3–t5 | convention plugins aplicados; verificação reprova o build |
| todas as telas | 01.t5–t7 | tema em `core.designsystem`, `CollectEffects`, `SemanticsTags`, rotas e `AppNavHost` |
| todos os testes de VM | 01.t8 | `MainDispatcherRule`, `FakeTimeProvider`, `FakeIdProvider` |
| 01.t2 (Koin) | 00.t2 | catálogo de versões é a fonte do `build-logic` |
| 03.t4 | 02 (API `ExpressionEngine.evaluate`/`compile`) | o `CalculatorViewModel` usa o motor direto (sem UseCase) |
| 04.t1 | 02.t6 (funções e constantes no motor) | o teclado só monta tokens que o motor conhece |
| 04.t4 | 01.t2 (DataStore no catálogo) | a 04 cria `core.datastore` com o DataStore único, reutilizado pela 12 (chaves `graph_`) |
| 05.t5 | 03.t4 (evento `Equals`) | `OperationRepository.record` chamado pelo `CalculatorViewModel` no `=` |
| 05.t1 | 02 (`CompiledExpression.postfixNotation`) | o RPN é gravado junto da operação |
| 06.t3 | 05.t2–t3 (`Operation`, `RoomOperationRepository.record`) | o repositório grava no Room e depois na fita da sessão |
| 07.t1 | 06.t3 (`SessionOperationLog`) | `deleteAll` limpa banco **e** fita; a fita nasce na 06. Os dois mexem em `RoomOperationRepository` e no teste dele |
| 07.t2 | 05.t3 (`OperationRepository.observeAll`) | |
| 08.t1 | 05.t3 (`getLineage`, `getChildren` no DAO) | consultas recursivas nascem na 05; a 08 monta `OperationRepository.getLineage(id): OperationLineage?` |
| 08.t4 | 03 (rota `CalculatorRoute(continueFromOperationId)`) | a 01 já declara o parâmetro opcional |
| 09.t1 | 02.t2–t3 | tokens de agrupador no lexer e no validador |
| 10.t1 | 02.t7 (`CompiledExpression.evaluateDouble(variables)`) | motor compila uma vez com a variável `x` |
| 12.t3 | 05.t1 (convention `persistentcalculator.room`), 04.t2 (`core.datastore`) | banco próprio `graph.db` (decisão D1 da 12); sem migração no `CalculatorDatabase` |
| 12 (UI) | 13.t2 (`CalculatorTheme.colors`) | marcadores, tabela de valores e painel usam os tokens; nenhuma cor fixa |
| 13.t7 | 04.t2 (`core.datastore`) | chave `theme_is_dark` no DataStore único |
| 17.t3 | 04.t2 (`core.datastore`) | chaves `converter_*` no DataStore único |
| 17.t8 | 08 (regras de pilha no `AppNavHost`) | o menu lateral navega com a calculadora na base; trocar de categoria substitui o conversor |
| 17.t9 | 13 (barra com 7 botões e avanço de 8 dp), 15 (preparo do MC-3, `GraphProfileGenerator`) | ☰ no lugar de gráficos, mantendo os 7 alvos; testes e roteiros de benchmark que abrem o gráfico passam pelo menu |
| 18.t1 | 17.t1 (`UnitConverter`, `UnitCategory`, `MeasurementUnit`) | categoria nova sem mudar a regra |
| 18.t4 | 17.t8 (`AppDrawer` com itens de `UnitCategory.entries`) | o item de armazenamento aparece sem mexer na navegação |
| 13.t5 | 11 (`PlotPalette`, `AxisStyle`, papel quadriculado) | gráfico migrado para `gridLine`/`axisLine` e paleta pela luminância de `colors.background` |

## 4. Paralelização (ondas, em git worktrees)

| Onda | Specs em paralelo | Condição |
|---|---|---|
| A | 00 | — |
| B | 01 | 00 mergeada |
| C | 02 | 01 mergeada |
| D | 03 ∥ 10 | 02 mergeada |
| E | 04 ∥ 05 ∥ 11 | 03 mergeada (04, 05); 10 mergeada (11) |
| F | 06 ∥ 10 (07 depois da 06) | 05 mergeada (06 também exige 04, por ser a mesma corrente). A 07 depende da 06 pela fita (§3, 07.t1); em paralelo, a 07 limparia só o banco e quem entrasse por último juntaria |
| G | 08 ∥ 09 | 06 e 07 (08); 06 (09) |
| H | 13 (sozinha) | 11 mergeada e nenhuma outra spec de UI aberta (migra todas as telas) |
| I | 12 | 13 mergeada |
| J | 14 (sozinha) | 00–13 mergeadas na `main`; move arquivos de quase todos os pacotes de domínio, então nenhuma outra spec aberta |
| K | 15 ∥ 16 ∥ 17 | 14 mergeada; aparelho físico disponível para as tasks 13 e 14 (15); PR #26 mergeado (16). Arquivos quase disjuntos: a 15 mexe em `benchmark/` e no `build-logic`, a 16 no campo de função do gráfico, a 17 em `feature.converter`, `app` e na barra da calculadora. Único ponto comum: a 15 abre o gráfico pelo botão da barra (preparo do MC-3, `GraphProfileGenerator`), que a 17 troca pelo ☰; quem entrar por último ajusta (§5) |
| L | 18 | 17 mergeada |

**Nunca em paralelo:** specs da mesma corrente (§2). Os pontos de agregação (`AppNavHost`, `SemanticsTags`, os dois `strings.xml`, `libs.versions.toml`, `CalculatorDatabase`) dão conflito trivial: manter os dois lados. Mudança de schema no `CalculatorDatabase` (07/08 só acrescentam consultas, não tabelas) exige migração numerada e teste com `MigrationTestHelper`; se duas specs paralelas criarem migração, a segunda a entrar renumera.

## 5. Riscos por spec

| Spec | Risco | Mitigação |
|---|---|---|
| 00 | detekt 2.0 alpha × regras Compose; trava de avisos com o código legado | Regras Compose pelo ktlint (`ktlintRuleset`); trava criada desligada e ligada na 01 |
| 01 | Navigation Compose + kotlinx-serialization + Koin com AGP 9 (Kotlin embutido); Koin × Robolectric (`GlobalContext` estático) | Validar `assembleDebug` na task 1; skill `agp-9-upgrade`; `TestPersistentCalculatorApp` com `stopKoin()` antes de `startKoin` |
| 02 | Casos de borda (unário, implícita, precisão, `%`) | TDD com tabela de casos; comparar com calculadoras de referência |
| 05 | Room + KSP com AGP 9 | Validar `assembleDebug` na task 1, antes de seguir; skill `agp-9-upgrade` |
| 05 | Consulta recursiva (CTE) no Room | `WITH RECURSIVE` é suportado pelo SQLite do Android desde a API 21; testar em Robolectric |
| 11 | Desempenho dos gestos e da amostragem | Amostragem fora da main (dispatcher `named(DEFAULT)`), `conflate`, limite de pontos; medir com o marco M4 |
| 13 | Foto da tela (`GraphicsLayer.toImageBitmap`) em Robolectric e no aparelho; migração de ~170 usos de cor sem mudar a aparência escura | Semântica de progresso para testar sem pixels e troca sem animação se a foto falhar; paleta escura com os hex atuais e testes de tela intocados; M5 com capturas |
| 14 | AGP 9 (Kotlin embutido) + `org.jetbrains.kotlin.jvm` em módulo JVM; schema do Room ao mudar de módulo | Módulo vazio validado antes de mover código; `identityHash` conferido e teste de atualização por cima no emulador |
| 15 | Benchmark 1.5 × AGP 9.5; números ruidosos sem root; seções assíncronas no `TraceSectionMetric` | Módulos vazios validados na task 1; critérios de validade V1–V6 e duas rodadas; `--dry-run` no emulador antes do aparelho (design §11) |
| 16 | Sugestões disputando a altura com o teclado do sistema em telas baixas | Sugestões no lugar dos chips, sem popup (design D1, D4); conferido com fonte 200% e em paisagem |
| 17 | Tirar o botão de gráficos da barra quebra 7 usos em 5 arquivos de teste e o caminho até o gráfico na 15 (MC-3, `GraphProfileGenerator`); arraste do menu disputando gesto com o gráfico e com o voltar do sistema | Helper `openDrawerItem` e migração só do caminho, sem mudar asserções (design §5.3); arraste habilitado só na calculadora (design §5.1); quem entrar por último entre 15 e 17 ajusta o caminho até o gráfico |
| 18 | Categoria nova exigir mudança na regra ou no ViewModel | Critério de aceite com `git diff` vazio nos dois; se falhar, fix separado na base da 17 |
| 12 | Custo da análise numérica e dois bancos Room no app | Análise só com o viewport parado (300 ms) e teto de 50 pontos; banco da feature isolado (`graph.db`) com schema exportado |

## 6. Status de execução (atualizar ao concluir cada spec)

| Spec | Status | Concluída em | Branch / PR | Desvios e descobertas |
|---|---|---|---|---|
| 00 | mergeada | 2026-12-03 | `chore/00-build-logic-qualidade` / PR #1 | detekt 2.0.0-alpha.7, ktlint 1.8.0, compose-rules 0.6.10, JaCoCo 0.8.16. `SplashScreen.kt` vazio apagado já na 00 (regra `no-empty-file`). Callbacks de Compose renomeados para `onXxxClick` (compose-rules). Baseline do detekt com 2 entradas (stubs `Operation.kt` e `OperationKeyValueStorage.kt`, apagados na 01). Descoberta para a 01: o compilador K2 não emite aviso de variável não usada; para testar `warningsAsErrors`, use API `@Deprecated` |
| 01 | mergeada | 2026-12-03 | `feat/01-fundacao-projeto` / PR #2 | **Kotlin 2.2.10 → 2.5.0 e compileSdk 36.1 → 37** (decisão do autor no risco D1): serialization 1.13/coroutines 1.11/Koin 4.2 exigem Kotlin ≥ 2.4, Navigation 2.10/Lifecycle 2.11 exigem compileSdk 37; `targetSdk` segue 36 e `OldTargetApi` entrou nas regras dependentes da data. `colors.xml` do template e `locales_config.xml` manual removidos (Lint `UnusedResources` com a trava ligada; o `generateLocaleConfig` gera o locale config). `calculatorDestination` recebe só `onNavigateToHistory`: a tela atual não tem botão de gráfico (a spec 03 troca a régua por ele). `DisplayOperation` ganhou arquivo próprio em `presentation/component`. Descoberta: com `allWarningsAsErrors`, `setMain`/`resetMain` exigem `@OptIn(ExperimentalCoroutinesApi)` e o K2 avisa retorno não usado de `runCatching` |
| 02 | mergeada | 2026-12-03 | `feat/02-motor-expressoes` / PR #3 | Regex com grupos **numerados** (grupos nomeados exigem API 26; minSdk 24). `ExpressionNormalizer` só troca 1 caractere por 1 (`× ÷ −`) para preservar posições; `sin⁻¹`, `√`, `pi` resolvidos no `Lexer` pelo maior prefixo. `FunctionMath` compartilhado pelos dois avaliadores (paridade por construção). `DomainError(null)` cobre potência **e** fatorial. Posições: `EmptyParentheses` aponta o `(`; falta no fim aponta `expression.length`. No avaliador `Double`, `ln(0)` dá `NaN` (domínio), não -∞. Cobertura: extensão `coverageRules` no plugin de cobertura e `jacocoDebugCoverageVerification` no pre-push e na CI (`core.expression` 97,2%). Consequência de R3.1: `2 3` vira `2·3` (implícita entre números) |
| 03 | mergeada | 2026-12-03 | `feat/03-calculadora-basica` / PR #4 | Commits iniciais da branch: AGP 9.5.3/Gradle 9.6.0 e `CONFIGURE_QUALITY_TOOLS.md` reescrito. Teclado com linhas dividindo a altura e paisagem lado a lado (critério de paisagem/fonte 200%). Erro do `=` em `CalculatorRed` (contraste no fundo preto). Tecla decimal com o separador do locale (string `comma` removida). `ExpressionErrorMessages` devolve `ErrorMessage(resId, formatArgs)`. Prévia com `collectLatest` (sem API experimental). Descoberta: ktlint exige SCREAMING em `const val` e o detekt deste projeto exige PascalCase em constante de topo; constantes de arquivo Compose vão num `private object`. M1 feito no AVD `Pixel_Tablet` |
| 04 | mergeada | 2026-12-04 | `feat/04-modo-cientifico` / PR #5 | `core.datastore` com `DataStore<Preferences>` único (`calculator_settings`, chaves `calculator_`), pronto para a 12 (`graph_`). Teclas científicas em `CalculatorKey.ScientificKey`; `ScientificKeyLayout` resolve `ScientificKeyId` com `2nd` e a UI tira rótulo/descrição da tecla resolvida. `10ˣ` depois de operando insere `×10^(`. `Loading` mostra só o fundo; `=` ignorado até ler as preferências. Painel em `AnimatedVisibility` no retrato estreito; ao lado em paisagem e ≥ 600 dp (sem o botão da barra). pt-BR rotula `sen`/`tg`, a expressão guarda `sin(`/`tan(`. Persistência com processo morto conferida no AVD `Pixel_Tablet` |
| 05 | mergeada | 2026-12-04 | `feat/05-persistencia-operacoes` / PR #6 | Convention `persistentcalculator.room` (KSP 2.3.15 + Room 2.8.5) validada com AGP 9.5.3 e Kotlin 2.5.0 por um `@Database` provisório antes de seguir (sem precisar da skill `agp-9-upgrade`). `WITH RECURSIVE` testado em Robolectric. `record` transforma pai apagado em raiz (chave estrangeira). O `=` compila uma vez (RPN gravada e valor da mesma árvore) e exibe o resultado depois da gravação. Regras de encadeamento no `ExpressionEditor`, incluindo teclas da 04 e apagar. Falha ao gravar: Snackbar e resultado mantido. `MainDispatcherRuleTest` (01) corrigido: vazava exceção para o próximo `runTest`. M2 feito no AVD `Pixel_Tablet` (`am kill`, partida a frio, 2 linhas com pai → filha) |
| 06 | mergeada | 2026-12-04 | `feat/06-sessao-desfazer-refazer` / PR #8 | Feita depois da 10 (rebase sobre a epic com a 10). `CalculatorEditorSession` é o *caretaker* (guarda o `EditHistory` e o `SavedStateHandle`) e `TapeInsertion` insere da fita: ViewModel e `ExpressionEditor` passariam do `TooManyFunctions` do detekt. Desfazer/refazer na barra (sem `UndoRedoButtons.kt`). Fita com até 120 dp, recolhida com contagem (`plurals`) só no retrato baixo com painel aberto. **`ksp.incremental=false`**: o KSP incremental falhava no primeiro build depois de mudar um `.kt` |
| 07 | mergeada | 2026-12-04 | `feat/07-historico-operacoes` / PR #9 | **Core library desugaring** (`desugar_jdk_libs` 2.1.5) para `java.time` com `minSdk` 24. `deleteAll` limpa banco e depois fita. `ScopeNames.APPLICATION` (escopo do processo) e `factory<ZoneId>` em `core.di`. ViewModel com `defaultDispatcher` (agrupamento fora da main), `deletedIds` contra o item piscar, `NavigateBack`, aviso em falha de exclusão. `NumberFormatter.formatFullResult`. Barra própria (insets já no `Scaffold` da `MainActivity`), botões de 48 dp. R5 no AVD: com 5 000 itens a rolagem é igual à de 30 (release, GPU do host: 0,72% de jank, p99 ≤ 24 ms); a primeira medição enganava por causa do renderizador por software do AVD (`docs/desempenho-historico.md`). Sem Paging 3 |
| 08 | mergeada | 2026-12-04 | `feat/08-cadeias-operacoes` / PR #10 | `OperationLineage.of` (montagem pura, `siblingIndex` -1 na raiz) usada pelo Room e pelo fake; `observeAllWithChildCount` com `LEFT JOIN … GROUP BY`. `CalculatorContinuation` fora do ViewModel (detekt): lê a rota com `toRoute`, consome uma vez (marca no `SavedStateHandle`) e observa a pai para o aviso. `ContinueMode` com `@Keep` (Lint `MissingKeepAnnotation`). `LineageUiEffect.SwitchBranch` (substitui) separado de `NavigateToLineage` (empilha); regras de pilha só no `AppNavHost`, que recebe o `NavHostController` para os testes. `navigation-testing` (já no catálogo) nos testes; rota com enum exige Robolectric. M3 no AVD `Pixel_Tablet_Google_Api` |
| 09 | mergeada | 2026-12-06 | `feat/09-agrupadores-autocompletar` / PR #11 | `GroupingKind` com `open`/`close`; `SyntaxValidator` com pilha e `MismatchedGrouping` (mensagem "Esperava ) e veio ]"). `missingClosings` vazio também quando acrescentar não balanceia (`(2+3]`). Fantasmas calculados no `toUiState` (só lexer), para não ficarem um quadro atrás da expressão; prévia e `=` avaliam a expressão completada, então `2×(3+` e `=` dá "Falta um número". `GroupingMatcher` serve ao realce e ao `( )` inteligente. `GroupingHighlight` fora do ViewModel (detekt), realce preso à expressão (apagar/desfazer o tiram na hora), sem animação. Fantasmas num `Text` separado com `hideFromAccessibility`; a expressão ganha "faltam fechar N agrupadores" (`plurals`). `CalculatorButton` com toque longo. Padrão de classe auxiliar do ViewModel registrado em `steering/arquitetura.md` |
| 10 | mergeada | 2026-12-04 | `feat/10-motor-graficos` / PR #7 | Feita depois da 05 (onda D atrasada), antes da 06, por decisão do autor. Escala das tolerâncias = mediana de \|f\| na amostragem (a assinatura não recebe viewport). Degrau não resolvido no último nível de bissecção fecha o segmento (o detector não vê `abs(x)/x`). Extremos em polo descartados por teste de continuidade. Raízes só isoladas (`f − g` de funções iguais). `Viewport` com largura mínima relativa ao centro. `AxisScale` com rótulo canônico em `BigDecimal` (a UI localiza). `PlotPoint` não criado. Amostragem de 1080 px em ~0,6 ms. Cobertura de `feature.graph.domain` 100% |
| 11 | mergeada | 2026-12-06 | `feat/11-plotagem-interativa` / PR #12 | `ExpressionErrorMessages` sobe para `core.ui.error` (feature não importa feature). `GraphFunctions`/`GraphViewport` fora do VM (detekt); amostragem com `conflate` + `collectLatest`, uma `async` por função no `DEFAULT`, 25% de margem a 1,5× os pixels. Chips inserem no cursor pela UI (sem `InsertSnippet`). Detector de arraste/pinça próprio (velocidade, sem inércia após pinça); inércia como `Transformed`. Traçado por `clipRect` chaveado por `revision`, revisões reveladas no `rememberSaveable`. **Papel quadriculado em níveis de 10ᵏ com opacidade pelo espaço na tela e zoom pela roda** (pedido do autor). `PlotPalette` Okabe-Ito por luminância do fundo (ΔE ≥ 16 nas três simulações de daltonismo). Lint `PluralsCandidate` em "função %d igual a": número como texto. M4 no AVD com GPU do host e 3 funções: 1,15% de jank, p99 25 ms (zoom pela roda; pinça não injetável por `adb`); SwiftShader dava p50 85 ms. Robolectric não entra na cobertura do JaCoCo (como nas outras telas) |
| 12 | mergeada | 2026-12-07 | `feat/12-analise-funcoes` / PR #14 | **Banco `graph.db` da feature** (D1) com schema exportado; preferências do gráfico no DataStore único (`graph_`). `collectLatest` + `delay` no lugar de `debounce` (sem `FlowPreview`; o cancelamento descarta a análise obsoleta). `GraphAnalysis`/`GraphStorage`/`GraphValueTable`/`GraphPlots` fora do VM (detekt). `GraphUiState.Loading` até ler o armazenamento (sem "pulo" do gráfico vazio); `SavedStateHandle` vence. Tabela com todas as funções visíveis (a tela não tem seleção de função). **`x` dos pontos limpo** (`ShortestDecimal`): no AVD o mínimo de `x^2-4` saía `−4,37E−11` (seção áurea a 1e-10 e `f` plana em `Double`); vale o decimal mais curto que é solução tão boa, a até 1e-6 da largura. Folhas com `keySurface` (o `overlaySurface` translúcido deixava o fundo aparecer). Ponta a ponta com o `graph.db` em arquivo e o looper avançado por `idleFor`. AVD (API 33, 360 dp com fonte 200% e paisagem): marcadores, cartão, lista centralizando, tabela e reabertura conferidos; TalkBack real não verificado. Depois de aberto o PR, a pedido do autor: item da lista também abre o cartão, e o cartão acompanha o ponto recalculado na reanálise (`AnalysisUi.pointMatching`, 1e-4 da largura) |
| 13 | mergeada | 2026-12-06 | `feat/13-tema-claro-escuro` / PR #13 | `CalculatorColors` por papel em `CalculatorTheme.colors` (CompositionLocal liberado no `.editorconfig`), `colorScheme` derivado, sem cor dinâmica; `Color.kt` apagado e busca de cor fixa vazia. Paleta escura com os hex de antes, mas o rótulo do `=` passa a preto (`onAccent`: branco no roxo dava 2,3:1). Revelação por **foto do tema antigo** recortada fora do círculo (`GraphicsLayer` + `ClipOp.Difference`), sem compor o app duas vezes; no Robolectric a foto exige `@GraphicsMode(NATIVE)` e captura falsa (a real falha e o app troca sem animação). Escolha da sessão no `SavedStateHandle`, gravações em fila. Barra com 7 botões em 360 dp: grupo da esquerda sem espaço e a barra avança 8 dp sobre o padding da tela de cada lado. `PreviewLightDark` nas listas de ignorados do detekt. M5 no AVD com GPU do host: 3,8% de jank, p99 25 ms (2 quadros lentos por troca, no início); capturas em `docs/tema-claro-escuro.md`. Gráfico sem botão de tema (R3.1): conferido nos dois temas |
| 14 | pendente | — | `refactor/14-modularizacao` | — |
| 15 | pendente | — | `feat/15-benchmarks-desempenho` | — |
| 16 | pendente | — | `feat/16-autocompletar-graficos` | — |
| 17 | pendente | — | `feat/17-conversor-velocidade` | — |
| 18 | pendente | — | `feat/18-conversor-armazenamento-dados` | — |

### Como manter este documento
1. Ao final de cada spec, atualizar a linha em §6: status (`pendente` → `em andamento` → `concluída` → `mergeada`), data, branch/PR e desvios.
2. Dependência real diferente da prevista → corrigir §1–§4 e anotar no histórico.
3. Ordem mudou → reescrever §1 e §4 com o motivo e atualizar a tabela do `README.md`.

### Histórico de mudanças

| Data | Mudança | Motivo |
|---|---|---|
| 2026-12-09 | Spec 17: histórico volta a ter botão direto na linha de ferramentas; o ☰ ocupa só o lugar de gráficos (7 alvos, como antes) | Decisão do autor: o histórico é a área mais usada; a mudança também reduz a migração de testes (só os 7 usos de `TOOLBAR_GRAPH`) e preserva o roteiro MC-4 da 15 |
| 2026-12-09 | Spec 17: ☰ na linha de ferramentas que já existe (entre o visor e o teclado), sem barra de topo na calculadora nem no conversor; `PortraitKeyLayout` intocado (R8.7, D11) | Decisão do autor: uma barra de topo de 64 dp encolheria o teclado, e com o painel científico aberto as teclas ficariam abaixo de 48 dp em 411 × 891 dp |
| 2026-12-08 | Specs 17 (menu lateral e conversor de velocidade) e 18 (conversor de armazenamento de dados) criadas, passos 18 e 19; a 17 entra na onda K, a 18 na onda L. `produto.md` deixa de listar conversão de unidades como fora do escopo | Pedido do autor. Decisões: duas specs; velocidade com todas as combinações distância ÷ tempo (9 × 4 + `c`, sem Mach); armazenamento de bit a tera com SI e IEC separados; acesso por menu lateral, com histórico e gráficos saindo da barra; um item de menu por categoria |
| 2026-12-07 | Spec 16 (autocompletar no campo do gráfico) criada, passo 17, onda K junto da 15 | Pedido do autor. Decisões: spec enxuta; a notação `sen`/`tg` e os textos fixos da UI foram resolvidos antes num PR de fix (#26), sem spec |
| 2026-12-07 | Specs 14 (modularização) e 15 (benchmarks) criadas, passos 15 e 16, ondas J e K; PRs contra a `main`. §0 atualizado (estado de partida resolvido) | Pedido do autor: medir o desempenho e achar gargalos. Decisões: aparelho físico, módulos extraídos numa spec separada, Baseline Profile embarcado, CI só compila, linha de base com metas sem gate |
| 2026-12-07 | Branch `fix/problemas-encontrados` (PR na epic): build com o Compose BOM 2026.12 (`compileSdkMinor` 1, `rememberFullSheetState`, regras de teste `v2`); teclas no retrato com o painel aberto (`PortraitKeyLayout`, fita recolhida abaixo de 888,5 dp em vez de 600 dp, rótulos com `autoSize`); degrau menor que a tela sem reta vertical e orçamento de pontos por coluna no `FunctionSampler`; seção áurea com `NaN` à direita; análise obsoleta para no próximo buscador; comentários corrigidos | O PR #18 do Dependabot entrou na epic sem CI e quebrou o build. Os outros achados vieram das capturas do README (teclas cortadas no AVD de 411 × 891 dp) e da documentação técnica (`docs/tecnico`, PR #17) |
| 2026-12-06 | Spec 13 (tema claro e escuro) criada e posta antes da 12 (passo 13; a 12 vira o passo 14, ondas H e I) | Pedido do autor: escolha persistida em DataStore e revelação circular; antes da 12 para a análise já nascer com os tokens de cor |
| 2026-12-04 | *Core library desugaring* no `persistentcalculator.android.application` (spec 07) | `java.time` (agrupamento por dia, datas localizadas) com `minSdk` 24 |
| 2026-12-04 | `ksp.incremental=false` (spec 06) | KSP 2.3.15 + AGP 9.5.3 falhavam no incremental (`Number of loaded files in snapshots differs`); `--rerun-tasks` não resolvia, só apagar `app/build/kspCaches` |
| 2026-12-04 | Spec 10 executada antes da 06; onda F passa a 06 ∥ 10, com a 07 depois da 06 | Decisão do autor. Dependência 07.t1 → 06.t3 (fita da sessão no `deleteAll`) achada ao planejar o paralelismo |
| 2026-12-03 | AGP 9.2.1 → 9.5.3 e Gradle 9.4.1 → 9.6.0, antes da spec 03 (commit próprio na branch da 03) | Upgrade do Android Studio; verificação completa verde sem mudança de código |
| 2026-12-03 | Pre-push e CI passam a rodar `jacocoDebugCoverageVerification` (mínimos por pacote em `coverageRules`) | Spec 02 exige ≥ 90% em `core.expression`; regra sem execução não protege |
| 2026-12-03 | Kotlin 2.5.0 e compileSdk 37 a partir da spec 01 (`targetSdk` 36) | Versões estáveis atuais das bibliotecas exigem; decisão do autor |
| 2026-12-03 | Specs mergeadas em `epic/calculadora-final` (branch a partir dela, PR contra ela); CI só no PR da epic para a `main`; verificação local obrigatória pelo `.githooks/pre-push` | Projeto de estudo: economizar CI |
| 2026-12-03 | Koin no lugar de Hilt (imagem `docs/arch_android.jpeg` editada); UseCase só para regra compartilhada entre ViewModels. Todas as specs revistas: nenhum UseCase previsto; ViewModels usam repositórios e classes de domínio direto; risco KSP × AGP 9 passa da 01 para a 05 | Decisão do autor |
| 2026-12-03 | Versão inicial: 13 specs (00–12), steering `produto.md`, `arquitetura.md`, `fluxo-de-trabalho.md` | Plano da calculadora persistente com gráficos, qualidade primeiro |
