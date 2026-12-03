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
