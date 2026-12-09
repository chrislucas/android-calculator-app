# Specs da Calculadora Persistente

Plano executável do PersistentCalculator, no formato de specs do Kiro. Origem: comentário de requisitos da `MainActivity`, [`docs/algoritmos-calculadora.md`](../../docs/algoritmos-calculadora.md) (motor de expressões: Regex → validação → Shunting Yard → avaliação RPN), a arquitetura da imagem [`docs/arch_android.jpeg`](../../docs/arch_android.jpeg) e o pedido de plotagem e análise de funções.

Cada pasta contém `requirements.md` (o quê), `design.md` (como), `tasks.md` (checklist executável com critérios de aceite) e `prompt.md` (prompt pronto para colar no chat do Kiro).

**Passo a passo, dependências, ondas paralelas e status: [`ordem-de-execucao.md`](./ordem-de-execucao.md).** Critérios gerais de pronto: [`criterios-de-aceite.md`](./criterios-de-aceite.md).

## Specs

| # | Spec | Entrega | Depende de |
|---|---|---|---|
| 00 | [`00-build-logic-qualidade`](./00-build-logic-qualidade/) | `build-logic` com convention plugins de qualidade (detekt, ktlint + regras Compose, Android Lint, cobertura), `.editorconfig`, baseline único, pre-commit e CI | — |
| 01 | [`01-fundacao-projeto`](./01-fundacao-projeto/) | Limpeza do `:app`, catálogo de versões completo, convention plugins Android, Koin, Navigation, estrutura `core`/`feature`, utilitários de teste, trava de avisos ligada | 00 |
| 02 | [`02-motor-expressoes`](./02-motor-expressoes/) | `core.expression`: lexer por Regex, validação, Shunting Yard, avaliador RPN (`BigDecimal` e `Double`), unário, multiplicação implícita, funções, constantes, variáveis, erros tipados | 01 |
| 03 | [`03-calculadora-basica`](./03-calculadora-basica/) | `feature.calculator`: visor de expressão + resultado ao vivo, teclado básico, parênteses inteligentes, `=`, MVVM + MVI | 01, 02 |
| 04 | [`04-modo-cientifico`](./04-modo-cientifico/) | Teclado científico, funções inversas (2nd), DEG/RAD persistido, π, e, eˣ, x², xʸ, √, \|x\|, 1/x, ln, log, n! | 03 |
| 05 | [`05-persistencia-operacoes`](./05-persistencia-operacoes/) | `core.operation` + Room: `Operation(id UUID, parentId?, timestamp, expression, postfix, result, angleMode)`; `=` grava; encadear após `=` gera filha | 03 |
| 06 | [`06-sessao-desfazer-refazer`](./06-sessao-desfazer-refazer/) | Fita da sessão em memória (chave = timestamp), desfazer/refazer da edição (Memento) | 05 |
| 07 | [`07-historico-operacoes`](./07-historico-operacoes/) | `feature.history`: lista agrupada por dia, detalhe, reutilizar, excluir, limpar tudo | 05, 06 (fita no limpar tudo) |
| 08 | [`08-cadeias-operacoes`](./08-cadeias-operacoes/) | Continuar de uma operação (nova filha), tela de linhagem (ancestrais e ramos), navegar entre cadeias | 07, 06 |
| 09 | [`09-agrupadores-autocompletar`](./09-agrupadores-autocompletar/) | Chaves `{}` e colchetes `[]`, fechamento automático (parênteses fantasmas), destaque do par | 02, 03 (06 por conflito) |
| 10 | [`10-motor-graficos`](./10-motor-graficos/) | `feature.graph.domain`: viewport, amostragem adaptativa, descontinuidades, marcas de eixo, raízes (Newton com salvaguarda), extremos, interseções | 02 |
| 11 | [`11-plotagem-interativa`](./11-plotagem-interativa/) | Tela de gráficos: várias funções, desenho animado, arrastar, pinça, toque duplo, cursor de leitura, enquadrar | 10, 01 |
| 12 | [`12-analise-funcoes`](./12-analise-funcoes/) | Raízes, extremos e interseções marcados no gráfico, tabela de valores, funções persistidas (banco próprio da feature) | 11, 05 (convention Room), 04 (`core.datastore`), 13 (tokens de cor) |
| 13 | [`13-tema-claro-escuro`](./13-tema-claro-escuro/) | Tema claro e escuro por tokens em todas as telas, botão na barra da calculadora, escolha num booleano no DataStore (sem escolha: segue o sistema), troca com revelação circular a partir do botão | 11, 04 (`core.datastore`), telas 03–09 |
| 14 | [`14-modularizacao`](./14-modularizacao/) | Módulos `:core:expression` e `:feature:graph:domain` (Kotlin/JVM) e `:core:database` (Room); tarefas `unitTests`/`coverageVerification`; refatoração sem mudança de comportamento | 00–13 |
| 15 | [`15-benchmarks-desempenho`](./15-benchmarks-desempenho/) | Microbenchmark (motor, amostragem, análise, eixos, banco), Macrobenchmark (inicialização, calculadora, gráfico, histórico), Baseline Profile, protocolo de medição com metas, diagnóstico de gargalos e `docs/tecnico/05-desempenho.md` | 14 |
| 16 | [`16-autocompletar-graficos`](./16-autocompletar-graficos/) | Sugestões de funções e constantes ao digitar no campo do gráfico, no idioma da tela (`sen(`, `tg(` em pt-BR), no lugar dos chips; regra pura no domínio com TDD | 14, PR #26 |
| 17 | [`17-conversor-velocidade`](./17-conversor-velocidade/) | Menu lateral do app (Calculadora, Histórico, Gráficos, Conversores; a linha de ferramentas da calculadora troca o botão de gráficos pelo ☰ e mantém o histórico) e `feature.converter` com velocidade composta: 9 distâncias × 4 tempos + `c` (37 unidades, 1 332 pares), frações exatas e divisão única em `BigDecimal`; TDD no domínio | 14 |
| 18 | [`18-conversor-armazenamento-dados`](./18-conversor-armazenamento-dados/) | Categoria armazenamento de dados no menu lateral: bit a tera, SI (kB, MB…) e IEC (KiB, MiB…) separados, 182 pares exatos; sem mudar o `UnitConverter` nem o ViewModel | 17 |

Ordem linear resumida: **00 → 01 → 02 → 03 → 04 → 05 → 06 → 07 → 08 → 09 → 10 → 11 → 13 → 12 → 14 → 15 → 16 → 17 → 18** (a 13 entrou antes da 12 por decisão do autor; a 14 e a 15 vieram depois da epic, para medir o desempenho, e miram a `main` direto; a 16 e a 17 podem rodar em paralelo à 15). A corrente de gráficos (10 → 11 → 12) pode rodar em paralelo à de histórico (05 → 07 → 08) assim que a 02 estiver mergeada (ver ondas em `ordem-de-execucao.md` §4).

## Convenções comuns (valem para TODAS as specs; não repetidas nas tasks)

- **Steering obrigatório**: `.kiro/steering/produto.md`, `arquitetura.md` e `fluxo-de-trabalho.md`.
- **Verificação** (em `PersistentCalculator/`): `./gradlew ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug` → **BUILD SUCCESSFUL**. A partir da spec 00 os verificadores vêm do `build-logic`.
- **Arquitetura**: pacotes `core.*` e `feature.<nome>.{data,domain,presentation,navigation,di}` sob `com.br.persistentcalculator`; fluxo `ViewModel → Repository` (UseCase só para regra compartilhada entre 2+ ViewModels); nenhuma feature importa outra; `domain` sem Android.
- **Presentation (MVVM + MVI)**: sem ViewModel base. `UiState` = `sealed class` em `StateFlow`; `UiEvent` = `sealed interface` (famílias aninhadas em telas grandes); `UiEffect` = `sealed interface` em `Channel(BUFFERED).receiveAsFlow()` coletado por `CollectEffects`. Conteúdo stateless `(uiState, onEvent)`.
- **DI**: **Koin** (nunca Hilt/Dagger). Módulos `module { … }` por feature (`di/<Feature>Module.kt`) agregados em `app.AppModules`; ViewModels com `viewModel { … }`/`viewModelOf(::…)` e `koinViewModel()` na tela; dispatchers por nome (`get(named(DispatcherNames.MAIN))`, `IO`, `DEFAULT`); todo módulo coberto pelo `KoinModulesVerificationTest`; testes Robolectric com `TestPersistentCalculatorApp` (`stopKoin()` antes de `startKoin`).
- **Política de UseCases**: o ViewModel injeta direto o repositório (interface do domínio) ou a classe de domínio pura. UseCase **só** quando uma regra de negócio é compartilhada por 2+ ViewModels; delegação pura a repositório nunca vira UseCase. **Nenhum UseCase está previsto nas specs 00–12**: quando uma regra passar a ser usada por um segundo ViewModel, extraia-a para um UseCase nesse momento e registre no `design.md` da spec.
- **Previews**: todo `@Composable` visual tem `@Preview` privada por estado relevante, dentro de `PersistentCalculatorTheme`.
- **Textos**: `strings.xml` em **en** (padrão) e **pt-BR**, ambos no mesmo commit; nada de literal na UI; erro de domínio vira `@StringRes` na apresentação.
- **Acessibilidade**: `testTag` em `core.ui.SemanticsTags`, `contentDescription` falado para símbolos, alvos ≥ 48 dp, visor com `liveRegion`.
- **Testes**: JUnit4 + MockK + kotlinx-coroutines-test + Robolectric/Compose UI Test; **sem Turbine**; nomes ``fun `given … when … then …`()`` em inglês; TDD nos motores (02, 09, 10).
- **Git**: uma spec → branch `feat/<spec>` → commits por camada (conventional commits pt-BR) → **um** PR com o checklist de critérios marcado. Todo commit compila.
- **Definição de pronto**: checklist de `arquitetura.md` §10 + tasks `[x]` + critérios de aceite da spec e gerais `[x]` + verificação verde. Relatar com franqueza o que não pôde ser verificado (ex.: fluidez dos gestos em aparelho).
- **Skills do Kiro úteis**: `testing-setup`, `edge-to-edge`, `agp-9-upgrade` (KSP/Room com AGP 9), `adaptive` (teclado científico em paisagem/tablet), `kotlin-expert`.

## Decisões de projeto (registradas para não reabrir)

| Tema | Decisão | Alternativa considerada |
|---|---|---|
| DI | **Koin** (decisão do autor) | Hilt: descartado. A versão original da imagem citava Hilt e induzia LLMs a usá-lo; a imagem foi editada para Koin |
| Navegação | **Navigation Compose** com rotas tipadas, como na imagem | Navigation 3 |
| UseCase | **Só para regra compartilhada entre 2+ ViewModels**; o ViewModel usa o repositório direto | "Sempre entre ViewModel e Repository" (fluxo da imagem): descartado, gera classes de delegação pura |
| Motor | **Shunting Yard + RPN** (recomendação do documento de algoritmos) | AST: só se surgir passo a passo ou álgebra simbólica |
| Precisão | `BigDecimal` (DECIMAL128) na calculadora; `Double` nos gráficos; transcendentais via `kotlin.math` | Implementar Taylor/CORDIC: descartado pelo documento |
| Gráficos | `Canvas` do Compose, sem biblioteca externa | Vico/MPAndroidChart: não suportam bem funções arbitrárias, descontinuidades e animação de traçado |
| Módulos | `:app` único + `build-logic` | Multi-módulo: só quando houver dor (arquitetura §3.2) |
| Testes | JUnit4 (Robolectric exige); JUnit5 removido na 01 | JUnit5 + JUnit4 vintage |
