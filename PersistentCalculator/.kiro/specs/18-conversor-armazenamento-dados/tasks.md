# 18 — Conversor de unidades: armazenamento de dados — Tarefas

- [ ] 1. Domínio com **TDD** (teste primeiro): `DataUnitTest` e `DataUnitConversionTest` com a tabela do design §3, identidades e ida e volta dos 182 pares; depois `DataUnit` e `UnitCategory.DATA_STORAGE`. `UnitConverter` e os testes da 17 intocados (R1, R2.1).
- [ ] 2. Textos e ícone: símbolos (`translatable="false"`), nomes, `definition` e `definition_spoken` das 14 unidades; `converter_category_data_storage`, em en e pt-BR; ramos novos no `UnitLabels`; `ic_storage` e `docs/FONTES.md` (R1.3, R4.1, R4.2, R5.2).
- [ ] 3. Tela: `SimpleUnitSelector` e a escolha do seletor por categoria no `ConverterContent`; previews nos dois temas (estado inicial GB → GiB e menu de unidades aberto) (R4).
- [ ] 4. Menu lateral: ícone e texto do item de armazenamento no `AppDrawer`; preview com o item selecionado (R3.1, R3.2).
- [ ] 5. Testes de ViewModel, repositório, tela (en e pt-BR), menu e ponta a ponta, conforme o design §6, **sem mudar o código do `ConverterViewModel`** (R2.2, R3).
- [ ] 6. Emulador (360 dp, fonte 200%, paisagem, tema claro e escuro): abrir pelo menu, `1 TB → GiB`, `100 Mbit → MB`, menu de unidades com as definições, TalkBack lendo a definição por extenso, trocar para Velocidade e de volta (pares mantidos), matar o processo e reabrir. Anotar no PR.
- [ ] 7. Documentação: `docs/tecnico/06-conversao-de-unidades.md` (seção de armazenamento: SI × IEC, por que exato com valor 1); total de testes no README.
- [ ] 8. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] `1 GB` dá exatamente `0,931322574615478515625 GiB` no domínio e `0,931322574615` na tela (pt-BR).
- [ ] Os 182 pares convertem; identidade e ida e volta verdes; com valor 1, todos exatos.
- [ ] `git diff main -- '*UnitConverter.kt' '*ConverterViewModel.kt'` vazio no PR (R2).
- [ ] Menu lateral com Conversores › Velocidade e Armazenamento de dados; trocar entre os dois não empilha; cada categoria mantém o próprio par.
- [ ] Menu de unidades mostra `10⁶ bytes` em MB e `2²⁰ bytes` em MiB; TalkBack lê a definição por extenso.
- [ ] Nenhum texto literal novo na UI; strings em en e pt-BR.
