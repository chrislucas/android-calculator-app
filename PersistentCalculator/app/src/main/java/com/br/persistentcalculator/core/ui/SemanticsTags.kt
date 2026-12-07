package com.br.persistentcalculator.core.ui

/** `testTag`s do app. Cada spec acrescenta as suas; testes de UI só localizam nós por estas constantes. */
object SemanticsTags {
    const val CALCULATOR_SCREEN = "calculator_screen"
    const val CALCULATOR_SNACKBAR = "calculator_snackbar"

    // Visor da calculadora (spec 03)
    const val DISPLAY_EXPRESSION = "calculator_display_expression"
    const val DISPLAY_RESULT = "calculator_display_result"
    const val DISPLAY_GHOST_CLOSINGS = "calculator_display_ghost_closings"

    // Barra da calculadora (spec 03)
    const val TOOLBAR_HISTORY = "calculator_toolbar_history"
    const val TOOLBAR_GRAPH = "calculator_toolbar_graph"
    const val TOOLBAR_SCIENTIFIC = "calculator_toolbar_scientific"
    const val KEY_BACKSPACE = "calculator_key_backspace"

    // Teclado básico (spec 03): dígito n = KEY_DIGIT_PREFIX + n
    const val KEY_DIGIT_PREFIX = "calculator_key_digit_"
    const val KEY_DECIMAL = "calculator_key_decimal"
    const val KEY_PLUS = "calculator_key_plus"
    const val KEY_MINUS = "calculator_key_minus"
    const val KEY_MULTIPLY = "calculator_key_multiply"
    const val KEY_DIVIDE = "calculator_key_divide"
    const val KEY_PARENTHESIS = "calculator_key_parenthesis"

    /** Itens do menu do toque longo no `( )` (spec 09): prefixo + nome do `GroupingKind`. */
    const val KEY_OPEN_GROUP_PREFIX = "calculator_key_open_group_"
    const val KEY_PERCENT = "calculator_key_percent"
    const val KEY_TOGGLE_SIGN = "calculator_key_toggle_sign"
    const val KEY_CLEAR = "calculator_key_clear"
    const val KEY_EQUALS = "calculator_key_equals"

    // Modo científico (spec 04): tecla do painel = KEY_SCIENTIFIC_PREFIX + ScientificKeyId em minúsculas (ex.: `…_sin`)
    const val CALCULATOR_LOADING = "calculator_loading"
    const val DISPLAY_ANGLE_MODE = "calculator_display_angle_mode"
    const val SCIENTIFIC_PANEL = "calculator_scientific_panel"
    const val KEY_SECOND = "calculator_key_second"
    const val KEY_ANGLE_MODE = "calculator_key_angle_mode"
    const val KEY_SCIENTIFIC_PREFIX = "calculator_key_scientific_"

    // Fita da sessão e desfazer/refazer (spec 06)
    const val TOOLBAR_UNDO = "calculator_toolbar_undo"
    const val TOOLBAR_REDO = "calculator_toolbar_redo"
    const val SESSION_TAPE = "calculator_session_tape"
    const val SESSION_TAPE_LIST = "calculator_session_tape_list"
    const val SESSION_TAPE_TOGGLE = "calculator_session_tape_toggle"
    const val SESSION_TAPE_ENTRY_PREFIX = "calculator_session_tape_entry_"

    // Histórico (spec 07): item = HISTORY_ITEM_PREFIX + id da operação
    const val HISTORY_SCREEN = "history_screen"
    const val HISTORY_SNACKBAR = "history_snackbar"
    const val HISTORY_BACK = "history_back"
    const val HISTORY_MENU = "history_menu"
    const val HISTORY_CLEAR = "history_clear"
    const val HISTORY_CLEAR_DIALOG = "history_clear_dialog"
    const val HISTORY_CLEAR_CONFIRM = "history_clear_confirm"
    const val HISTORY_CLEAR_CANCEL = "history_clear_cancel"
    const val HISTORY_EMPTY = "history_empty"
    const val HISTORY_LIST = "history_list"
    const val HISTORY_SECTION_HEADER = "history_section_header"
    const val HISTORY_ITEM_PREFIX = "history_item_"
    const val HISTORY_ITEM_CONTINUATION = "history_item_continuation"
    const val HISTORY_DETAIL_SHEET = "history_detail_sheet"
    const val HISTORY_DETAIL_EXPRESSION = "history_detail_expression"
    const val HISTORY_DETAIL_RESULT = "history_detail_result"
    const val HISTORY_DETAIL_RPN = "history_detail_rpn"
    const val HISTORY_DETAIL_ANGLE_MODE = "history_detail_angle_mode"
    const val HISTORY_DETAIL_DATE = "history_detail_date"
    const val HISTORY_DETAIL_COPY = "history_detail_copy"
    const val HISTORY_DETAIL_DELETE = "history_detail_delete"
    const val HISTORY_DETAIL_CONTINUE = "history_detail_continue"
    const val HISTORY_DETAIL_EDIT = "history_detail_edit"
    const val HISTORY_DETAIL_LINEAGE = "history_detail_lineage"
    const val HISTORY_ITEM_CHILD_COUNT = "history_item_child_count"

    // Continuação de uma operação (spec 08)
    const val CONTINUATION_BANNER = "calculator_continuation_banner"
    const val CONTINUATION_DISCARD = "calculator_continuation_discard"

    // Tela da cadeia (spec 08): ancestral ou filha = LINEAGE_NODE_PREFIX + id da operação
    const val LINEAGE_SCREEN = "lineage_screen"
    const val LINEAGE_BACK = "lineage_back"
    const val LINEAGE_LIST = "lineage_list"
    const val LINEAGE_NODE_PREFIX = "lineage_node_"
    const val LINEAGE_CURRENT = "lineage_current"
    const val LINEAGE_CHILDREN_HEADER = "lineage_children_header"
    const val LINEAGE_NO_CHILDREN = "lineage_no_children"
    const val LINEAGE_BRANCH_POSITION = "lineage_branch_position"
    const val LINEAGE_PREVIOUS_BRANCH = "lineage_previous_branch"
    const val LINEAGE_NEXT_BRANCH = "lineage_next_branch"
    const val LINEAGE_CONTINUE = "lineage_continue"
    const val LINEAGE_EDIT = "lineage_edit"
    const val LINEAGE_NOT_FOUND = "lineage_not_found"

    // Gráficos (spec 11): itens da lista = prefixo + id da função; chip = GRAPH_CHIP_PREFIX + trecho inserido
    const val GRAPH_SCREEN = "graph_screen"
    const val GRAPH_LOADING = "graph_loading"
    const val GRAPH_CANVAS = "graph_canvas"
    const val GRAPH_TRACE_LABEL = "graph_trace_label"
    const val GRAPH_BACK = "graph_back"
    const val GRAPH_ANGLE_MODE = "graph_angle_mode"
    const val GRAPH_ZOOM_IN = "graph_zoom_in"
    const val GRAPH_ZOOM_OUT = "graph_zoom_out"
    const val GRAPH_FIT = "graph_fit"
    const val GRAPH_ADD_FUNCTION = "graph_add_function"
    const val GRAPH_NO_FUNCTIONS = "graph_no_functions"
    const val GRAPH_FUNCTION_FIELD_PREFIX = "graph_function_field_"
    const val GRAPH_FUNCTION_ERROR_PREFIX = "graph_function_error_"
    const val GRAPH_FUNCTION_VISIBILITY_PREFIX = "graph_function_visibility_"
    const val GRAPH_FUNCTION_REMOVE_PREFIX = "graph_function_remove_"
    const val GRAPH_CHIPS = "graph_chips"
    const val GRAPH_CHIP_PREFIX = "graph_chip_"

    // Análise de funções (spec 12): item da lista de pontos = prefixo + índice; linha da tabela = prefixo + índice
    const val GRAPH_ANALYZE = "graph_analyze"
    const val GRAPH_MENU = "graph_menu"
    const val GRAPH_MENU_TABLE = "graph_menu_table"
    const val GRAPH_MENU_CLEAR = "graph_menu_clear"
    const val GRAPH_POINTS_BUTTON = "graph_points_button"
    const val GRAPH_POINT_LIST = "graph_point_list"
    const val GRAPH_POINT_ITEM_PREFIX = "graph_point_item_"
    const val GRAPH_POINTS_TRUNCATED = "graph_points_truncated"
    const val GRAPH_POINTS_EMPTY = "graph_points_empty"
    const val GRAPH_POINT_CARD = "graph_point_card"
    const val GRAPH_POINT_COPY = "graph_point_copy"
    const val GRAPH_POINT_CLOSE = "graph_point_close"
    const val GRAPH_TABLE_SHEET = "graph_table_sheet"
    const val GRAPH_TABLE_START = "graph_table_start"
    const val GRAPH_TABLE_STEP = "graph_table_step"
    const val GRAPH_TABLE_ERROR = "graph_table_error"
    const val GRAPH_TABLE_ROW_PREFIX = "graph_table_row_"
    const val GRAPH_TABLE_TRUNCATED = "graph_table_truncated"
    const val GRAPH_CLEAR_DIALOG = "graph_clear_dialog"
    const val GRAPH_CLEAR_CONFIRM = "graph_clear_confirm"
    const val GRAPH_CLEAR_CANCEL = "graph_clear_cancel"

    // Tema claro e escuro (spec 13)
    const val THEME_REVEAL_HOST = "theme_reveal_host"
    const val THEME_TOGGLE = "theme_toggle"
}
