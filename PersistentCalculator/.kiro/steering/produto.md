---
inclusion: always
---

# Produto: Calculadora Persistente

> Visão do produto e escopo funcional. Origem: o comentário de requisitos da `MainActivity` (versão de 2026-12), o documento [`docs/algoritmos-calculadora.md`](../../docs/algoritmos-calculadora.md) e o pedido de plotagem de funções. As regras de código ficam em [`arquitetura.md`](./arquitetura.md); o processo, em [`fluxo-de-trabalho.md`](./fluxo-de-trabalho.md); o plano executável, em [`.kiro/specs/`](../specs/README.md).

## 1. O que é

Uma calculadora Android (Jetpack Compose) **completa e persistente**:

1. **Calcula expressões** digitadas num visor, com parênteses e precedência correta, mostrando o resultado ao vivo sempre que a expressão for válida.
2. **Modo científico**: funções trigonométricas e suas inversas, logaritmos, potências, raízes, fatorial e constantes (π, e, eˣ).
3. **Guarda cada operação executada** num banco local (Room/SQLite). Cada operação pode ser reaberta e continuada, o que gera uma nova operação **filha** da original, e o usuário navega por essas cadeias.
4. **Desfazer/refazer** na edição e uma "fita" das operações da sessão, mantida em memória numa estrutura chave → valor (chave = timestamp).
5. **Plota gráficos de funções** `f(x)` de forma **animada e interativa** (arrastar, pinça, toque duplo, cursor de leitura) e **analisa** as funções (raízes, extremos, interseções, tabela de valores).
6. **Converte unidades de medida**: velocidade em todas as combinações de distância e tempo (`m/min`, `km/h`, `mi/h`, `nmi/d`…, e a velocidade da luz) e armazenamento de dados (bit a tera, SI e IEC), com o valor mostrado nas outras unidades da categoria.
7. **Menu lateral** para navegar entre calculadora, histórico, gráficos e conversores.

Antes de qualquer funcionalidade vêm os **fundamentos de qualidade**: um `build-logic` com convention plugins de análise estática (detekt, ktlint, Android Lint) e limpeza de código, aplicados a todos os módulos e verificados na CI.

## 2. Requisitos de origem (comentário da `MainActivity`)

| Origem | Requisito | Spec |
|---|---|---|
| Funcional | Usar parênteses e aplicar corretamente as regras de prioridade | 02, 03 |
| Funcional | Mostrar a expressão num visor | 03 |
| Funcional | Executar a expressão sempre que for válida e mostrar o resultado num visor abaixo | 03 |
| Não funcional | Manter as expressões validadas e executadas em memória numa estrutura chave → valor (chave = data/hora) | 06 |
| Futuro | Autocompletar parênteses; aceitar chaves e colchetes | 09 |
| Futuro | Estrutura/padrão que guarda as operações em memória e permite **desfazer** | 06 |
| Futuro | Repositório local em banco relacional (SQLite) com a **Operação** (`id` UUID, `parentId?`, `timestamp`, `mathExpression`, `result`) | 05 |
| Futuro | Armazenar uma operação; voltar a uma operação e continuar dela (novo registro filho); listar operações; navegar entre as listas | 05, 07, 08 |
| Funcional | Funções trigonométricas, trigonométricas inversas e constantes π, e, eˣ | 02, 04 |
| Pedido novo | Plotar gráficos de várias funções, animado e interativo | 10, 11 |
| Pedido novo | Análise de gráficos de funções | 12 |
| Pedido novo | Fundamentos de qualidade: `build-logic`, análise estática e limpeza | 00, 01 |
| Pedido novo | Conversão de unidades: velocidade, todas as combinações (m/min → m/s, km/s → m/h…) | 17 |
| Pedido novo | Menu lateral (drawer) com as áreas do app | 17 |
| Pedido novo | Conversão de unidades: armazenamento de dados (bits, bytes, Mbit, MB, Gbit, GB…) | 18 |

## 3. Glossário

| Termo | Significado |
|---|---|
| **Expressão** | Texto infixo digitado pelo usuário (`2(3+4)·sin(30)`) |
| **Token** | Peça da expressão: número, operador, função, constante, variável, agrupador |
| **RPN / pós-fixa** | Notação polonesa reversa, saída do Shunting Yard (`2 3 4 + *`) |
| **Operação** (`Operation`) | Registro persistido de uma expressão avaliada com sucesso: `id`, `parentId?`, `timestamp`, `expression`, `postfix`, `result`, `angleMode` |
| **Operação pai/filha** | Ao continuar de uma operação, a nova guarda `parentId` = id da original |
| **Cadeia (linhagem)** | Caminho da raiz até uma operação, seguindo `parentId` |
| **Sessão** | Vida do processo do app; a "fita" da sessão fica em memória |
| **Modo de ângulo** | `DEG` (graus) ou `RAD` (radianos), aplicado às funções trigonométricas |
| **Viewport** | Janela `[xMin, xMax] × [yMin, yMax]` exibida no gráfico |
| **Amostragem** | Avaliação de `f(x)` em pontos do viewport para desenhar a curva |

## 4. Fora do escopo (por enquanto)

- Álgebra simbólica (simplificar `x + x` para `2x`) e solução passo a passo: exigiriam AST (ver `docs/algoritmos-calculadora.md`, Parte 2 §2).
- Outras grandezas de conversão (comprimento, massa, temperatura…), Mach e taxa de transferência (Mbit/s): só com spec própria (specs 17 e 18, R10/R6).
- Sincronização em nuvem, contas e rede: o app é 100% offline.
- Gráficos 3D, polares e paramétricos.
