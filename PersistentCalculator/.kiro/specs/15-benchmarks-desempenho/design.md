# 15 — Benchmarks e diagnóstico de desempenho — Design

Este documento explica **como** cada benchmark mede, **o que** ele avalia em cada funcionalidade e **com quais critérios** um número é aceito, reprovado ou só registrado. O que é cada coisa está nos [requisitos](./requirements.md); a ordem de execução, nas [tarefas](./tasks.md).

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Módulos e como cada tipo de benchmark roda](#2-módulos-e-como-cada-tipo-de-benchmark-roda)
3. [Protocolo de medição e critérios](#3-protocolo-de-medição-e-critérios)
4. [Instrumentação do app](#4-instrumentação-do-app)
5. [Microbenchmarks](#5-microbenchmarks)
6. [Macrobenchmarks](#6-macrobenchmarks)
7. [Baseline Profile](#7-baseline-profile)
8. [Diagnóstico dos gargalos](#8-diagnóstico-dos-gargalos)
9. [Arquivos](#9-arquivos)
10. [Decisões](#10-decisões)
11. [Riscos](#11-riscos)

---

## 1. Visão geral

São três instrumentos, e cada um responde a uma pergunta diferente:

| Instrumento | Pergunta | Onde roda | Mede | Não diz |
|---|---|---|---|---|
| **Microbenchmark** (`:benchmark:micro`) | Quanto custa **uma operação** do código, isolada? | No aparelho, dentro de um APK de teste não depurável, com o JIT aquecido | Tempo por chamada (nanossegundos) e alocações por chamada | Se o usuário percebe: não há UI, threads concorrendo nem quadros |
| **Macrobenchmark** (`:benchmark:macro`) | O que o **usuário sente** num fluxo real? | O app de verdade, instalado como `benchmarkRelease`, controlado de fora por outro processo (UiAutomator) | Inicialização, duração e atraso de cada quadro, seções de trace | Qual linha de código custa; para isso vale o trace do Perfetto que ele grava |
| **Baseline Profile** (`:benchmark:macro` gera, `:app` embarca) | Quanto se ganha compilando **antes** o código das jornadas críticas? | Gerado no aparelho, versionado no repositório | Comparação do Macrobenchmark sem perfil e com perfil | — |

O caminho de uma medição, do comando até o documento:

```mermaid
flowchart LR
    S["scripts/benchmarks/run.sh"] --> G["Gradle: connected…AndroidTest"]
    G --> D["Aparelho físico<br/>(APK de teste + app benchmarkRelease)"]
    D --> J["JSON de resultados<br/>+ traces .perfetto-trace"]
    J --> R["benchmark-results/&lt;data&gt;_&lt;modelo&gt;/<br/>(fora do git)"]
    R --> Z["scripts/benchmarks/summarize.py<br/>+ benchmark/metas.json"]
    Z --> T["Tabelas com ✅ / ❌ / diagnóstico"]
    R --> P["Perfetto UI / trace_processor"]
    P --> A["Achados (§8)"]
    T --> Doc["docs/tecnico/05-desempenho.md"]
    A --> Doc
```

## 2. Módulos e como cada tipo de benchmark roda

### 2.1 `:benchmark:micro`

```kotlin
// benchmark/micro/build.gradle.kts
plugins { alias(libs.plugins.persistentcalculator.benchmark.micro) }

android { namespace = "com.br.persistentcalculator.benchmark.micro" }

dependencies {
    androidTestImplementation(projects.core.expression)
    androidTestImplementation(projects.feature.graph.domain)
    androidTestImplementation(projects.core.database)
    androidTestImplementation(libs.androidx.benchmark.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.runtime)
    androidTestImplementation(libs.kotlinx.coroutines.android)
}
```

O plugin `persistentcalculator.benchmark.micro`:
- aplica `com.android.library` e `androidx.benchmark`;
- define o runner `androidx.benchmark.junit4.AndroidBenchmarkRunner` e `testBuildType = "release"`, para o APK de teste **não ser depurável**;
- aplica a qualidade do projeto.

**Como um Microbenchmark roda:**

1. O Gradle instala o APK de teste (`connectedReleaseAndroidTest`). Ele contém o código medido e os benchmarks, compilados como `release`.
2. Antes de começar, a biblioteca confere o aparelho e **aborta** com erro se algo invalida o número:
   - APK depurável;
   - emulador;
   - bateria baixa;
   - perfil de energia instável;
   - (com root) clocks não travados.

   Esses erros só podem ser suprimidos no modo de verificação (§3.6).
3. Cada `@Test` chama `benchmarkRule.measureRepeated { … }`:
   - **Aquecimento:** o bloco roda repetidamente até o tempo por iteração estabilizar, ou seja, até o JIT do ART compilar o caminho quente;
   - **Medição:** a biblioteca escolhe quantas iterações cabem por amostra e coleta várias amostras;
   - **Alocações:** uma passada extra conta os objetos alocados por iteração.
4. Por teste, o resultado é o tempo (`timeNs`: mínimo, mediana, máximo, coeficiente de variação) e as alocações (`allocationCount`). Ele sai no log e num JSON em `benchmark/micro/build/outputs/connected_android_test_additional_output/`.

Formato padrão de um benchmark do projeto:

```kotlin
@RunWith(AndroidJUnit4::class)
class ExpressionEngineBenchmark {
    @get:Rule val benchmarkRule = BenchmarkRule()

    private val engine = ExpressionEngine()

    @Test
    fun evaluate_long() {
        val expression = ExpressionCorpus.LONG             // entrada fixa, determinística
        var sink = BigDecimal.ZERO
        benchmarkRule.measureRepeated {
            sink = engine.evaluate(expression).getOrThrow() // o que está dentro do bloco é medido
        }
        check(sink.signum() != 0)                           // usa o resultado: o compilador não pode descartá-lo
    }
}
```

Regras que valem para todo Microbenchmark:
- **Entradas fixas**, declaradas em objetos `…Corpus`/`…Fixtures`, com semente fixa quando há aleatoriedade.
- **Preparo fora da medição:** o que não é o objeto medido (montar fixtures, criar o banco) fica fora do bloco ou em `runWithMeasurementDisabled { }`.
- **Resultado sempre consumido** (variável lida depois, ou `BlackHole`), para o compilador não eliminar o trabalho.
- **Só API pública.** O que é `internal` nos módulos (por exemplo, `GoldenSectionSearch`) é medido pelo chamador público (`ExtremaFinder`). Nenhuma visibilidade é aberta para medir (D7).

### 2.2 `:benchmark:macro`

```kotlin
// benchmark/macro/build.gradle.kts
plugins { alias(libs.plugins.persistentcalculator.benchmark.macro) }

android {
    namespace = "com.br.persistentcalculator.benchmark.macro"
    targetProjectPath = ":app"
}

baselineProfile { useConnectedDevices = true }

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.junit)
}
```

O plugin `persistentcalculator.benchmark.macro`:
- aplica `com.android.test` e `androidx.baselineprofile`;
- liga `android.experimental.self-instrumenting`, porque o teste roda no próprio processo e controla o app de fora;
- aplica a qualidade do projeto.

**Como um Macrobenchmark roda:**

1. O plugin cria no `:app` o tipo de build **`benchmarkRelease`**:
   - copia a configuração do `release` (hoje sem R8, D4);
   - é assinado com a chave de debug, **não depurável** e `profileable`, para o sistema permitir o trace.

   O Gradle instala esse APK e o APK de teste.
2. Cada `@Test` chama `MacrobenchmarkRule.measureRepeated(...)` com:
   - `packageName`;
   - a lista de **métricas**;
   - o **modo de compilação**;
   - o **modo de inicialização**;
   - o número de **iterações**;
   - um bloco de **preparo** e um de **medição**.
3. Antes das iterações, a biblioteca aplica o modo de compilação ao app (`cmd package compile`):
   - `None`: tudo interpretado ou JIT, o pior caso, a primeira abertura sem perfil;
   - `Partial(BaselineProfileMode.Require)`: o que o usuário recebe com o perfil instalado;
   - `Full`: tudo compilado AOT, o teto teórico.
4. Em cada iteração:
   - o bloco de preparo roda **sem** medir (voltar para a tela inicial, abrir a tela certa);
   - a biblioteca liga o **trace de sistema do Perfetto**;
   - o bloco de medição roda: abrir o app, tocar, arrastar;
   - o trace para, e as métricas são **calculadas a partir do trace**.
5. O resultado traz, por métrica:
   - mínimo, mediana e máximo entre as iterações (inicialização e seções);
   - P50, P90, P95 e P99 dos quadros, mais os valores de cada quadro.

   Ele sai num JSON e num arquivo `.perfetto-trace` **por iteração**, em `benchmark/macro/build/outputs/connected_android_test_additional_output/benchmarkRelease/`.

Métricas usadas:

| Métrica | O que extrai do trace | Usada em |
|---|---|---|
| `StartupTimingMetric` | `timeToInitialDisplayMs` (TTID: do pedido de abertura ao primeiro quadro) e `timeToFullDisplayMs` (TTFD: até o app chamar `reportFullyDrawn`, que o `ReportDrawnWhen` faz) | MC-1 |
| `FrameTimingMetric` | `frameDurationCpuMs` (tempo de CPU do quadro na main e na RenderThread) e `frameOverrunMs` (quanto o quadro passou do prazo do vsync; negativo = folga; exige API 31+) | MC-2, MC-3, MC-4 |
| `TraceSectionMetric(nome, modo)` | Duração das seções `PC.*` do app (§4.2) por iteração, em modo `Sum`, `Average`, `Max` ou `Count` | Todos |

Formato padrão de um Macrobenchmark do projeto:

```kotlin
@RunWith(AndroidJUnit4::class)
class GraphGestureBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Before fun seed() = Seeder.apply(Scenario.GRAPH_3_FUNCTIONS)   // uma vez, fora das iterações (§4.3)

    @Test fun pan_pinch_partial() = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(
            FrameTimingMetric(),
            TraceSectionMetric(PerfTrace.GRAPH_SAMPLE, TraceSectionMetric.Mode.Average),
            TraceSectionMetric(PerfTrace.GRAPH_DRAW, TraceSectionMetric.Mode.Average),
        ),
        compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
        startupMode = StartupMode.WARM,
        iterations = FRAME_ITERATIONS,                          // 5
        setupBlock = { startActivityAndWait(); openGraph() },  // não medido
    ) {
        graphCanvas().run { fling(Direction.LEFT); fling(Direction.RIGHT); pinchOpen(0.5f); pinchClose(0.5f) }
        device.waitForIdle()
    }
}
```

### 2.3 Mudanças no `:app`

- **Plugin:** `androidx.baselineprofile`, na função de consumidor, com `baselineProfile(projects.benchmark.macro)`.
- **Dependências:** `androidx.profileinstaller`, para instalar o perfil fora da Play Store, e `androidx.tracing`, para as seções.
- **Instrumentação:** as mudanças de §4. A semente fica num conjunto de fontes **só dos tipos de build de benchmark** (`src/benchmark/`, ligado a `benchmarkRelease` e `nonMinifiedRelease`).
- **Perfis gerados:** `app/src/release/generated/baselineProfiles/baseline-prof.txt` e `startup-prof.txt`, versionados.

## 3. Protocolo de medição e critérios

### 3.1 Aparelho de referência

O aparelho de referência é físico, com **Android 13+ (API 33+)**:
- a API 31+ é exigida pelo `frameOverrunMs`;
- a API 33+ permite gerar o Baseline Profile sem root.

**Aparelho escolhido pelo autor: Samsung Galaxy Tab S9**, um tablet:
- **Hardware:** Snapdragon 8 Gen 2 e tela de 11" com 2560 × 1600 a até 120 Hz. Saiu de fábrica com Android 13.
- **Ficha:** a ficha abaixo confirma o modelo exato, a RAM e a versão atual do Android.
- **Root:** sem root, o `lockClocks` não existe, e o ruído é tratado pelos critérios de validade (§3.4).
- **Taxa de atualização:** fixa em **60 Hz** durante as medições, em Configurações › Tela › Suavidade de movimento › **Padrão**. Com a taxa adaptativa (até 120 Hz), o intervalo de quadro muda durante o gesto, e a taxa de *jank* não seria comparável entre rodadas nem com o M4 (60 Hz). Uma rodada extra a 120 Hz pode ser feita como diagnóstico, registrada à parte.
- **Orientação:** a natural do tablet é paisagem, como o AVD do M4 (2560 × 1600); as medições rodam em paisagem travada. A largura W = 2560 dos micro de amostragem (§5.2) é a deste aparelho.
- **Limitação:** é um aparelho topo de linha. Um custo que passa folgado nele pode não passar num celular intermediário. Por isso os micro também medem a largura de 1080 px, e o documento de resultados registra essa limitação. Um segundo aparelho, mais modesto, pode ser acrescentado depois com o mesmo protocolo.

Antes da primeira medição, o documento de resultados registra a ficha:

| Campo | Como obter |
|---|---|
| Modelo e fabricante | `getprop ro.product.model`, `ro.product.manufacturer` |
| SoC | `getprop ro.soc.model` (ou `ro.hardware`) |
| RAM | `cat /proc/meminfo` (MemTotal) |
| Android e patch | `getprop ro.build.version.release`, `ro.build.version.security_patch` |
| Taxa de atualização | `dumpsys display` (modo ativo); no Tab S9, fixada em 60 Hz pela "Suavidade de movimento: Padrão" |
| Resolução e densidade | `wm size`, `wm density` |

Todos os critérios de quadro são expressos em **intervalos de quadro** (1000 / taxa de atualização: 16,7 ms em 60 Hz, 8,3 ms em 120 Hz). Assim, a mesma meta vale em telas diferentes.

### 3.2 Preparação do aparelho (checklist do script)

1. **Modo avião** e **Não perturbe**, sem outros apps abertos (o app não usa rede).
2. Bateria **≥ 50%**, fora do modo de economia de energia, carregando ou não, **igual em todas as rodadas**.
3. Brilho fixo, rotação travada em paisagem (a orientação natural do Tab S9) e tela sem bloqueio durante a medição.
4. Samsung: sem "Otimização automática"/"Modo de jogo" durante a medição e com "Proteção da bateria" registrada no `environment.txt`, porque ela muda o carregamento e a temperatura.
5. Temperatura: `dumpsys thermalservice` com status 0 (sem limitação) antes de cada suíte, e 5 minutos de pausa entre suítes.
6. **Animações do sistema ligadas** (escala 1×): os Macrobenchmarks de quadros medem animações reais. "Remover animações" invalida o MC-2 e o MC-3.
7. Com root: `./gradlew :benchmark:micro:lockClocks`, para travar os clocks e tirar o ruído da variação de frequência. Sem root, isso não existe; a validade (§3.4) cobre o ruído.

### 3.3 Execução

```bash
PersistentCalculator/scripts/benchmarks/run.sh --all           # micro + macro, 1 rodada
PersistentCalculator/scripts/benchmarks/run.sh --macro --round 2
PersistentCalculator/scripts/benchmarks/run.sh --profile       # gera o Baseline Profile
PersistentCalculator/scripts/benchmarks/run.sh --dry-run       # emulador: cada benchmark 1 vez, sem números
python3 PersistentCalculator/scripts/benchmarks/summarize.py benchmark-results/<pasta>
```

O `run.sh`:
1. confere que há **um** aparelho e que ele não é emulador (`ro.kernel.qemu` vazio); no `--dry-run`, exige emulador;
2. grava a ficha do §3.1, o commit (`git rev-parse HEAD`) e o estado da bateria e da temperatura em `environment.txt`;
3. roda `:benchmark:micro:connectedReleaseAndroidTest` e depois `:benchmark:macro:connectedBenchmarkReleaseAndroidTest`;
4. copia os JSON e os traces para `benchmark-results/<AAAA-MM-DD>_<modelo>_r<rodada>/`. A pasta está no `.gitignore`, porque os traces têm megabytes.

Uma medição de referência são **duas rodadas completas**, em horários diferentes, com o aparelho frio.

### 3.4 Validade: quando um número vale

| # | Critério | O que fazer se falhar |
|---|---|---|
| V1 | Aparelho físico, ficha registrada | Não registrar o número |
| V2 | Preparação do §3.2 cumprida e anotada no `environment.txt` | Repetir a suíte |
| V3 | **Micro:** coeficiente de variação (`timeNs.coefficientOfVariation`) **≤ 5%** | Repetir o teste uma vez; se continuar > 5%, registrar o número marcado como **instável**, e ele não conta para meta |
| V4 | **Macro:** a mediana de cada métrica difere **≤ 10%** entre as duas rodadas | Fazer a terceira rodada e usar a mediana das três, com a marcação |
| V5 | Sem limitação térmica durante a suíte (status do `thermalservice` no começo e no fim) | Esperar esfriar e repetir |
| V6 | Mesmo commit e mesmo modo de compilação em tudo que é comparado | Não comparar |

**Comparações** (com e sem perfil, com e sem R8, antes e depois de uma correção) só contam como diferença real quando a distância entre as medianas passa da maior variação entre rodadas medida para aquela métrica. Abaixo disso, o resultado é "sem diferença mensurável".

### 3.5 Tipos de critério

Cada número da spec tem um tipo:
- **Meta (M):** limite numérico com justificativa. Não atingir não reprova build nenhum, mas **gera um achado** obrigatório (§8.3).
- **Diagnóstico (D):** medido e registrado sem limite. Serve para localizar causa (divide um custo em partes) ou para cenários de estresse em que nenhum app passaria de um limite simples.
- **Validade (V):** §3.4.

**De onde vêm as metas:**

| Base | Uso |
|---|---|
| **Orçamento do quadro**: em 60 Hz, a main e a RenderThread têm 16,7 ms juntas para um quadro | Trabalho na main por quadro (eixos, desenho, fechamentos fantasmas) recebe uma fração pequena desse orçamento, porque divide o quadro com a medição, o layout e o desenho do Compose |
| **Latência de 1 quadro**: trabalho fora da main que alimenta a tela durante um gesto (amostragem) deve terminar dentro de um intervalo, para a curva acompanhar o dedo | Amostragem |
| **Limites de percepção** (Nielsen, *Usability Engineering*, 1993; modelo RAIL): até **100 ms** a resposta parece instantânea; até **1 s** o fluxo de pensamento não se perde | Análise depois do gesto, abertura do histórico e da linhagem |
| **Android vitals** (inicialização fria ≥ 5 s, morna ≥ 2 s = excessiva) | Piso. As metas do app são bem mais apertadas, porque ele é pequeno |
| **Marco M4** (emulador: 1,15% de quadros atrasados) | A taxa de *jank* no aparelho físico não pode ser pior |

**Calibração:** as metas são **iniciais**. Na primeira medição válida, meta não atingida vira achado, nunca meta mais folgada. Mudar uma meta exige decisão do autor, registrada no histórico do `ordem-de-execucao.md` com o motivo.

### 3.6 Modo de verificação (emulador)

O `--dry-run` passa ao runner:
- `androidx.benchmark.dryRunMode.enable=true`: cada benchmark roda **uma** iteração, sem aquecimento;
- `androidx.benchmark.suppressErrors=EMULATOR`.

Ele serve para provar que os benchmarks rodam e que os seletores acham os elementos, antes de ocupar o aparelho de referência. Os números desse modo **nunca** entram em documento.

### 3.7 Critério de quadros (CQ)

Usado em todos os cenários de quadros com meta:

| # | Critério | Justificativa |
|---|---|---|
| CQ-1 | **Taxa de *jank* ≤ 1%**: quadros com `frameOverrunMs > 0`, dividido pelo total de quadros, somando as iterações | Quadro atrasado aparece como repetido (engasgo). 1% é o teto observado no M4 com a GPU do computador; o aparelho físico não pode ser pior |
| CQ-2 | **P99 de `frameOverrunMs` ≤ 1 intervalo de quadro** | No 1% pior, no máximo um quadro perdido de cada vez; perder dois ou mais seguidos é o engasgo que o usuário vê |
| CQ-D | **Diagnóstico:** P50 e P90 de `frameDurationCpuMs` | Separa as causas: com CPU abaixo do intervalo e *jank* alto, o gargalo é a GPU ou a composição (olhar `RenderThread` e `GPU completion` no trace); com CPU acima, o gargalo é a main ou a RenderThread (olhar as seções `PC.*` e o Compose) |

O `summarize.py` calcula a taxa de *jank* a partir dos valores de cada quadro no JSON.

## 4. Instrumentação do app

### 4.1 Seletores e "tela pronta"

- **`testTagsAsResourceId`:** `Modifier.semantics { testTagsAsResourceId = true }` no `Scaffold` da `MainActivity` expõe cada `testTag` de `SemanticsTags` como resource id. O UiAutomator acha `By.res("calculator_key_equals")` sem texto nem coordenada, e os mesmos nomes dos testes de UI valem nos benchmarks. Não muda o comportamento: só acrescenta um id na árvore de acessibilidade.
- **`ReportDrawnWhen`:** `ReportDrawnWhen { uiState is CalculatorUiState.Ready }` na tela da calculadora. O `Loading` dura até o DataStore ler as preferências. A TTFD mede até a calculadora ficar **utilizável**; a TTID, até o primeiro quadro, que ainda pode ser o `Loading`.

### 4.2 Seções de trace

As seções têm nomes fixos, num objeto `PerfTrace`, para o app e os benchmarks usarem a mesma constante. Ele fica em `core.common` no `:app`, e o `:benchmark:macro` declara a mesma lista, conferida por um teste que compara os dois. O prefixo `PC.` separa as seções do app das do sistema no trace.

| Seção | Onde | Thread | O que cobre |
|---|---|---|---|
| `PC.App.koin` | `PersistentCalculatorApp.onCreate`, em volta do `startKoin` | main | Custo da DI na inicialização |
| `PC.Calc.preview` | `CalculatorViewModel.evaluate`, dentro do `withContext`, em volta da chamada ao motor | Default | Prévia ao vivo: fechamentos + compilar + avaliar |
| `PC.Calc.ghostClosings` | `CalculatorViewModel.toUiState`, em volta de `engine.ghostClosings` | main | Hipótese H3 |
| `PC.Graph.sample` | `GraphPlots.sample`, do início ao fim do pedido | Default | Pedido inteiro de amostragem (todas as funções) |
| `PC.Graph.sampleFunction` | Dentro de cada `async`, em volta de `sampler.sample` | Default (uma por função) | Custo por função, em paralelo |
| `PC.Graph.analyze` | `GraphAnalysis.analyze`, em volta de `analyzer.analyze` | Default | Análise depois do gesto |
| `PC.Graph.draw` | `PlotCanvas`, no `DrawScope` das curvas (montagem dos `Path` + desenho) | main | Hipótese H5 |
| `PC.Graph.axis` | `PlotCanvas`, em volta dos dois `AxisTicks.compute` | main | Hipótese H4 |
| `PC.History.load` | `HistoryViewModel.toUiState` (mapear e agrupar por dia) | Default | Hipótese H1 |
| `PC.History.firstContent` | Seção **assíncrona**: começa na criação do `HistoryViewModel`, termina na primeira emissão `Ready` | — | Tempo até o conteúdo do histórico |
| `PC.Lineage.firstContent` | Igual, no `LineageViewModel` | — | Tempo até a linhagem |

Regra: a seção síncrona (`trace(nome) { … }`) só envolve código **sem suspensão**, porque começo e fim precisam estar na mesma thread. Por isso as seções ficam **dentro** do `withContext` e do `async`, nunca em volta deles. O que atravessa suspensão usa a seção assíncrona, com um *cookie* (D3).

Custo: com o trace desligado, cada seção é uma checagem de um booleano. A spec mede isso indiretamente: o MC-1 sem e com seções não pode ter diferença mensurável (§3.4).

### 4.3 Semente de dados

Os cenários do Macrobenchmark precisam de dados que não dá para criar pela UI dentro de um tempo razoável, como 10 000 operações ou uma cadeia de 1 000 níveis.

O app de benchmark tem um `BroadcastReceiver` **exportado** (`BenchmarkSeedReceiver`):
- existe **só** em `src/benchmark/`, que só entra nos tipos `benchmarkRelease` e `nonMinifiedRelease`;
- recebe o nome do cenário;
- grava pelos repositórios e pelo banco que o Koin já fornece, para usar o mesmo arquivo do app;
- devolve o código de resultado.

O benchmark chama:

```bash
pm clear com.br.persistentcalculator
am broadcast -n com.br.persistentcalculator/.benchmark.BenchmarkSeedReceiver --es scenario history_10k
```

O `am broadcast` **espera** o receiver terminar (`goAsync` + `setResultCode`). O `Seeder` do `:benchmark:macro` confere `result=1` e falha o teste se o cenário não foi aplicado.

| Cenário | Conteúdo (determinístico, semente fixa) |
|---|---|
| `empty` | Só o `pm clear`: primeira abertura |
| `history_1k` / `history_10k` | 1 000 / 10 000 operações espalhadas por 365 dias (20 a 40 por dia), 10% delas filhas de uma anterior |
| `lineage_deep` | Uma cadeia de profundidade 1 000 (a `MAX_LINEAGE_DEPTH` do repositório) e um nó com 100 filhas, além do `history_1k` |
| `graph_1` / `graph_3` / `graph_6` | Funções gravadas no `graph.db` e viewport padrão no DataStore. 1: `sin(x)`; 3: `sin(x)`, `x^2-4`, `tan(x)` (as do M4); 6: as 3 mais `1/x`, `sqrt(x)` e `sin(1/x)` |
| `graph_6_analysis` | `graph_6` com a alternância **Analisar** ligada |

A semente roda **uma vez por classe de teste** (`@Before`), fora das iterações. Os cenários só leem, exceto o `=` do MC-2, que acrescenta uma operação por iteração e não pesa.

Prova de que a semente não vai para o usuário: a task 2 confere que nenhuma classe `…benchmark…` aparece nas classes do APK `release` (`apkanalyzer dex packages`).

## 5. Microbenchmarks

Todos rodam em `:benchmark:micro`, com as regras do §2.1. Para cada grupo: o que mede, por que, as entradas e os critérios.

### 5.1 MB-E — Motor de expressões (`ExpressionEngineBenchmark`)

**Por que medir:** o motor roda a cada tecla (prévia ao vivo), no `=`, na validação das funções do gráfico e milhares de vezes por quadro na amostragem (`evaluateDouble`).

**Corpus** (`ExpressionCorpus`, fixo):

| Id | Expressão | Representa |
|---|---|---|
| C1 | `12+34×5` | Conta comum |
| C2 | `sin(30)+ln(2)^2÷√(16)` | Modo científico |
| C3 | 200 tokens gerados: `(1+2)×3−4÷5+…` repetido | Expressão longa (pior caso realista de digitação) |
| C4 | 50 níveis de parênteses: `((((…1+1…))))` | Aninhamento profundo (pilha do Shunting Yard) |
| C5 | C3 sem os 10 últimos `)` | Fechamentos fantasmas a completar |
| G1 | `x^3-2x+1` | Polinômio do gráfico |
| G2 | `tan(x)` | Função com polos |
| G3 | `sin(1/x)` | Composição |

**Benchmarks e critérios:**

| # | Mede | Entradas | Tipo | Critério | Justificativa |
|---|---|---|---|---|---|
| E-1 | `compile(texto)`: normalizar, lexer, validação, Shunting Yard, RPN | C1–C4 | M (C3), D (resto) | C3 ≤ **200 µs** | Parte da prévia; isola o custo de análise sintática |
| E-2 | `evaluate(texto)`: o caminho da prévia ao vivo, de texto a `BigDecimal` | C1–C4 | M | C1, C2 ≤ **100 µs**; C3, C4 ≤ **1 ms** | Roda fora da main a cada tecla, com a anterior cancelada; 1 ms é menos de 1% do intervalo entre teclas de quem digita rápido (~100 ms) |
| E-3 | `CompiledExpression.evaluate` (`BigDecimal`), já compilada | C1–C4 | D | — | E-2 menos E-3 = custo da compilação; mostra onde está o peso |
| E-4 | `missingClosings` | C5 | M | ≤ **100 µs** | Roda **na main** a cada emissão de estado (H3); 100 µs = 0,6% do quadro de 60 Hz |
| E-5 | `evaluateDouble(x)` por chamada, com `x` variando num vetor fixo | G1–G3 | D (tempo), **M (alocação)** | **0 alocações** por chamada | A amostragem chama isso até 8·W vezes por função por quadro; alocação nesse laço vira coleta de lixo durante o gesto (H8). Hoje se esperam 2 (`DoubleArray` dos valores e da pilha) |
| E-6 | `BigDecimal` contra `Double` | C2 | D | — | Custo relativo da precisão decimal |

### 5.2 MB-S — Amostragem do gráfico (`FunctionSamplerBenchmark`)

**Por que medir:** a amostragem roda a cada mudança de viewport durante o gesto, numa `async` por função. Ela decide se a curva acompanha o dedo.

**Entradas:**
- O viewport é o `Viewport.standard` com a razão de aspecto da tela, expandido em **25% de cada lado**, e a largura em pixels multiplicada por **1,5**, exatamente como o `GraphPlots` faz (`SAMPLING_MARGIN`). O benchmark repete essa conta numa função comentada, citando o arquivo de origem.
- As larguras são W = **1080** px (celular, 1080 × 2340) e W = **2560** px (tablet, 2560 × 1600, o AVD do M4).
- As funções são as da tabela do [doc 03 §3.9](../../../docs/tecnico/03-desenho-dos-graficos.md): `sin(x)`, `x^2-4`, `tan(x)`, `1/x`, `sqrt(x)`, `ln(x)`, `abs(x)/x` deslocado 0,317 e `sin(1/x)`.
- A função passada ao amostrador é a mesma do app: `{ x -> compiled.evaluateDouble(x, angleMode) }`.

| # | Mede | Tipo | Critério | Justificativa |
|---|---|---|---|---|
| S-1 | `sample()` por função e largura | M (D para `sin(1/x)`) | ≤ **4 ms** em 1080; ≤ **8 ms** em 2560 | Com uma `async` por função e 4+ núcleos, a latência do pedido é a da função mais lenta. Metade de um quadro deixa folga para o despacho e o desenho, e a curva nova fica pronta dentro de um quadro. `sin(1/x)` esgota o orçamento de pontos de propósito: estresse |
| S-2 | Conjunto do M4 (`sin`, `x^2-4`, `tan`) em sequência, 2560 | M | soma ≤ **16,7 ms** | Pior caso sem paralelismo (um núcleo livre): mesmo assim a curva sai em um quadro |
| S-3 | Custo por avaliação dentro do amostrador = S-1 ÷ avaliações | D | — | As avaliações vêm de uma passada não medida com um contador; devem bater com o doc 03 §3.9. Comparado ao E-5, mostra o custo do próprio amostrador (detector, bissecção, segmentos). Acima de 50% do E-5, vira achado |
| S-4 | Alocações por `sample()` | D | — | Com H8, esperam-se ~4 por avaliação: os 2 arrays do E-5 mais o *boxing* de `x` e do resultado, porque a função é `(Double) -> Double`. Esse número dimensiona a correção |

### 5.3 MB-A — Análise e eixos (`FunctionAnalyzerBenchmark`, `AxisTicksBenchmark`)

**Por que medir:**
- a análise roda 300 ms depois que o gesto para, e o usuário espera os pontos aparecerem;
- os eixos rodam **na main** a cada quadro.

**Entradas:** viewport padrão de celular; conjuntos de 1 função (`x^3-3x`), 3 funções (as do M4) e 6 funções (as do cenário `graph_6`).

| # | Mede | Tipo | Critério | Justificativa |
|---|---|---|---|---|
| A-1 | `FunctionAnalyzer.analyze` | M | 1 função ≤ **20 ms**; 3 ≤ **50 ms**; 6 ≤ **100 ms** | Somados aos 300 ms de espera, os pontos aparecem em ≤ 400 ms depois de soltar o dedo: abaixo de 1 s (fluxo), e a análise em si ≤ 100 ms (instantâneo) |
| A-2 | Cada buscador isolado (`RootFinder`, `ExtremaFinder`, `IntersectionFinder`) para `sin(x)` e `cos(x)` em [−15, 15] | D | — | Divide o A-1: qual buscador domina |
| A-3 | Granularidade do cancelamento: o maior intervalo entre duas chamadas a `checkCancelled` durante o `analyze` de 6 funções, medido com relógio monotônico no próprio callback | M | ≤ **50 ms** | Uma análise obsoleta libera a CPU em até 50 ms; acima disso, compete com a amostragem do gesto seguinte |
| A-4 | `ValueTableBuilder.build` com 200 linhas × 6 funções | D | — | Roda ao abrir a folha da tabela; registrado para comparação |
| A-5 | `AxisTicks.compute`, x e y, num viewport fixo | M | ≤ **20 µs** para os dois eixos | Roda na main a cada quadro, no `PlotCanvas` e no ViewModel (H4); 20 µs = 0,1% do quadro |

### 5.4 MB-D — Banco (`OperationDaoBenchmark`)

**Por que medir:**
- o histórico carrega **todas** as operações com o número de filhas numa consulta só;
- a linhagem sobe uma cadeia com uma CTE recursiva;
- o `=` grava.

São esses números que dizem se o app aguenta anos de uso.

**Entradas:**
- banco **em arquivo** (`Room.databaseBuilder` no `cacheDir`, apagado no fim), igual ao app, com o *journal* padrão;
- o mesmo conjunto em memória, para comparar;
- dados gerados por `OperationFixtures` com semente fixa: N = 1 000 e 10 000, mesma distribuição da semente `history_*` (§4.3), uma cadeia de profundidade 1 000 e um nó com 100 filhas.

| # | Mede | Tipo | Critério | Justificativa |
|---|---|---|---|---|
| D-1 | `insert` de uma operação com N = 10 000 já gravadas (o `=`) | M | ≤ **5 ms** | Fora da main, mas o `=` grava e os observadores reagem; 5 ms não atrasa nada visível |
| D-2 | `observeAllWithChildCount().first()` | M | N = 1 000 ≤ **50 ms**; N = 10 000 ≤ **300 ms**; razão t(10 000) ÷ t(1 000) ≤ **12** | É a carga do histórico (H1, H2). A razão ≈ 10 indica custo linear; acima de 12, o `LEFT JOIN … GROUP BY` cresce mais que linear |
| D-3 | `getLineage(id, 1000)` nas profundidades 10, 100 e 1 000 | M | 1 000 níveis ≤ **20 ms** | Abre a tela da linhagem; deve ser linear na profundidade (índice em `id`, chave primária) |
| D-4 | `getChildren` de um nó com 100 filhas | M | ≤ **5 ms** | Troca de ramo na linhagem (índice `parent_id`) |
| D-5 | `deleteAll` com N = 10 000 | D | — | "Limpar tudo"; raro |
| D-6 | D-1 a D-3 em memória contra em arquivo | D | — | Separa o custo de E/S do custo de SQL |

As consultas com `Flow` são medidas com `runBlocking { dao.…().first() }`, que inclui o custo da corrotina. O D-6 mostra que esse custo é desprezível perto da consulta.

## 6. Macrobenchmarks

Todos rodam em `:benchmark:macro` contra o `benchmarkRelease` (§2.2), com a semente do §4.3. Para cada cenário: o roteiro, as métricas e os critérios.

Padrões:
- **Iterações:** 10 em inicialização, 5 em quadros. Cada iteração de quadros tem centenas de quadros.
- **Compilação:** `Partial(Require)`, que é o que o usuário recebe, salvo quando o cenário compara modos.
- **Seletores:** sempre `By.res(SemanticsTags…)`.
- **Esperas:** com `device.wait(Until…, timeout)`. Nunca `Thread.sleep`, exceto o intervalo do toque duplo.

### 6.1 MC-1 — Inicialização (`StartupBenchmark`)

**Roteiro:**
- **Preparo:** `pressHome()`;
- **Medição:** `startActivityAndWait()`, que espera o primeiro quadro, mais a espera pelo `reportFullyDrawn`.
- **Matriz:** `COLD` (processo morto) × `WARM` (processo vivo, Activity recriada) × compilação `None` / `Partial(Require)` / `Full` × semente `empty` / `history_10k`.

**Métricas:** `StartupTimingMetric` (TTID e TTFD) e `TraceSectionMetric(PC.App.koin, Sum)`.

| # | Critério | Tipo | Valor | Justificativa |
|---|---|---|---|---|
| ST-1 | TTFD fria, `Partial`, mediana | M | ≤ **1 000 ms** | App pequeno, sem rede; muito abaixo do limite "excessivo" do Android vitals (5 s) |
| ST-2 | TTFD morna, `Partial`, mediana | M | ≤ **300 ms** | Volta ao app parece imediata |
| ST-3 | TTID fria com perfil ÷ sem perfil (`Partial` ÷ `None`), medianas | M | ≤ **0,90** | Critério de aceite do Baseline Profile (R5.3) |
| ST-4 | TTFD fria `history_10k` ÷ `empty` | M | ≤ **1,05** | A calculadora não pode ficar mais lenta para abrir com o histórico grande; ela não deve ler o histórico ao abrir |
| ST-5 | `PC.App.koin` e `Full` ÷ `Partial` | D | — | Peso da DI; quanto do teto de compilação o perfil já captura |

### 6.2 MC-2 — Calculadora (`CalculatorTypingBenchmark`)

**Roteiro:**
- **Semente:** `empty`.
- **Preparo:** abrir o app, abrir o painel científico, limpar o visor.
- **Medição:**
  1. Digitar, tecla a tecla, `sin(30)+ln(2)×(3+4)÷(5−1)`, repetida até **60 teclas**, com os parênteses deixados abertos de propósito no fim (fechamentos fantasmas).
  2. Tocar `=`.
  3. Abrir e fechar o painel científico 3 vezes.
  4. Trocar o tema 2 vezes (revelação circular).

**Métricas:** `FrameTimingMetric`, `TraceSectionMetric(PC.Calc.preview, Average e Max)` e `TraceSectionMetric(PC.Calc.ghostClosings, Average e Count)`.

| # | Critério | Tipo | Valor | Justificativa |
|---|---|---|---|---|
| CA-1 | CQ-1 e CQ-2 (§3.7) | M | — | Digitar e animar o painel e o tema sem engasgo |
| CA-2 | `PC.Calc.ghostClosings`, média | M | ≤ **0,1 ms** | Confirma o E-4 no app real (main) |
| CA-3 | `PC.Calc.preview`, média e máximo | D | — | Confirma o E-2 com a concorrência real; se o máximo passar de 16,7 ms, a prévia pode chegar um quadro depois da tecla |
| CA-4 | CQ-D durante a troca de tema | D | — | A revelação circular tira uma foto da tela (`GraphicsLayer`); mostra se o custo está na CPU ou na GPU |

### 6.3 MC-3 — Gráfico (`GraphGestureBenchmark`, `GraphAnalysisBenchmark`)

**Roteiro de gestos** (semente `graph_1`, `graph_3` ou `graph_6`, com a análise desligada):
- **Preparo:** abrir o app e o gráfico; esperar o `graph_canvas` e o fim da animação de revelação (800 ms).
- **Medição:**
  1. 5 arrastos com inércia (`fling`), alternando esquerda, direita, cima e baixo.
  2. 3 pinças (`pinchOpen` e `pinchClose`, 50%). O UiAutomator injeta multitoque de verdade, o que o `adb input` do M4 não fazia.
  3. 2 toques duplos no centro, com intervalo menor que `ViewConfiguration.getDoubleTapTimeout()`. O teste confere que a escala do eixo mudou. Se o toque duplo não for confiável no aparelho, usa-se o botão `graph_zoom_in`, que passa pelo mesmo caminho de animação, e o desvio fica registrado.
- **Compilação:** `Partial` e `None` no `graph_3`, para medir o efeito do perfil nos gestos.

**Roteiro da análise** (semente `graph_6_analysis`):
- **Medição:** 3 arrastos curtos, cada um seguido de uma espera pelo fim da análise: os marcadores aparecem; seletor da lista de pontos ou esperar a seção terminar.

**Métricas:**
- `FrameTimingMetric`;
- `TraceSectionMetric` em:
  - `PC.Graph.sample` (Average, Max, Count);
  - `PC.Graph.sampleFunction` (Max);
  - `PC.Graph.draw` (Average, Max);
  - `PC.Graph.axis` (Average);
  - `PC.Graph.analyze` (Max).

| # | Critério | Tipo | Valor | Justificativa |
|---|---|---|---|---|
| GR-1 | CQ-1 e CQ-2 com 1 e 3 funções | M | — | O cenário do M4, agora no aparelho e com pinça real |
| GR-2 | CQ com 6 funções | D | — | Estresse (`sin(1/x)` esgota o orçamento de pontos); orienta as correções |
| GR-3 | `PC.Graph.draw`, média, 3 funções | M | ≤ **4 ms** | Trabalho da main por quadro; deixa ~75% do quadro para o resto do Compose e para a RenderThread (H5) |
| GR-4 | `PC.Graph.axis`, média | M | ≤ **0,05 ms** | Confirma o A-5 no app real (H4) |
| GR-5 | `PC.Graph.sample`, média, 3 funções | M | ≤ **16,7 ms** | A curva fica no máximo um quadro atrás do dedo |
| GR-6 | Pedidos de amostragem concluídos ÷ quadros do gesto | D | — | `Count(PC.Graph.sample)` só conta os pedidos que terminaram, porque o `collectLatest` cancela os outros; abaixo de 1 significa a curva atrasada em relação ao viewport |
| GR-7 | `PC.Graph.analyze`, máximo, 6 funções | M | ≤ **100 ms** | Confirma o A-1 no app real |
| GR-8 | Gestos `None` ÷ `Partial` | D | — | Efeito do perfil fora da inicialização |

### 6.4 MC-4 — Histórico e cadeias (`HistoryBenchmark`, `LineageBenchmark`)

**Roteiro do histórico** (semente `history_1k` ou `history_10k`):
- **Preparo:** abrir o app na calculadora.
- **Medição:**
  1. Tocar `calculator_toolbar_history` e esperar o `history_list`.
  2. 5 flings para baixo e 5 para cima.
  3. Abrir o detalhe de um item e fechar.

**Roteiro da linhagem** (semente `lineage_deep`):
- **Preparo:** abrir o histórico e rolar até o nó mais profundo da cadeia. O nó é o primeiro da lista, por ser o mais recente.
- **Medição:**
  1. Abrir o detalhe e tocar `history_detail_lineage`.
  2. Esperar o `lineage_list`.
  3. Fling até a raiz.
  4. Trocar de ramo 3 vezes no nó com 100 filhas.

**Métricas:**
- `TraceSectionMetric` em `PC.History.firstContent` (First), `PC.History.load` (Sum, Count) e `PC.Lineage.firstContent` (First);
- `FrameTimingMetric`.

| # | Critério | Tipo | Valor | Justificativa |
|---|---|---|---|---|
| HI-1 | `PC.History.firstContent`, mediana | M | 1 000 ≤ **100 ms**; 10 000 ≤ **500 ms** | Instantâneo no uso comum; abaixo de meio segundo para quem tem anos de histórico |
| HI-2 | Razão 10 000 ÷ 1 000 do HI-1 | M | ≤ **12** | Mesmo critério de escala do D-2, agora com o mapeamento e o agrupamento por dia |
| HI-3 | CQ-1 e CQ-2 na rolagem com 10 000 | M | — | Rolagem fluida com a lista grande |
| HI-4 | `PC.History.load`: soma e número de execuções durante o roteiro | D | — | Mostra se abrir o detalhe ou selecionar um item **reagrupa a lista inteira** (H1) |
| HI-5 | `PC.Lineage.firstContent`, profundidade 1 000 | M | ≤ **200 ms** | Navegação para outra tela; perto do instantâneo |
| HI-6 | CQ na rolagem da linhagem e na troca de ramo | D | — | Linha do tempo com 1 000 nós |

## 7. Baseline Profile

**O que é:** uma lista de classes e métodos que o ART compila AOT na instalação, sem esperar o JIT descobrir que são quentes. O **perfil de inicialização** (*startup profile*) também orienta o R8 a ordenar o DEX, para o código da abertura ficar junto. O ganho aparece sobretudo nas primeiras execuções e na inicialização fria.

**Geradores** (`:benchmark:macro`, pacote `.profile`), com `BaselineProfileRule.collect(packageName, includeInStartupProfile = …)`:

| Gerador | Jornada | Vai para o perfil de inicialização? |
|---|---|---|
| `StartupProfileGenerator` | Abrir o app até a calculadora pronta | Sim |
| `CalculatorProfileGenerator` | Digitar o roteiro do MC-2, `=`, painel científico, trocar o tema | Não |
| `GraphProfileGenerator` | Abrir o gráfico com `graph_3`, arrastar, pinçar, ligar a análise | Não |
| `HistoryProfileGenerator` | Abrir o histórico com `history_1k`, rolar, abrir a linhagem | Não |

**Como gerar:**
- O comando é `./gradlew :app:generateReleaseBaselineProfile`, ou `run.sh --profile`. Ele instala o `nonMinifiedRelease`, roda os geradores e grava `baseline-prof.txt` e `startup-prof.txt` em `app/src/release/generated/baselineProfiles/`. Os arquivos são versionados.
- **Regerar** quando uma jornada crítica mudar (tela nova, troca de biblioteca de UI) e antes de cada medição de referência, no mesmo commit.

**Instalação:** o `profileinstaller` grava o perfil na primeira abertura, quando o APK não veio da Play Store. É o caso deste projeto, distribuído por APK.

**Critérios de aceite do perfil (R5.3):**
- ST-3 ≤ 0,90;
- nenhum cenário de quadros (CA-1, GR-1, HI-3) pior com `Partial` do que com `None`, além da variação entre rodadas (§3.4).

O tamanho dos dois arquivos (linhas) fica registrado.

**Experimento R8 (R5.4):**
- O que muda: um tipo de build temporário, `benchmarkMinified`, igual ao `benchmarkRelease` com `isMinifyEnabled = true`.
- O que se mede: o MC-1 (`COLD`, `Partial`) e o MC-3 (`graph_3`), comparados com o `benchmarkRelease`.
- O que sai: o ganho e as regras de keep necessárias, documentados como proposta P-R8.
- O que não muda: o `release` do app. Ligar o R8 é decisão do autor, depois de ver o número.

## 8. Diagnóstico dos gargalos

### 8.1 Método

Para cada cenário com meta não atingida, ou com custo dominante num diagnóstico:

1. **Abrir o trace** da iteração mediana (`.perfetto-trace`) na Perfetto UI (ui.perfetto.dev, que lê o arquivo localmente, sem enviá-lo).
2. **Localizar a thread:**
   - `main` (UI);
   - `RenderThread`;
   - `DefaultDispatcher-worker-*` (amostragem, análise, prévia);
   - `arch_disk_io_*` (Room).
3. **Medir as seções `PC.*`** e o que está embaixo delas:
   - `Recomposer:recompose`;
   - `Compose:measure`, `Compose:layout`, `Compose:draw`;
   - `Choreographer#doFrame`;
   - `DrawFrame`.
4. **Procurar as causas clássicas:**
   - **Coleta de lixo:** fatias `HeapTaskDaemon` e `GC` durante o gesto; corresponde ao S-4 e ao E-5.
   - **Contenção de trava:** `Lock contention on …`.
   - **E/S na main**.
   - **JIT:** `JIT compiling` durante o gesto, que some com o perfil.
   - **Binder**.
5. **Quantificar com SQL** (`trace_processor`), para o achado ter número e não só uma figura. Exemplo:

```sql
-- Tempo total e máximo de cada seção do app por thread
SELECT s.name, t.name AS thread, COUNT(*) AS n,
       SUM(s.dur) / 1e6 AS total_ms, MAX(s.dur) / 1e6 AS max_ms
FROM slice s
JOIN thread_track tt ON s.track_id = tt.id
JOIN thread t USING (utid)
WHERE s.name LIKE 'PC.%'
GROUP BY s.name, t.name
ORDER BY total_ms DESC;
```

### 8.2 Hipóteses da leitura do código

São o ponto de partida. Cada uma é confirmada ou descartada **com número** (R7.3).

| # | Hipótese | Onde | Decidida por |
|---|---|---|---|
| H1 | O histórico carrega a lista inteira, sem paginação, e o `toUiState` reagrupa por dia **todas** as operações a cada mudança de seleção ou exclusão (`combine` de 4 fluxos) | `HistoryViewModel`, `HistorySectionMapper` | HI-1, HI-4, D-2 |
| H2 | `observeAllWithChildCount` (`LEFT JOIN … GROUP BY`) cresce mais que linear | `OperationDao` | D-2 (razão), HI-2 |
| H3 | `ghostClosings` roda **na main** em todo `toUiState`, relendo a expressão inteira | `CalculatorViewModel` | E-4, CA-2 |
| H4 | `AxisTicks.compute` roda na main **a cada quadro** no `PlotCanvas`, e de novo no ViewModel | `PlotCanvas`, `GraphViewModel` | A-5, GR-4 |
| H5 | Os `Path` das curvas são reconstruídos a cada desenho, com custo proporcional aos pontos (até 8·W por função) | `PlotCanvas` ([doc 03 §9](../../../docs/tecnico/03-desenho-dos-graficos.md), item 6) | GR-3 |
| H6 | Trabalho repetido no domínio dos gráficos: o ponto médio é avaliado duas vezes quando o detector acusa quebra, e a grade de amostras é calculada duas vezes por função na análise | `FunctionSampler`, `FunctionAnalyzer` | S-3, A-2 |
| H7 | O `release` sem R8 deixa o código sem otimização (inlining e remoção de código morto do Compose e do Kotlin) | `app/build.gradle.kts` | Experimento R8 (§7) |
| H8 | Cada `evaluateDouble(x)` aloca dois `DoubleArray`, e a função de amostragem, do tipo `(Double) -> Double`, encaixota `x` e o resultado: ~4 objetos por avaliação, milhares por quadro | `CompiledExpression`, `DoubleRpnEvaluator`, `RealFunction` | E-5, S-4, GC no trace do MC-3 |

### 8.3 Formato do achado

Cada achado tem um id `AC-nn`, diferente dos ids dos benchmarks (`A-1` é análise; `AC-1` é achado).

```markdown
#### AC-07 — Amostragem aloca 4 objetos por avaliação (H8 confirmada)
- **Cenário e métrica:** S-4 `tan(x)` 2560 px: 34 512 alocações por `sample()`; E-5: 2 por avaliação.
  MC-3 `graph_3`: 41 fatias de GC durante os gestos, 3 delas dentro de quadros atrasados.
- **Meta:** E-5 = 0 alocações → **não atingida**.
- **Evidência:** trace `…/graph_3_partial_iter3.perfetto-trace`, thread `HeapTaskDaemon`, consulta SQL anexa.
- **Causa:** `DoubleArray` por chamada em `CompiledExpression.evaluateDouble` e `DoubleRpnEvaluator.evaluate`;
  *boxing* do `RealFunction = (Double) -> Double`.
- **Correção proposta:** pilha e vetor de variáveis reaproveitados por instância (o amostrador usa uma por `async`);
  `fun interface RealFunction { fun invoke(x: Double): Double }` para chamar sem *boxing*.
- **Ganho esperado:** S-1 −20% a −40% e GC fora dos gestos. A confirmação vem do MC-3 depois da correção.
- **Onde corrigir:** spec ou PR próprio, medido com esta infraestrutura.
```

O exemplo é ilustrativo: os números reais saem da medição.

### 8.4 Documento de resultados (`docs/tecnico/05-desempenho.md`)

1. **Resumo:** as metas atingidas e as não atingidas, e os 3 achados de maior impacto.
2. **Aparelho e ambiente:** a ficha do §3.1, os commits e as datas das rodadas.
3. **Método:** um resumo do §2 e do §3, com link para esta spec.
4. **Resultados**, um bloco por grupo (MB-E, MB-S, MB-A, MB-D, MC-1 a MC-4): tabela com número, mediana, variação, meta e status (✅ / ❌ / D / instável).
5. **Baseline Profile:** com e sem perfil, tamanhos e o critério de aceite.
6. **Experimento R8.**
7. **Hipóteses H1 a H8:** confirmada ou descartada, com o número que decide.
8. **Achados**, no formato do §8.3, ordenados por impacto.
9. **Como reproduzir:** os comandos do §3.3.
10. **Limitações da medição:** um aparelho só, sem root ou com root, a taxa de atualização usada.

## 9. Arquivos

| Arquivo | Novo ou alterado |
|---|---|
| `gradle/libs.versions.toml` | Alterado: `benchmark`, `baselineprofile`, `profileinstaller`, `uiautomator`, `tracing`; plugins `androidx.benchmark` e `androidx.baselineprofile` |
| `settings.gradle.kts` | Alterado: `:benchmark:micro` e `:benchmark:macro` |
| `build-logic/…/BenchmarkMicroConventionPlugin.kt`, `BenchmarkMacroConventionPlugin.kt` | Novos |
| `benchmark/micro/**` | Novo: benchmarks MB-E, MB-S, MB-A e MB-D, mais `ExpressionCorpus`, `PlotFixtures` e `OperationFixtures` (estas reaproveitadas das `testFixtures` do `:core:database`, spec 14) |
| `benchmark/macro/**` | Novo: MC-1 a MC-4, geradores de perfil, `Seeder`, `Selectors`, `PerfTrace` (cópia conferida) |
| `benchmark/metas.json` | Novo: as metas desta spec, em formato que o `summarize.py` lê |
| `app/build.gradle.kts` | Alterado: plugin `baselineprofile`, `profileinstaller`, `tracing`, fonte `src/benchmark/` |
| `app/src/benchmark/**` | Novo: `BenchmarkSeedReceiver`, cenários e manifesto que declara o receiver |
| `app/src/release/generated/baselineProfiles/*.txt` | Novos (gerados) |
| `core/common/PerfTrace.kt` e os pontos de §4.2 | Novo e alterados |
| `MainActivity.kt` (`testTagsAsResourceId`), `CalculatorScreen.kt` (`ReportDrawnWhen`) | Alterados |
| `scripts/benchmarks/run.sh`, `summarize.py` | Novos |
| `.gitignore` | `benchmark-results/` |
| `.github/workflows/ci-validation.yml`, `.githooks/pre-push` | Compilam os módulos de benchmark e o `benchmarkRelease` |
| `docs/tecnico/05-desempenho.md` | Novo (resultado) |
| `README.md`, `docs/tecnico/03` §8, `docs/build-logic.md` | Alterados: links e comandos |

## 10. Decisões

| # | Decisão | Alternativa descartada | Por quê |
|---|---|---|---|
| D1 | **Um módulo** `:benchmark:macro` para Macrobenchmarks e geradores de perfil | `:baselineprofile` separado | Os dois usam o mesmo `com.android.test`, os mesmos seletores e a mesma semente; um módulo a menos para manter |
| D2 | Semente por **broadcast exportado só nos builds de benchmark** | Digitar pela UI; `run-as` com banco pronto; arquivo de banco no `assets` | Digitar 10 000 operações levaria horas; `run-as` exige app depurável (o `benchmarkRelease` não é); banco no `assets` iria para o APK do usuário. O receiver usa o próprio código do app (mesmo schema) e não existe no `release` |
| D3 | Seções com **nomes fixos e prefixo `PC.`** num objeto compartilhado; síncronas só sem suspensão | Nomes soltos no código | Um nome digitado errado no benchmark mediria zero em silêncio; o teste de conferência pega isso |
| D4 | `benchmarkRelease` **igual ao `release`** (sem R8); R8 como experimento | Ligar o R8 já | Medir o que o usuário recebe hoje; o efeito do R8 fica separado e decidido com número |
| D5 | **Sem gate de regressão** | Reprovar o build acima de X% | Decisão do autor; exige o mesmo aparelho sempre ligado à CI |
| D6 | **Correções fora desta spec** | Corrigir junto | Cada correção é medida antes e depois, isolada; misturar esconde qual mudança deu o ganho |
| D7 | Micro mede **só a API pública** | Abrir visibilidade (`@VisibleForTesting public`) | A arquitetura prefere `internal`; o custo dos internos aparece pelos chamadores, que é o que o app usa |
| D8 | Entradas **determinísticas** (corpus fixo, semente fixa) | Dados aleatórios a cada rodada | Rodadas e versões comparáveis |
| D9 | Larguras 1080 e 2560 px | Só a do aparelho de referência | 1080 representa celulares; 2560 é o tablet do M4 e o pior caso de pontos |

## 11. Riscos

| Risco | Mitigação |
|---|---|
| `androidx.benchmark` 1.5.0 ou `baselineprofile` incompatível com o AGP 9.5.3 | A task 1 valida com módulos vazios antes de escrever benchmarks. Se falhar, consultar o autor (1.6.0 alpha ou esperar), sem rebaixar o AGP |
| `TraceSectionMetric` não ler seções assíncronas | Validar no `--dry-run` da task 7. Alternativa: seção síncrona `PC.History.load` mais quadros, e o tempo até o conteúdo medido no trace por SQL |
| `pm clear` desfazer a compilação aplicada | A semente roda no `@Before`, **antes** do `measureRepeated`, que aplica a compilação depois. A task 7 confere com `dumpsys package dexopt` |
| O JSON não trazer o valor de cada quadro | Calcular a taxa de *jank* pelo trace (`actual_frame_timeline_slice`, coluna `jank_type`) no `summarize.py` |
| Aparelho sem Android 13 | Com Android 12 (API 31), o perfil exige root; sem root, gerar o perfil no emulador API 33 e medir no aparelho, registrando o desvio |
| Toque duplo pelo UiAutomator não confiável | Botão `graph_zoom_in`, que passa pelo mesmo caminho de animação, com registro (§6.3) |
| API do `androidx.tracing` 2.0 diferente da 1.x | A task 2 confere os nomes (`trace {}`, seção assíncrona) na versão usada |
