# Calculadora persistente

App Android de calculadora científica com histórico persistente e gráficos de funções. Feito em Kotlin com Jetpack Compose, sem bibliotecas de matemática nem de gráficos: o motor de expressões, a amostragem das curvas e a análise numérica (raízes, extremos, interseções) foram escritos no próprio projeto e estão documentados em profundidade em [Documentação técnica](#documentação-técnica).

O código está em [`PersistentCalculator/`](PersistentCalculator/).

## Sumário
- [Funcionalidades](#funcionalidades)
- [Documentação técnica](#documentação-técnica)
- [Arquitetura](#arquitetura)
- [Estrutura de pastas](#estrutura-de-pastas)
- [Tecnologias](#tecnologias)
- [Qualidade e testes](#qualidade-e-testes)
- [Como rodar](#como-rodar)
- [Como o projeto foi desenvolvido](#como-o-projeto-foi-desenvolvido)

## Funcionalidades

### Calculadora

<table>
  <tr>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/calculadora.jpg" width="260" alt="Calculadora com a expressão 2×(3+4,5, o parêntese de fechamento fantasma e a prévia 15"></td>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/historico.jpg" width="260" alt="Histórico agrupado por dia, com o vínculo de continuação"></td>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/detalhe.jpg" width="260" alt="Detalhe da operação 12,5×4 com a notação pós-fixa 12.5 4 ×"></td>
  </tr>
  <tr>
    <td align="center">Prévia ao vivo e fechamento fantasma</td>
    <td align="center">Histórico por dia</td>
    <td align="center">Detalhe, com a RPN gravada</td>
  </tr>
</table>

- **Expressões completas**, com precedência, parênteses, colchetes e chaves. O resultado aparece enquanto se digita, e os agrupadores que faltam fechar aparecem "fantasmas" no fim da expressão.
- **Aritmética decimal exata** (`BigDecimal`): `0,1 + 0,2` dá `0,3`.
- **Modo científico**: `sen`, `cos`, `tg` e inversas (`2nd`), `ln`, `log`, `√`, `|x|`, `xʸ`, `n!`, `π`, `e`, graus ou radianos. O painel abre por um botão no celular e fica ao lado do teclado em paisagem e em telas largas.
- **Fita da sessão** com desfazer e refazer.
- **Histórico persistente** (Room): cada `=` grava a expressão, o resultado, a notação pós-fixa e o modo de ângulo. A lista é agrupada por dia, com exclusão desfeita por snackbar.
- **Cadeias de operações**: continuar a partir de um resultado cria uma conta filha; a tela da cadeia mostra a linhagem e os ramos.
- **Tema claro e escuro**, com a troca revelada num círculo a partir do botão e a escolha guardada.

<table>
  <tr>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/cadeia.jpg" width="260" alt="Tela da cadeia: 12,5×4 = 50 e a continuação 50×2 = 100"></td>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/calc-escuro.jpg" width="260" alt="Calculadora no tema escuro"></td>
  </tr>
  <tr>
    <td align="center">Cadeia de operações</td>
    <td align="center">Tema escuro</td>
  </tr>
</table>

<p align="center">
  <img src="PersistentCalculator/docs/capturas/readme/cientifico-tablet.jpg" width="720" alt="Modo científico num tablet em paisagem, com o painel ao lado do teclado, no tema escuro">
  <br>Modo científico num tablet: o painel fica ao lado do teclado
</p>

### Gráficos

<table>
  <tr>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/grafico.jpg" width="260" alt="Gráfico de sin(x), 1/x e x^2/4-3"></td>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/cartao.jpg" width="260" alt="Análise ligada: raízes, máximos, mínimos e interseções marcados, com o cartão do mínimo de x^2/4-3"></td>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/lista.jpg" width="260" alt="Lista de pontos notáveis agrupada por função"></td>
  </tr>
  <tr>
    <td align="center">Até 6 funções; <code>1/x</code> sem ligar a assíntota</td>
    <td align="center">Análise: forma por tipo de ponto e cartão</td>
    <td align="center">Lista de pontos (alternativa acessível)</td>
  </tr>
  <tr>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/tabela.jpg" width="260" alt="Tabela de valores com início −2 e passo 0,5"></td>
    <td align="center"><img src="PersistentCalculator/docs/capturas/readme/grafico-escuro.jpg" width="260" alt="Gráfico com análise no tema escuro"></td>
    <td></td>
  </tr>
  <tr>
    <td align="center">Tabela de valores com <code>x</code> exatos</td>
    <td align="center">Paleta própria para o fundo escuro</td>
    <td></td>
  </tr>
</table>

- **Plotagem interativa**: arrastar, pinça, duplo toque, roda do mouse e botões de zoom. A curva é traçada com animação, e o papel quadriculado se ajusta ao zoom em níveis de 10ᵏ.
- **Amostragem adaptativa**: mais pontos onde a curva dobra, sem ligar assíntotas (`tan`, `1/x`) e respeitando o domínio (`√`, `ln`).
- **Cursor de leitura**: segurando o dedo no gráfico, o app mostra o valor de cada função no `x` tocado.
- **Analisar**: marca raízes (círculo), máximos (triângulo para cima), mínimos (triângulo para baixo) e interseções (losango) do intervalo visível. O cartão mostra `x` e `y` e copia as coordenadas.
- **Tabela de valores** com início e passo editáveis, até 200 linhas.
- **Gráficos salvos**: funções, área visível, modo de ângulo e **Analisar** voltam ao reabrir o app.
- **Acessibilidade**: forma, e não só cor, distingue os pontos; paleta segura para daltonismo; descrições e ações para o TalkBack; alvos de toque de 48 dp.

## Documentação técnica

Quatro documentos explicam como as partes matemáticas foram implementadas. Cada um discute os algoritmos usados, as alternativas consideradas (com tabela comparativa de prós e contras), a complexidade, os problemas de ponto flutuante encontrados e os casos de borda cobertos por testes.

| Documento | Do que trata |
|---|---|
| [Expressões numéricas](PersistentCalculator/docs/tecnico/01-expressoes-numericas.md) | Do texto ao resultado: normalização, lexer por regex, multiplicação implícita e menos unário, validação com posição do erro, **Shunting Yard**, avaliação da **RPN** em `BigDecimal` e em `Double`. Comparação com descida recursiva, Pratt, AST, motor de script e geradores de parser. |
| [Plano cartesiano e zoom](PersistentCalculator/docs/tecnico/02-plano-cartesiano-e-zoom.md) | Transformação mundo ↔ tela, marcas dos eixos (números "bonitos" 1–2–5, rótulos exatos em `BigDecimal`), papel quadriculado em níveis de 10ᵏ, zoom ancorado no dedo, inércia e animação do viewport. Comparação com Heckbert, Talbot–Lin–Hanrahan e van Wijk–Nuij. |
| [Desenho dos gráficos](PersistentCalculator/docs/tecnico/03-desenho-dos-graficos.md) | Amostragem adaptativa, detecção de descontinuidades (polo × trecho íngreme), segmentos em `DoubleArray`, concorrência com cancelamento, revelação da curva e paleta Okabe-Ito. Comparação com amostragem uniforme, aritmética intervalar (Tupper), marching squares e shader na GPU. |
| [Análise de funções](PersistentCalculator/docs/tecnico/04-analise-de-funcoes.md) | Raízes por Newton com salvaguarda, raízes duplas e polos, extremos pela seção áurea, o limite √ε perto de um extremo, o "decimal mais curto" que é solução tão boa quanto, interseções como raízes de `f − g` e a tabela de valores em `BigDecimal`. Comparação com bisseção, secante, regula falsi, Brent e Ridders. |

Outros documentos do projeto:
- [Algoritmos de calculadora](PersistentCalculator/docs/algoritmos-calculadora.md): introdução aos algoritmos clássicos (texto de partida do projeto).
- [Desempenho do histórico](PersistentCalculator/docs/desempenho-historico.md): medição de rolagem com 5 000 itens no emulador.
- [Tema claro e escuro](PersistentCalculator/docs/tema-claro-escuro.md): medição e capturas da revelação circular.
- [build-logic](PersistentCalculator/docs/build-logic.md), [convention plugin do Room](PersistentCalculator/docs/room-convention-plugin.md) e [ferramentas de qualidade](PersistentCalculator/docs/CONFIGURE_QUALITY_TOOLS.md).

## Arquitetura

Clean Architecture com MVVM na apresentação, no estilo **MVI** (estado, evento, efeito), num **módulo único organizado por pacotes** que espelham os módulos que existiriam numa versão modularizada. A referência é a imagem [`arch_android.jpeg`](PersistentCalculator/docs/arch_android.jpeg), e as regras completas estão em [`steering/arquitetura.md`](PersistentCalculator/.kiro/steering/arquitetura.md).

```mermaid
flowchart LR
    subgraph presentation
        UI["@Composable stateless<br/>(uiState, onEvent)"]
        VM[ViewModel]
    end
    subgraph domain
        D["Classes de domínio puras<br/>(ExpressionEngine, FunctionSampler,<br/>FunctionAnalyzer…)"]
        R[[Interfaces de repositório]]
    end
    subgraph data
        RI[Repositórios internal]
        DB[(Room)]
        DS[(DataStore)]
    end
    UI -- UiEvent --> VM
    VM -- "StateFlow de UiState" --> UI
    VM -. "UiEffect (Channel)" .-> UI
    VM --> D
    VM --> R
    R -. implementa .- RI
    RI --> DB
    RI --> DS
```

- **Fluxo unidirecional.** A tela recebe um `UiState` (`sealed class` num `StateFlow`) e devolve `UiEvent`s (`sealed interface`, em famílias aninhadas e tratados de forma exaustiva). Ações de uma vez só, como navegar ou animar o viewport, são `UiEffect`s entregues por `Channel`, nunca guardados no estado.
- **Domínio sem Android.** `core.expression` e os `domain` das features não importam `android.*`, Compose, Room nem Koin, e são testados como Kotlin puro.
- **Sem UseCase de delegação.** O ViewModel usa direto a interface do repositório ou a classe de domínio. UseCase só existe para regra compartilhada por dois ou mais ViewModels (nenhum foi necessário).
- **Injeção de dependência com Koin.** Dispatchers, relógio e gerador de ids são injetados, o que torna os testes determinísticos.
- **Um banco por dono.** As operações ficam no `CalculatorDatabase` (`core.database`), e as funções do gráfico num banco da própria feature (`graph.db`), porque `core` não importa `feature`. As preferências ficam num único DataStore, com chaves prefixadas por dono.
- **Estado de processo.** O que precisa sobreviver à morte do processo vai para o `SavedStateHandle`, que tem prioridade sobre o armazenamento ao restaurar.

## Estrutura de pastas

```
android-calculator-app/
├── .github/workflows/ci-validation.yml   # CI: roda no PR para a main
└── PersistentCalculator/                 # projeto Gradle
    ├── app/
    │   ├── schemas/                      # schemas exportados do Room (CalculatorDatabase, GraphDatabase)
    │   └── src/
    │       ├── main/java/com/br/persistentcalculator/
    │       │   ├── app/                  # Application, módulos Koin, NavHost (único que conhece as features)
    │       │   ├── core/
    │       │   │   ├── expression/       # motor de expressões: lexer, validador, Shunting Yard, avaliadores RPN
    │       │   │   ├── operation/        # domínio e dados de Operation (calculadora e histórico)
    │       │   │   ├── database/         # CalculatorDatabase (Room)
    │       │   │   ├── datastore/        # DataStore<Preferences> único
    │       │   │   ├── designsystem/     # tema, cores por papel, paleta dos gráficos, revelação circular
    │       │   │   ├── ui/               # formatação de números, SemanticsTags, mensagens de erro
    │       │   │   ├── navigation/       # rotas @Serializable
    │       │   │   ├── common/ e di/     # dispatchers, relógio, ids, módulos de infraestrutura
    │       │   └── feature/
    │       │       ├── calculator/       # visor, teclados, fita da sessão, desfazer/refazer
    │       │       ├── history/          # histórico, detalhe, cadeia de operações
    │       │       ├── graph/            # plotagem e análise de funções
    │       │       │   ├── domain/       #   sampling/, analysis/, axis/, viewport/, parser/
    │       │       │   ├── data/         #   graph.db e preferências
    │       │       │   └── presentation/ #   canvas, gestos, marcadores, tabela, ViewModel
    │       │       └── theme/            # preferência e troca de tema
    │       └── test/                     # JUnit, Robolectric e testes de ponta a ponta
    ├── build-logic/                      # convention plugins (Android, Compose, Room, qualidade, cobertura)
    ├── config/                           # detekt e Lint
    ├── docs/                             # documentação técnica, medições e capturas
    ├── .githooks/                        # pre-commit (ktlint, detekt) e pre-push (verificação completa)
    └── .kiro/
        ├── steering/                     # arquitetura, produto e fluxo de trabalho
        └── specs/                        # 14 specs: requisitos, design e tarefas de cada etapa
```

Cada feature segue `data/`, `domain/`, `presentation/`, `navigation/` e `di/`. Uma feature não importa outra; o que é compartilhado fica em `core`.

## Tecnologias

| Área | Escolha |
|---|---|
| Linguagem e build | Kotlin 2.5.0, AGP 9.5.3, `compileSdk` 37, `minSdk` 24, `targetSdk` 36, convention plugins em `build-logic` |
| UI | Jetpack Compose (BOM 2026.02.01), Material 3, `Canvas` próprio para os gráficos |
| Navegação | Navigation Compose com rotas tipadas (`kotlinx.serialization`) |
| Injeção de dependência | Koin 4.2 |
| Persistência | Room 2.8 (com KSP) e DataStore Preferences |
| Assíncrono | Coroutines e Flow, com dispatchers injetados |
| Números | `java.math.BigDecimal` na calculadora, `Double` nos gráficos |
| Testes | JUnit 4, MockK, kotlinx-coroutines-test, Robolectric, Compose UI Test |
| Qualidade | detekt, ktlint com regras Compose, Android Lint com avisos como erro, JaCoCo com mínimos por pacote |

As versões ficam em [`gradle/libs.versions.toml`](PersistentCalculator/gradle/libs.versions.toml).

## Qualidade e testes

- **925 testes** de unidade, Robolectric (telas sem ViewModel, com fonte 200% e paisagem) e ponta a ponta com a `MainActivity` real, banco em arquivo e recriação da Activity.
- O motor de expressões e o domínio dos gráficos foram feitos com TDD; a cobertura mínima é verificada por pacote.
- **Hooks de git**: o pre-commit roda ktlint e detekt; o pre-push roda a mesma verificação da CI (qualidade, testes, cobertura e build).
- **CI** ([`ci-validation.yml`](.github/workflows/ci-validation.yml)): roda no PR para a `main`.

Verificação completa, a partir de `PersistentCalculator/`:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest jacocoDebugCoverageVerification :app:assembleDebug :app:lintDebug
```

## Como rodar

Requisitos: JDK 17 e Android SDK com a plataforma 37 (o Android Studio instala o que faltar).

```bash
cd PersistentCalculator
./scripts/setup-git-hooks.sh        # opcional: liga os hooks de pre-commit e pre-push
./gradlew :app:installDebug          # instala num aparelho ou emulador conectado
```

## Como o projeto foi desenvolvido

O app foi construído em 14 etapas, cada uma descrita como uma *spec* em [`.kiro/specs/`](PersistentCalculator/.kiro/specs/README.md), com `requirements.md`, `design.md` e `tasks.md`. Cada spec virou uma branch e um PR revisado contra a branch `epic/calculadora-final`, que entrou na `main` no PR final.

A [ordem de execução](PersistentCalculator/.kiro/specs/ordem-de-execucao.md) registra, para cada spec, as dependências, a data, o PR e os desvios e descobertas, como a troca de versões do Kotlin e do SDK, os limites numéricos encontrados e as medições de desempenho no emulador.
