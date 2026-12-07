# 04 — Modo científico — Design

## Pacotes

```
core/datastore/            DataStoreModule.kt (val dataStoreModule = module { single<DataStore<Preferences>> { PreferenceDataStoreFactory.create { androidContext().preferencesDataStoreFile("calculator_settings") } } }; incluído em coreModules)
feature/calculator/
├── domain/model/          CalculatorPreferences.kt (angleMode, isScientificPanelVisible)
├── domain/repository/     CalculatorPreferencesRepository.kt
├── domain/editor/         CalculatorKey ganha ScientificKey (Function, Constant, Square, Power, Reciprocal, Factorial, …)
├── data/repository/       DataStoreCalculatorPreferencesRepository.kt (internal)
├── di/                    CalculatorModule.kt (+ single<CalculatorPreferencesRepository> { DataStoreCalculatorPreferencesRepository(get(), get(named(DispatcherNames.IO))) }; o VM ganha o repositório)
└── presentation/          ScientificKeyboard.kt, AngleModeIndicator.kt, layout adaptativo
```

## Contratos

```kotlin
sealed interface CalculatorKey {
    // … teclas da 03
    data class Function(val function: MathFunction) : CalculatorKey      // insere "sin(" etc.
    data class Constant(val constant: MathConstant) : CalculatorKey      // π, e
    data object Square : CalculatorKey          // ^2
    data object Power : CalculatorKey           // ^
    data object Reciprocal : CalculatorKey      // ^(−1)
    data object Factorial : CalculatorKey       // !
    data object ExpOfE : CalculatorKey          // e^(
    data object TenToThePower : CalculatorKey   // 10^(
}
```

- O mapeamento tecla visível → `CalculatorKey`, considerando `2nd`, fica num `ScientificKeyLayout` puro (lista de pares tecla/inversa), testado. A UI só desenha a lista.
- `ExpressionEditor.backspace` passa a reconhecer os sufixos `sin(`, `cos(`, `tan(`, `asin(`… (lista vinda do `MathFunction`) e remove o token inteiro.
- O símbolo exibido de `asin` é `sin⁻¹`; a expressão canônica guarda `sin⁻¹(` (o normalizador do motor converte). Assim o histórico mostra o que o usuário viu.

## Estado e eventos

```kotlin
data class Ready(
    val expression: String,
    val preview: ResultPreview,
    val isResultShown: Boolean,
    val angleMode: AngleMode,
    val isSecondFunctionActive: Boolean,
    val isScientificPanelVisible: Boolean,
) : CalculatorUiState()

sealed interface CalculatorUiEvent {
    // … famílias da 03
    sealed interface ScientificEvent : CalculatorUiEvent {
        data class KeyPressed(val key: ScientificKeyId) : ScientificEvent   // id estável da tecla; o VM resolve com 2nd
        data object SecondFunctionToggled : ScientificEvent
        data object AngleModeToggled : ScientificEvent
        data object ScientificPanelToggled : ScientificEvent
    }
}
```

O ViewModel recebe `CalculatorPreferencesRepository` direto: observa `preferences` e chama `setAngleMode`/`setScientificPanelVisible`. O estado `Loading` vale até a primeira emissão de `preferences`. A prévia passa a depender de `combine(expression, angleMode)`.

## Decisões
| # | Decisão | Motivo |
|---|---|---|
| D1 | Padrão `DEG` | Expectativa de quem usa calculadora de bolso; `RAD` a um toque e persistido |
| D2 | `2nd` "uma vez" | Padrão de calculadoras científicas; evita esquecer o modo inverso ligado |
| D3 | `1/x` como `^(−1)` | Aplica ao operando à esquerda sem reescrever a expressão; o motor já trata |
| D4 | Uma tecla de painel em retrato, painel fixo em paisagem | Espaço de tela |

## Decisões de UseCase
Nenhum UseCase: observar e gravar preferências é delegação pura ao `CalculatorPreferencesRepository`, que o ViewModel usa direto. `ScientificKeyLayout` (tecla → `CalculatorKey` com `2nd`) é helper puro da feature. O `DataStore` único é `single` (um por arquivo, exigência do DataStore); em Robolectric o `TestPersistentCalculatorApp` reinicia o Koin a cada teste, então o `single` aponta para o `Context` do teste atual.

## Testes mínimos
- `ScientificKeyLayoutTest`: com e sem `2nd`, cada tecla resolve para o `CalculatorKey` certo.
- `ExpressionEditorTest` (novos casos): `2`+`sin` → `2sin(`; `sin(` + apagar → vazio; `x²` sem operando ignorado; `5`+`n!` → `5!`; `2`+`1/x` → `2^(−1)`.
- `DataStoreCalculatorPreferencesRepositoryTest` (DataStore em arquivo temporário): padrão, grava e relê, falha de leitura → padrão.
- `CalculatorViewModelTest` (novos; repositório fake): `Loading` até ler preferências; `sin(30)` em DEG mostra `0.5` e em RAD `−0.988031624092862`; alternar modo recalcula a prévia; `2nd` desliga após uma função.
- `ScientificKeyboardRobolectricTest`: rótulos e descrições mudam com `2nd`; tags.
- Ponta a ponta: abrir painel, `sin` `3` `0` `)` `=` → `0.5`; reabrir a Activity e o painel continua aberto e o modo continua `DEG`.

## Desvios na implementação (spec 04)

| Design | Implementado | Motivo |
|---|---|---|
| Teclas científicas direto em `CalculatorKey` | Sub-interface `sealed` `CalculatorKey.ScientificKey`; a inserção fica em `ScientificEdits` (internal) | `ExpressionEditor` ficaria acima do limite de funções do detekt; `pressAfterResult` decide "recomeça ou continua" sem listar as 8 teclas. `Power` (`xʸ`) segue como operador binário do editor (substitui o operador anterior) |
| `ScientificKeyLayout` como lista de pares tecla/inversa | `enum ScientificKeyId` + `resolve(id, isSecondActive)` + `hasInverse(id)` | O evento leva um id estável; a UI tira rótulo e descrição falada da tecla **resolvida** (`ScientificKeyLabels`), então não há segunda tabela de inversas |
| `AngleModeIndicator.kt` próprio | Indicador dentro do `CalculatorDisplay` | É só um `Text` do visor; arquivo a mais sem reuso |
| — | `10ˣ` depois de operando insere `×10^(` | Sem o `×`, `2` + `10^(` vira o número `210^(` |
| — | `π` e `e` contam como fim de operando | Permite `π²`, `π%`, `(π)` e `e+` como em qualquer número |
| — | Botão do painel na barra some quando o painel é fixo (paisagem, ≥ 600 dp) e tem semântica `selected` | Botão sem efeito confunde; estado aberto/fechado não pode depender só da cor |
| `Loading` com visor vazio (03) | `Loading` mostra só o fundo (`CALCULATOR_LOADING`) | R3.3: o painel e o modo não podem aparecer e mudar na frente do usuário |
| — | `=` e eventos científicos ignorados antes de ler as preferências | Avaliar com um modo de ângulo presumido daria resultado errado |
| — | Valor de modo desconhecido no arquivo vira o padrão; falha de **escrita** só vai para o log | Mesma regra de R3.4 aplicada à escrita: preferência não derruba a calculadora |
| `"calculator_settings"` literal | `DataStoreFiles.SETTINGS` (`object` próprio) | ktlint exige SCREAMING em `const val` e o detekt deste projeto exige PascalCase em constante de topo |
| `FakeCalculatorPreferencesRepository` em `core.testing` | No pacote de teste da feature | A task permitia os dois; só a calculadora usa |

Decisões não previstas: em pt-BR os rótulos são `sen`/`tg` (e `sen⁻¹`/`tg⁻¹`), mas a expressão guarda o nome canônico (`sin(`, `tan(`), que é o que o motor e o histórico entendem; `KeyboardKeys.kt` reúne `KeyRow`/`KeyboardKey` dos dois teclados; `ScientificCalculatorKeyboard` e `CalculatorKeyboard` (só visuais) foram apagados, com as strings `arrows`, `cd_arrows` e `cd_rad`; `rad` virou `RAD` não traduzível, junto com `DEG`. Ponta a ponta em Robolectric relança a Activity no mesmo processo; a persistência com o processo morto (`am force-stop`) foi conferida no AVD `Pixel_Tablet`.
