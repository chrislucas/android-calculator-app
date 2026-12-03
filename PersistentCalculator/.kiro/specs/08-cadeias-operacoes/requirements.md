# 08 — Cadeias de operações — Requisitos

## Introdução

Fecha os requisitos de persistência do comentário original: "permitir voltar a uma operação e continuar dela, gerando um novo registro cujo pai é a operação inicial" e "navegar entre as listas de operações". Uma operação continuada vira **pai**; a nova, **filha**; o caminho até a raiz é a **cadeia** (linhagem), e filhas do mesmo pai são **ramos**.

## Requisitos

### R1 — Continuar de uma operação
1. O detalhe do histórico (e a tela de cadeia, R2) SHALL oferecer duas ações:
   - **Continuar do resultado**: abre a calculadora com o resultado da operação exibido como "resultado exibido"; o próximo operador continua a partir dele.
   - **Editar expressão**: abre a calculadora com a expressão da operação no visor, pronta para editar.
2. Nos dois casos, a próxima operação gravada pelo `=` SHALL ter `parentId` = id da operação escolhida. Um **C** ou um dígito sobre o resultado (no primeiro caso) desfaz o vínculo (raiz nova), como na spec 05.
3. A navegação SHALL usar `CalculatorRoute(continueFromOperationId, mode)`; a calculadora mostra `Loading` enquanto carrega a operação e SHALL consumir o argumento **uma vez** (rotação ou volta à tela não recarrega por cima da edição).
4. Operação inexistente (apagada nesse meio-tempo) SHALL mostrar Snackbar "Operação não encontrada" e abrir a calculadora no estado atual.
5. Voltar para a calculadora SHALL reaproveitar a entrada existente da pilha (`popUpTo<CalculatorRoute> { inclusive = true }` + `launchSingleTop`), sem empilhar várias calculadoras.
6. O visor SHALL indicar a continuação ("continuando de `2+3 = 5`") enquanto houver `parentOperationId`, com ação para descartar o vínculo.

### R2 — Tela da cadeia
1. `OperationLineageRoute(operationId)` SHALL mostrar: a cadeia da raiz até a operação (linha do tempo vertical), a operação atual em destaque, e a lista de filhas (ramos) da operação atual.
2. Tocar num ancestral ou numa filha SHALL navegar para a cadeia daquela operação.
3. **Navegar entre ramos**: quando a operação atual tem irmãs (outras filhas do mesmo pai), SHALL haver controles "ramo anterior/próximo" com a posição ("ramo 2 de 3"), percorrendo as irmãs em ordem de timestamp.
4. A tela SHALL observar a operação atual: se for excluída, mostra o estado `NotFound` com ação de voltar.
5. O histórico SHALL oferecer **Ver cadeia** no detalhe e indicar, no item, quantas filhas a operação tem.

### R3 — Domínio
1. `OperationRepository.getLineage(id)` SHALL passar a devolver `OperationLineage?` (`ancestors, current, children, siblings, siblingIndex`; `null` se a operação não existe), montado no repositório a partir de `getLineage` e `getChildren` do DAO (spec 05). O `LineageViewModel` usa o repositório direto (sem UseCase).
2. A contagem de filhas por operação SHALL vir de uma consulta agregada (`LEFT JOIN … GROUP BY`), não de N consultas.
3. A conversão operação → estado inicial do editor (continuar do resultado / editar expressão) SHALL ficar num helper puro da calculadora, `ContinuationStateFactory`; o `CalculatorViewModel` busca a operação por `OperationRepository.getById` e aplica o helper.
