# 11 — Plotagem interativa — Design

## Pacotes

```
core/designsystem/theme/   PlotPalette.kt (6 cores claro/escuro)
feature/graph/
├── presentation/
│   ├── state/             GraphUiState.kt, FunctionInputUi.kt, PlotUi.kt, TraceUi.kt
│   ├── event/             GraphUiEvent.kt
│   ├── effect/            GraphUiEffect.kt
│   ├── viewmodel/         GraphViewModel.kt
│   ├── screen/            GraphScreen.kt (GraphScreen + GraphContent)
│   └── component/         PlotCanvas.kt, PlotGestures.kt, AxisLayer.kt, CurveLayer.kt, TraceOverlay.kt,
│                          FunctionInputList.kt, FunctionInputRow.kt, InsertChips.kt, ZoomControls.kt
├── navigation/            GraphNavigation.kt (graphDestination)
└── di/                    GraphModule.kt (val graphModule; registrado em app.AppModules)
```

```kotlin
// di/GraphModule.kt
val graphModule = module {
    factory { FunctionDefinitionParser() }
    factory { DiscontinuityDetector() }
    factory { FunctionSampler(get()) }
    viewModel {
        GraphViewModel(
            savedStateHandle = get(),
            parser = get(),
            engine = get(),
            sampler = get(),
            defaultDispatcher = get(named(DispatcherNames.DEFAULT)),
            mainDispatcher = get(named(DispatcherNames.MAIN)),
        )
    }
}
```

O `GraphViewModel` compila cada função (`parser` + `engine.compile`) e amostra as visíveis em paralelo (`coroutineScope { visíveis.map { async(defaultDispatcher) { sampler.sample(it, viewport.expandedBy(0.25), w, h) } } }`). `Viewport.expandedBy(fraction)` (margem de 25% para o arraste não mostrar borda vazia) entra no domínio da 10 como função pura, com teste.

## Estado

```kotlin
sealed class GraphUiState {
    data class Ready(
        val functions: List<FunctionInputUi>,       // até 6
        val viewport: Viewport,
        val plots: List<PlotUi>,                    // amostras por função visível e válida
        val axis: AxisUi,                           // ticks x/y
        val trace: TraceUi?,                        // cursor de leitura ativo
        val angleMode: AngleMode,
    ) : GraphUiState()
}
data class FunctionInputUi(val id: String, val text: String, val colorIndex: Int, val isVisible: Boolean,
                           val error: ExpressionError?, val revision: Int)   // revision sobe a cada compilação válida → dispara a animação
data class PlotUi(val functionId: String, val colorIndex: Int, val revision: Int, val segments: List<PlotSegment>)
data class TraceUi(val x: Double, val values: List<TraceValueUi>)          // (functionId, label, y: Double)
```

Não há `Loading`: o estado inicial é `Ready` com uma função de exemplo vazia e o viewport padrão (ou o restaurado).

## Eventos e efeitos

```kotlin
sealed interface GraphUiEvent {
    sealed interface FunctionEvent : GraphUiEvent {
        data object AddClicked : FunctionEvent
        data class TextChanged(val id: String, val text: String) : FunctionEvent
        data class InsertSnippet(val id: String, val snippet: String) : FunctionEvent
        data class VisibilityToggled(val id: String) : FunctionEvent
        data class RemoveClicked(val id: String) : FunctionEvent
    }
    sealed interface ViewportEvent : GraphUiEvent {
        data class CanvasSized(val widthPx: Int, val heightPx: Int) : ViewportEvent
        data class Transformed(val panPx: Offset, val zoom: Float, val centroidPx: Offset) : ViewportEvent
        data class AnimationFrame(val viewport: Viewport) : ViewportEvent       // quadros de animação vindos da tela
        data class DoubleTapped(val positionPx: Offset) : ViewportEvent
        data object ZoomInClicked : ViewportEvent
        data object ZoomOutClicked : ViewportEvent
        data object FitClicked : ViewportEvent
        data class AccessibilityPan(val direction: PanDirection) : ViewportEvent
    }
    sealed interface TraceEvent : GraphUiEvent {
        data class Started(val positionPx: Offset) : TraceEvent
        data class Moved(val positionPx: Offset) : TraceEvent
        data object Ended : TraceEvent
    }
    sealed interface ModeEvent : GraphUiEvent { data object AngleModeToggled : ModeEvent }
}
sealed interface GraphUiEffect {
    data class AnimateViewportTo(val target: Viewport) : GraphUiEffect
    data class ShowMessage(@param:StringRes val messageRes: Int) : GraphUiEffect
}
```

## Fluxo de viewport (sem atraso no gesto)

1. O gesto envia `Transformed` a cada quadro; o VM converte pixels → mundo com o `ScreenMapper` e atualiza `viewport` **na hora** (operação barata).
2. As curvas são amostradas em coordenadas do **mundo**; o `Canvas` mapeia com o viewport **atual**. Enquanto a nova amostragem não chega, a curva antiga continua correta na posição certa (só pode faltar um pedaço na borda, preenchido no quadro seguinte).
3. A amostragem é `combine(functions, viewport, canvasSize, angleMode).conflate().mapLatest { sampleFunctions(...) }` com uma margem de 25% além das bordas, para o arraste curto não mostrar bordas vazias.
4. Animações de viewport (enquadrar, toque duplo, botões): o VM emite `AnimateViewportTo(target)`; a tela anima um `Animatable` de 0 a 1 interpolando os quatro limites e envia `AnimationFrame` a cada quadro. Inércia: `animateDecay` com `splineBasedDecay` sobre a velocidade do gesto, também via `AnimationFrame`.

## Desenho

- `PlotCanvas` = `Canvas(Modifier.pointerInput(...).semantics { … })` com camadas: grade/eixos (`AxisLayer`), curvas (`CurveLayer`), cursor (`TraceOverlay`).
- `CurveLayer`: para cada `PlotUi`, monta um `Path` (por segmento) mapeando mundo → tela. Animação de traçado: `Animatable(0f)` chaveado por `(functionId, revision)` anima até 1 em 800 ms (`FastOutSlowInEasing`); desenha `PathMeasure.getSegment(0, length × progress)`. Medir o custo de reconstruir o `Path` por quadro; se pesar, construir em coordenadas do mundo uma vez por amostragem e aplicar `Path.transform(matrix)` num `Path` reutilizado.
- Rótulos: `rememberTextMeasurer()`; formatação com `AxisTicks.decimals` e o separador do locale.
- Animações do Compose respeitam a escala de animação do sistema (`MotionDurationScale`); o teste com escala 0 confirma R3.4.

## Gestos (`PlotGestures`)

- `detectTransformGestures(panZoomLock = false)` para arrastar + pinça (centroide).
- `detectTapGestures(onDoubleTap = …)`.
- `detectDragGesturesAfterLongPress` para o cursor de leitura (não conflita com o arraste simples).
- `VelocityTracker` para a inércia.
- Os três `pointerInput` ficam em modificadores separados com chaves estáveis.

## Decisões de UseCase
Nenhum UseCase. Compilar e amostrar são chamadas às classes de domínio da 10 (`FunctionDefinitionParser`, `FunctionSampler`) e ao `ExpressionEngine`, usadas só pelo `GraphViewModel`; a troca de dispatcher fica no ViewModel (`DEFAULT` injetado). Se a análise (12) passar a precisar da mesma regra de compilação com outra tela, extraia nesse momento.

## Testes mínimos
- `GraphViewModelTest` (parser, motor e amostrador reais; dispatcher de teste como `DEFAULT`): adicionar/remover/ocultar; limite de 6; texto inválido mostra erro e remove a curva; válido sobe `revision`; `Transformed` muda o viewport na hora; `FitClicked`/`DoubleTapped`/zoom emitem `AnimateViewportTo` com o alvo certo; trace calcula valores (inclusive `NaN`); alternar ângulo reamostra; `SavedStateHandle` restaura funções e viewport; amostragem obsoleta é descartada (tempo virtual + amostrador fake lento).
- `GraphViewModelTest` (amostragem): funções invisíveis/erradas fora; margem de 25% aplicada. `ViewportTest` (novo): `expandedBy(0.25)`.
- `PlotCanvasRobolectricTest`: descrição de acessibilidade; ações personalizadas existem e disparam os eventos; botões com tags.
- `FunctionInputListRobolectricTest`: chips inserem texto; erro aparece.
- `AnimationScaleRobolectricTest` (ou teste com `MotionDurationScale` 0): curva completa sem quadros intermediários.
- Ponta a ponta: calculadora → gráficos → digitar `x^2` → curva visível (tag da camada com contagem de segmentos > 0) → voltar.

## Desvios na implementação

| Design | Implementado | Motivo |
|---|---|---|
| Mapeador de erro na feature da calculadora | `ExpressionErrorMessages` sobe para `core.ui.error` (com `ErrorMessage`); `MathFunction.preferredSpelling` no modelo | Uma feature não importa outra; a lista de funções mostra os mesmos erros do motor |
| `GraphViewModel` recebe o `ExpressionEngine` | Recebe `FunctionDefinitionParser`, `FunctionSampler` e `IdProvider` (ids das funções); o motor chega pelo parser | O VM só compila por meio do parser; ids testáveis |
| Lista e viewport no ViewModel | Classes do pacote `GraphFunctions` e `GraphViewport` (padrão de `steering/arquitetura.md`) | `TooManyFunctions` do detekt |
| `FunctionEvent.InsertSnippet` | Sem evento: o chip insere na posição do cursor na UI (`TextFieldValue.inserting`) e manda `TextChanged` | O cursor é estado de UI; o VM não precisa conhecê-lo |
| `detectTransformGestures` + `VelocityTracker` | Detector próprio (`TransformGesture`): mesmo *touch slop*, guarda a velocidade, sem inércia depois de pinça ou cancelamento | `detectTransformGestures` não expõe o fim do gesto nem a velocidade |
| Inércia via `AnimationFrame` | `animateDecay` manda `Transformed` (delta em pixels) a cada quadro | A conversão pixel → mundo fica toda no VM, como no arraste |
| Traçado com `PathMeasure.getSegment` | `clipRect` até `largura × fração` (`CurveReveal`); revisões já reveladas no `rememberSaveable` | Esquerda → direita sem medir o `Path` a cada quadro; girar não repete a animação |
| Grade nas marcas dos eixos | Papel quadriculado em níveis de `10ᵏ` (`GridLevel`, `GraphPaper`): opacidade pelo espaço entre linhas na tela, níveis finos surgem e os grossos se apagam sem saltos; rótulos continuam nas marcas 1-2-5 | Pedido do autor (quadriculado e zoom "infinito" como quadros infinitos). O zoom vai de 1e-9 a 1e9 (limite do `Viewport` da 10, precisão do `Double`) |
| Zoom por pinça, toque duplo e botões | Também pela roda do mouse/touchpad, no ponteiro | Mesmo pedido; tablet com mouse |
| Fundo do gráfico pelo tema | Sempre `CalculatorBackground`; `PlotPalette.colorsFor(fundo)` escolhe a variante pela luminância | Todas as telas do app usam o fundo preto |
| Alvo de marcas fixo | `x` com 8 marcas; `y` proporcional à altura (2 a 16) | Unidades quadradas em qualquer proporção do canvas |
| Rotação | Mantém a faixa de `x` e ajusta `y` (`zoomAxes`) para manter unidades quadradas | Girar não deforma o gráfico |
| Teste de amostragem obsoleta com amostrador fake lento | `spyk(FunctionSampler)` com o `DEFAULT` num `TestCoroutineScheduler` separado | O `collectLatest` espera o bloco cancelado terminar; com o agendador separado o teste controla essa ordem |
| `PlotCanvasRobolectricTest` | `GraphContentRobolectricTest` (canvas, botões, cursor, retrato e paisagem), `PlotGesturesRobolectricTest`, `CurveRevealRobolectricTest`, `AnimationScaleRobolectricTest` (`createComposeRule(effectContext = MotionDurationScale 0)`) | Um arquivo por assunto; a fração revelada e a contagem de segmentos saem em propriedades de semântica |
| Descrição falada "função %1$d igual a …" | `%1$s` com o número como texto (`cd_function_equals`, uma string para o cursor e a descrição) | Lint `PluralsCandidate`: o número é identificador, não quantidade |

Marco M4 (AVD `Pixel_Tablet_Google_Api`, 2560×1600, GPU do host) com `sin(x)`, `x^2` e `tan(x)`: arrastar, inércia e zoom pela roda (`input mouse scroll`, 24 passos) → 434 quadros, 1,15% com atraso (5), p50 17 ms, p90 21 ms, p99 25 ms. Pinça de verdade não dá para injetar com `adb input`; a roda manda o mesmo `Transformed(zoom, centroide)` e passa pelo mesmo caminho de VM, amostragem e desenho. Sem linha vertical nas assíntotas de `tan(x)`. Com "Remover animações", enquadrar salta direto e a curva nova sai inteira. Primeira medição com o renderizador por software do AVD (SwiftShader) deu p50 85 ms: descartada, como na spec 07.
