# 16 — Autocompletar no campo de função do gráfico — Tarefas

- [ ] 1. Domínio com **TDD** (teste primeiro): `SuggestionCandidate`, `Fragment` e `FunctionSuggester` (`fragmentBefore`, `suggest`) em `:feature:graph:domain`; `FunctionSuggesterTest` com os casos do design §6; cobertura do módulo ≥ 90% (R1, R2, R5.1).
- [ ] 2. Apresentação:
  - strings `graph_chip_asin/acos/atan/log/exp` e o plural `cd_graph_suggestions` (en e pt-BR);
  - `rememberSuggestionCandidates()`;
  - `TextFieldValue.replacingFragment` e o teste dela;
  - `SuggestionRow` com previews nos dois temas;
  - troca chips ↔ sugestões no `FunctionInputList`;
  - tags em `SemanticsTags` (R2.4, R3, R4).
- [ ] 3. Robolectric em pt-BR e en, conforme o design §6 (R3, R4).
- [ ] 4. Emulador: digitar `se`, `ab`, `p` e `sen` em pt-BR e en, com fonte 200% e em paisagem, e anotar no PR. TalkBack real, se possível.
- [ ] 5. Documentação: `docs/tecnico/03-desenho-dos-graficos.md` (seção do campo de função) e o total de testes no README.
- [ ] 6. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] Em pt-BR, `se` sugere `sen(` e `sen⁻¹(`; em en, `si` sugere `sin(` e `sin⁻¹(` (teste e emulador).
- [ ] Aceitar uma sugestão gera um único `TextChanged`, com o cursor logo depois do texto inserido.
- [ ] Os chips voltam quando não há fragmento ou quando nada casa; a altura da área não muda.
- [ ] `FunctionSuggester` sem `android.*`, com os testes escritos antes do código (histórico de commits).
- [ ] Nenhum texto literal novo na UI; strings em en e pt-BR.
