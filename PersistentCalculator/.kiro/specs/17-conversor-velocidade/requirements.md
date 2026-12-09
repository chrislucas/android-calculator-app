# 17 — Conversor de unidades: velocidade e menu lateral — Requisitos

## Introdução

O `produto.md` (§4) deixava a conversão de unidades fora do escopo "até existir spec própria". Esta é a spec própria. Ela entrega duas coisas:

1. **Menu lateral** (navigation drawer) do app, que passa a ser o ponto de navegação entre as áreas: Calculadora, Histórico, Gráficos e Conversores. O botão de gráficos sai da linha de ferramentas da calculadora (entre o visor e o teclado), que ganha o botão ☰ no mesmo lugar; o histórico continua com botão direto, por ser a área mais usada. Nenhuma barra de topo é criada: a altura do teclado não muda.
2. **Conversor de velocidade** (`feature.converter`): a pessoa digita um valor, escolhe a unidade de origem e a de destino e vê o resultado na hora, junto com o valor em todas as outras unidades.

Uma unidade de velocidade é **distância ÷ tempo**, e toda combinação vale: `m/min`, `m/s`, `km/s`, `m/h`, `mi/h`, `nmi/d`… São 9 distâncias × 4 tempos mais a velocidade da luz: **37 unidades e 1 332 pares**. A spec 18 acrescenta armazenamento de dados sobre a mesma base, sem mudar a regra de conversão nem o ViewModel.

Decisões do autor (2026-12-08):
- duas specs: a 17 entrega o menu lateral, o conversor e a velocidade; a 18, o armazenamento de dados;
- velocidade com **todas as combinações** de distância e tempo, mais a velocidade da luz; Mach fica de fora (depende da temperatura do ar);
- acesso por **menu lateral**, com histórico e gráficos também nele; um item do menu **por categoria** de conversão;
- o ☰ fica na linha de ferramentas que já existe, sem barra de topo, e o **histórico continua com botão direto** nela (2026-12-09).

## Requisitos

### R1 — Unidades de velocidade
1. As distâncias SHALL ser estas, nesta ordem, com fator exato em metros:

   | id | Símbolo en / pt-BR | Nome en / pt-BR | Metros |
   |---|---|---|---|
   | `mm` | mm | millimeter / milímetro | 1/1000 |
   | `cm` | cm | centimeter / centímetro | 1/100 |
   | `m` | m | meter / metro | 1 |
   | `km` | km | kilometer / quilômetro | 1000 |
   | `in` | in / pol | inch / polegada | 0,0254 |
   | `ft` | ft / pé | foot / pé | 0,3048 |
   | `yd` | yd / jd | yard / jarda | 0,9144 |
   | `mi` | mi | mile / milha | 1609,344 |
   | `nmi` | nmi / MN | nautical mile / milha náutica | 1852 |

2. Os tempos SHALL ser estes, nesta ordem, com fator exato em segundos:

   | id | Símbolo | Nome en / pt-BR | Segundos |
   |---|---|---|---|
   | `s` | s | second / segundo | 1 |
   | `min` | min | minute / minuto | 60 |
   | `h` | h | hour / hora | 3600 |
   | `d` | d | day / dia | 86 400 |

3. Toda combinação distância ÷ tempo SHALL ser uma unidade (36), com id `<distância>_per_<tempo>` (`km_per_h`), símbolo `<distância>/<tempo>` (`km/h`) e nome "<distância> por <tempo>" ("quilômetro por hora"). A 37ª unidade é a **velocidade da luz** (`light_speed`, símbolo `c`, 299 792 458 m/s).
4. Nomes conhecidos SHALL aparecer como apelido na linha de apoio da unidade: `mi/h` → "mph", `nmi/h` → "nó (kn)".
5. Toda unidade SHALL ser convertível para toda outra, incluindo ela mesma (1 332 pares distintos mais as 37 identidades).
6. Os fatores SHALL ser os das definições exatas (polegada, jarda e milha internacionais, milha náutica de 1852 m, `c` do SI). Nenhum fator é arredondado.

### R2 — Regra de conversão
1. A conversão SHALL usar `BigDecimal` com `MathContext.DECIMAL128` e uma **única** divisão no fim, sobre os fatores guardados como frações exatas. Assim, `36 km/h` dá exatamente `10 m/s`, e `1 nmi/h` dá exatamente `1,852 km/h`.
2. Converter de uma unidade para ela mesma SHALL devolver o valor sem mudança.
3. Ida e volta (`a → b → a`) SHALL devolver o valor original quando os dois lados são arredondados a 30 dígitos significativos, para todos os pares (o DECIMAL128 guarda 34; a folga cobre os dois arredondamentos).
4. A regra SHALL ser pura (sem `android.*`), no domínio da feature, feita com **TDD**, com uma tabela de valores de referência (design §6).

### R3 — Entrada do valor
1. A tela SHALL ter um teclado numérico próprio: dígitos `0`–`9`, separador decimal do locale, apagar e limpar (`C`). Não há operadores nem expressão: o valor é um número só, não negativo.
2. A entrada SHALL ter no máximo **15** dígitos e um único separador. Tecla que passaria disso é ignorada, sem erro.
3. Zeros à esquerda SHALL ser normalizados (`0` seguido de `7` vira `7`); o separador numa entrada vazia vira `0,`.
4. Ao abrir, a entrada SHALL valer `1`, marcada como **inicial**: o primeiro dígito ou separador **substitui** esse valor, em vez de acrescentar a ele. Assim, a lista de R4.3 já mostra os fatores antes de qualquer toque.
5. Apagar o último dígito SHALL deixar `0`; limpar SHALL deixar `0`.

### R4 — Resultado
1. O resultado SHALL aparecer a cada tecla, sem botão de `=`, formatado pelo `NumberFormatter` (até 12 dígitos significativos, notação científica fora de `[1e-9, 1e12)`, separador do locale), e anunciado com `liveRegion` Polite.
2. Um botão de **inverter** SHALL trocar origem e destino, mantendo o valor digitado.
3. Abaixo do resultado, a tela SHALL listar o valor convertido para as outras unidades. Como são 36, a lista mostra **um tempo por vez**: uma linha de filtros (`/s`, `/min`, `/h`, `/d`) escolhe o tempo, e a lista traz as 9 distâncias nesse tempo, na ordem de R1.1, mais `c` no fim. O filtro começa no tempo da unidade de destino e o acompanha quando ela muda. A unidade de origem não aparece na lista. Tocar numa linha SHALL torná-la a unidade de destino.
4. Um botão de **copiar** SHALL copiar o resultado como exibido e mostrar uma Snackbar de confirmação.

### R5 — Escolha das unidades
1. Origem e destino SHALL ser escolhidos em duas partes: **distância** (menu com as 9 de R1.1 e, separada no fim, a velocidade da luz) e **tempo** (menu com os 4 de R1.2). Com `c` escolhido, o menu de tempo some; ao voltar para uma distância, o tempo é o último usado naquele lado.
2. Escolher como origem a unidade que já é o destino (ou o contrário) SHALL inverter as duas, em vez de deixar origem igual a destino.
3. Na primeira abertura, o par SHALL ser **km/h → m/s**.

### R6 — Categorias (preparação para a spec 18)
1. As unidades SHALL pertencer a uma **categoria** (`UnitCategory`), com o par padrão próprio. Nesta spec existe uma só: velocidade.
2. A categoria aberta SHALL vir da rota (`ConverterRoute(categoryId)`), escolhida pelo item do menu lateral; o título da tela é o nome da categoria ("Velocidade").
3. Acrescentar uma categoria SHALL exigir só: as unidades, os textos, o par padrão, o item do menu e, se as unidades não forem compostas, o seletor simples. Nenhuma mudança no `UnitConverter` nem no `ConverterViewModel`.

### R7 — Persistência
1. Valor digitado, par de unidades e filtro de tempo SHALL sobreviver à rotação e à morte do processo (`SavedStateHandle`; a categoria já vai na rota).
2. O último par de cada categoria SHALL ficar no DataStore único, com o prefixo `converter_`, e ser restaurado ao reabrir. O valor digitado não é gravado: ao reabrir, volta a `1` inicial (R3.4).
3. Um id de unidade gravado que não existe mais SHALL ser ignorado, e o par padrão é usado. Nenhum erro chega à tela.
4. Conversões **não** são gravadas no histórico de operações.

### R8 — Menu lateral
1. O app SHALL ter um menu lateral modal com: **Calculadora**, **Histórico**, **Gráficos** e a seção **Conversores** com **Velocidade** (a spec 18 acrescenta **Armazenamento de dados**). Cada item tem ícone e texto.
2. O menu SHALL abrir pelo botão ☰ na linha de ferramentas da calculadora e pelo ☰ na linha de ferramentas do conversor. Na calculadora, também abre arrastando a partir da borda; em todas as telas, fecha arrastando, tocando fora ou com voltar.
3. A linha de ferramentas da calculadora (`CalculatorToolbar`, entre o visor e o teclado) SHALL ficar: ☰, histórico, tema, científico | desfazer, refazer, apagar. O ☰ ocupa o lugar do botão de gráficos, que sai dela (o ícone continua, no menu). O histórico fica nos dois lugares: botão direto e item do menu. A linha continua no mesmo lugar, com a mesma altura e os mesmos 7 alvos de 48 dp de hoje.
4. O item da área atual SHALL aparecer selecionado (incluindo a categoria do conversor), com marca que não depende só da cor (`selected` na semântica, indicador do `NavigationDrawerItem`).
5. Abrir uma área pelo menu SHALL deixar a calculadora como base da pilha: voltar de Histórico, Gráficos ou Conversor retorna à calculadora com a expressão intacta. Trocar de categoria no menu SHALL substituir o conversor aberto, sem empilhar. Tocar em Calculadora SHALL voltar à calculadora.
6. As telas de histórico e de gráficos SHALL continuar como estão (seta de voltar). O histórico abre pelo botão direto ou pelo menu; o gráfico, só pelo menu.
7. Nenhuma barra de topo SHALL ser criada, nem na calculadora (dentro da tela ou na `topBar` do `Scaffold` da `MainActivity`) nem no conversor. A divisão de altura do retrato (`PortraitKeyLayout`) e os testes dela SHALL ficar intactos: visor, painel científico e teclado mantêm as alturas de hoje.

### R9 — Acessibilidade e textos
1. O nome da categoria na linha de ferramentas do conversor SHALL ser marcado como título (`heading()`), já que não há barra de topo com título.
2. Todo elemento interativo SHALL ter `testTag` em `SemanticsTags` e descrição falada: o ☰ como "Abrir menu"; as unidades pelo nome por extenso ("quilômetro por hora", não "km/h"); as teclas como as da calculadora.
3. Símbolos e nomes de distâncias, tempos e apelidos SHALL vir de resources, em en e pt-BR; o símbolo e o nome compostos SHALL ser montados por resource formatado (`%1$s/%2$s`, "%1$s por %2$s"), nunca por concatenação.
4. O layout SHALL funcionar com fonte 200% e em paisagem (teclado ao lado do resultado na tela larga); o menu lateral, com fonte 200%, rola.

### R10 — Fora do escopo
- Expressões no campo de valor (`60×1,5`); valores negativos.
- Mach, taxa de transferência (Mbit/s, MB/s) e outras grandezas (comprimento, massa, temperatura…): só com spec própria.
- Gravar conversões no histórico ou encadeá-las com operações.
- ☰ nas telas de histórico e gráficos.
- Barra de topo (`TopAppBar`) na calculadora ou no conversor (R8.7).
