# 03 — Calculadora básica — Requisitos

## Introdução

Primeiro ciclo vertical da arquitetura: **tecla → ViewModel (MVI) → motor de expressões → visor** (sem UseCase: a avaliação não é regra compartilhada entre ViewModels). Atende aos requisitos funcionais do comentário original: usar parênteses com as regras de prioridade, mostrar a expressão num visor e executar a expressão sempre que for válida, mostrando o resultado num visor abaixo. A tela visual existente (spec 01) ganha ViewModel, estado e eventos. Ainda **não** grava nada (persistência é a spec 05).

## Requisitos

### R1 — Edição da expressão (`ExpressionEditor`, puro)
1. Dígito SHALL ser acrescentado ao número atual; zero à esquerda não se repete (`0` + `0` = `0`; `0` + `5` = `5`).
2. Ponto decimal SHALL ser ignorado se o número atual já tiver um; sem número em curso, SHALL inserir `0.`.
3. Operador binário (`+ − × ÷`) SHALL substituir o operador binário anterior; `−` depois de `×`, `÷` ou `(` SHALL entrar como sinal negativo; com a expressão vazia só `−` é aceito.
4. O botão **`( )`** SHALL ser inteligente: insere `)` quando há parêntese aberto e o último elemento é operando, `)`, `%` ou `!`; senão insere `(`.
5. `%` SHALL ser aceito só depois de um operando.
6. **`+/−`** SHALL alternar o sinal do último número: `5+3` → `5+(−3)` → `5+3`; sem número no fim, insere `(−`.
7. **Apagar** (⌫) SHALL remover o último caractere; **C** SHALL limpar tudo.
8. A expressão canônica SHALL usar `.` como separador decimal e os símbolos `× ÷ −`; a exibição troca `.` pelo separador do locale.

### R2 — Resultado ao vivo
1. A cada mudança da expressão, o ViewModel SHALL avaliá-la pelo `ExpressionEngine` (spec 02) e mostrar a **prévia** abaixo da expressão quando o resultado for válido.
2. Expressão que é só um número SHALL ter prévia vazia (não repete o próprio número).
3. Erro **incompleto** (`isIncomplete`) ou de sintaxe SHALL deixar a prévia vazia enquanto o usuário digita; erro **matemático** (`1÷0`, `√(−4)`) SHALL aparecer na prévia, em cor discreta, com a mensagem do erro.
4. A avaliação SHALL rodar fora da main (dispatcher `named(DispatcherNames.DEFAULT)` injetado no ViewModel) e só o resultado da **última** expressão vale (`mapLatest`/`collectLatest`).

### R3 — Igual (`=`)
1. Com expressão válida, `=` SHALL mostrar o resultado como valor principal do visor (a expressão sobe, menor) e marcar o estado "resultado exibido".
2. Com expressão inválida, `=` SHALL exibir a mensagem do erro no visor (cor de erro) sem apagar a expressão; erro incompleto também vira mensagem aqui ("Expressão incompleta").
3. Com "resultado exibido": dígito, ponto ou `(` SHALL começar uma expressão nova; operador binário, `%` ou `!` SHALL continuar a partir do resultado (`resultado + operador`), usando o valor completo (até 34 dígitos), não o arredondado da tela.
4. `=` com a expressão vazia SHALL ser ignorado.

### R4 — Formatação de números (`core.ui.format.NumberFormatter`)
1. Resultado SHALL ser exibido com até 12 dígitos significativos, sem zeros à direita, com separador decimal e de milhar do locale (`1,234.5` em en; `1.234,5` em pt-BR).
2. Fora de `[1e-9, 1e12)` (e diferente de zero) SHALL usar notação científica `1.234567E15` (mantissa com o separador do locale).
3. A expressão exibida SHALL usar o separador decimal do locale e **não** agrupar milhares.

### R5 — Mensagens de erro
1. Todo `ExpressionError` SHALL ter mensagem em `strings.xml` (en e pt-BR), mapeada na apresentação (`ExpressionErrorMessages`), ex.: "Não é possível dividir por zero", "Fora do domínio de √", "Expressão incompleta", "Parênteses não fecham", "Número grande demais".

### R6 — Presentation (MVVM + MVI)
1. `CalculatorUiState` SHALL ser `sealed class` (`Ready(...)`; `Loading` reservado para a 08) exposto por `StateFlow`.
2. `CalculatorUiEvent` SHALL ser `sealed interface` em famílias: `InputEvent` (dígito, ponto, operador, parêntese, porcentagem, sinal), `EditEvent` (apagar, limpar), `Equals`, `NavigationEvent` (histórico, gráficos).
3. `CalculatorUiEffect` SHALL ser `sealed interface`: `NavigateToHistory`, `NavigateToGraph`. Nesta spec os destinos ainda não existem: o `AppNavHost` recebe os efeitos e não faz nada (os destinos chegam nas specs 07 e 11).
4. A expressão e o estado "resultado exibido" SHALL sobreviver à morte do processo (`SavedStateHandle`).

### R7 — Tela
1. `CalculatorScreen` (com ViewModel) e `CalculatorContent(uiState, onEvent)` (stateless) SHALL substituir a tela visual da spec 01, mantendo a identidade visual.
2. O texto da expressão SHALL reduzir o tamanho da fonte conforme cresce e rolar horizontalmente até o fim; o resultado SHALL ter `liveRegion = Polite`.
3. A barra SHALL ter: histórico, gráficos, modo científico (sem efeito até a spec 04) e apagar. O botão de régua (sem função) SHALL sair, com o drawable e a string.
4. Previews: vazio, digitando com prévia, resultado exibido, erro matemático, expressão longa; en e pt-BR.
