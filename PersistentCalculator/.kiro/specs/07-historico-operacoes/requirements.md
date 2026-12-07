# 07 — Histórico de operações — Requisitos

## Introdução

Primeira tela que lê o banco: **mostrar a lista de operações** gravadas (requisito "mostrar uma lista de operações" do comentário original), com detalhe, cópia do resultado, exclusão e limpeza. Vive em `feature.history`. Continuar de uma operação e navegar pelas cadeias vêm na spec 08.

## Requisitos

### R1 — Lista
1. A tela SHALL listar todas as operações, da mais recente para a mais antiga, agrupadas por dia com cabeçalhos "Hoje", "Ontem" e a data por extenso no locale (`3 de dezembro de 2026` / `December 3, 2026`).
2. Cada item SHALL mostrar a expressão (com o separador decimal do locale), o resultado formatado (`NumberFormatter`), a hora e um indicador quando a operação for continuação de outra (`parentId != null`), com descrição falada.
3. A lista SHALL reagir a mudanças do banco (nova operação aparece sem recarregar).
4. Sem operações, SHALL mostrar o estado vazio com ilustração/ícone e texto explicativo.

### R2 — Detalhe
1. Tocar num item SHALL abrir uma *bottom sheet* com: expressão, resultado completo (sem o corte de 12 dígitos), notação pós-fixa (RPN), modo de ângulo, data/hora, e as ações **Copiar resultado** e **Excluir**.
2. **Copiar resultado** SHALL copiar o valor completo para a área de transferência e mostrar confirmação (Snackbar; no Android 13+ o sistema já mostra a própria, então o Snackbar só aparece abaixo da API 33).

### R3 — Excluir
1. Excluir uma operação (no detalhe ou deslizando o item) SHALL escondê-la da lista na hora e mostrar Snackbar com **Desfazer**; a exclusão no banco SHALL acontecer só quando o Snackbar sumir sem desfazer.
2. Filhas de uma operação excluída SHALL continuar existindo, viradas raízes (`ON DELETE SET NULL`, spec 05).
3. **Limpar histórico** (menu da barra) SHALL pedir confirmação num diálogo e então apagar todas as operações do banco **e** a fita da sessão (spec 06). `OperationRepository.deleteAll()` passa a limpar as duas fontes (o repositório coordena banco + fita); o `HistoryViewModel` usa o repositório direto, sem UseCase. Se a limpeza falhar, SHALL manter a lista e mostrar Snackbar com `R.string.history_clear_error` (en/pt-BR).

### R4 — Navegação
1. O botão de histórico da calculadora SHALL abrir `HistoryRoute`; voltar SHALL retornar à calculadora no mesmo estado.
2. A tela SHALL seguir MVVM + MVI: `HistoryUiState` (`Loading`, `Empty`, `Content`), `HistoryUiEvent`, `HistoryUiEffect` (`ShowUndoDelete`, `CopyToClipboard`, `ShowMessage`, `NavigateBack`).

### R5 — Desempenho
1. A lista SHALL usar `LazyColumn` com `key = operation.id` e `contentType`; com 5 000 operações a rolagem SHALL continuar responsiva (verificado com dados de teste no emulador; se não for, registrar e abrir spec de Paging 3).
