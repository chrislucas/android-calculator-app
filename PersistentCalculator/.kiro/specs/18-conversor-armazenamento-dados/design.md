# 18 — Conversor de unidades: armazenamento de dados — Design

## 1. O que muda

| Parte | Mudança |
|---|---|
| `feature.converter.domain.model.DataUnit` | **novo** `enum` com as 14 unidades de R1.1 |
| `UnitCategory` | nova entrada `DATA_STORAGE("data_storage", DataUnit.entries, GIGABYTE, GIBIBYTE)` |
| `UnitLabels` | ramos novos no `when` (o compilador exige), com `supportingText` (definição) e `supportingTextSpoken` |
| `SimpleUnitSelector` | **novo** seletor de uma parte; `ConverterContent` escolhe o seletor pela categoria |
| Menu lateral (`app`) | ícone e texto do item `Converter(DATA_STORAGE)`; o item já sai de `UnitCategory.entries` (spec 17, design §5.1) |
| strings en/pt-BR | `converter_category_data_storage`, e por unidade `unit_<id>_symbol`, `_name`, `_definition`, `_definition_spoken` |
| Ícone | `ic_storage` (Material Symbols, Apache 2.0), em `docs/FONTES.md` |
| **Sem mudança** | `UnitConverter`, `ExactFactor`, `ConversionInput`, `ConverterViewModel`, repositório, regras de pilha do `AppNavHost`, calculadora |

## 2. Domínio

```kotlin
enum class DataUnit(override val id: String, override val factor: ExactFactor) : MeasurementUnit {
    BIT("bit", bits(1)),
    KILOBIT("kilobit", bits(1_000)),
    MEGABIT("megabit", bits(1_000_000)),
    GIGABIT("gigabit", bits(1_000_000_000)),
    TERABIT("terabit", bits(1_000_000_000_000)),
    BYTE("byte", bytes(1)),
    KILOBYTE("kilobyte", bytes(1_000)),
    MEGABYTE("megabyte", bytes(1_000_000)),
    GIGABYTE("gigabyte", bytes(1_000_000_000)),
    TERABYTE("terabyte", bytes(1_000_000_000_000)),
    KIBIBYTE("kibibyte", bytes(1L shl 10)),
    MEBIBYTE("mebibyte", bytes(1L shl 20)),
    GIBIBYTE("gibibyte", bytes(1L shl 30)),
    TEBIBYTE("tebibyte", bytes(1L shl 40)),
}
// bits(n) = ExactFactor.ratio(n); bytes(n) = ExactFactor(BigInteger.valueOf(n) × BITS_PER_BYTE)
```

- Base da categoria: **bit**. Fatores inteiros, então qualquer conversão é `valor × fatorOrigem / fatorDestino`, já coberta pela divisão única do `UnitConverter`.
- `MeasurementUnit` é `sealed`: `DataUnit` fica no mesmo pacote de `SpeedUnit` (no mesmo módulo, se o domínio virar módulo).

## 3. Tabela de referência (`DataUnitConversionTest`)

Comparação por `compareTo` com o valor **completo** (R1.4: exatas com valor 1, sem arredondar):

| Valor | De | Para | Esperado |
|---|---|---|---|
| 1 | B | bit | 8 |
| 1 | bit | B | 0,125 |
| 1 | MB | Mbit | 8 |
| 100 | Mbit | MB | 12,5 |
| 1 | GB | MB | 1000 |
| 1 | GiB | MiB | 1024 |
| 1 | GiB | GB | 1,073741824 |
| 1 | GB | GiB | 0,931322574615478515625 |
| 1 | TB | GiB | 931,322574615478515625 |
| 1 | TB | TiB | 0,9094947017729282379150390625 |
| 1 | TiB | B | 1 099 511 627 776 |
| 1 | kB | KiB | 0,9765625 |
| 1 | Tbit | KiB | 122 070 312,5 |
| 1 | bit | TiB | 1,136868377216160297393798828125 × 10⁻¹³ (2⁻⁴³, 31 dígitos) |

Mais, por teste parametrizado: identidade nas 14 unidades e ida e volta nos 182 pares com `1`, `0,5` e `123456789012345` (critério da spec 17, R2.3); com valor `1`, `result.precision() <= 34` e `result × fatorDestino == fatorOrigem` exatamente (R1.4).

`DataUnitTest`: ids únicos e estáveis (lista literal), ordem de R1.1, fatores de R1.1.

## 4. Apresentação

- **Seletor:** `ConverterContent` escolhe por `category`: `SPEED` → `SpeedUnitSelector` (17); `DATA_STORAGE` → `SimpleUnitSelector`, um `ExposedDropdownMenuBox` com as 14 unidades (símbolo em destaque, nome e definição na segunda linha). O `when` sobre `UnitCategory` é exaustivo: categoria nova sem seletor não compila.
- **Definição:** a linha de apoio já existe (17, design §4.2); aqui ganha conteúdo. Descrição falada da opção: `%1$s, %2$s` (nome, `definition_spoken`), com pt-BR "dez à sexta bytes", "dois à vigésima bytes"; en "ten to the sixth bytes", "two to the twentieth bytes".
- **Lista de todas as unidades:** 13 linhas; a linha de filtros de tempo não aparece porque nenhuma unidade é `SpeedUnit.Compound` (17, design §4.2). Sem cabeçalhos de grupo: a definição e a ordem bits → bytes SI → bytes IEC bastam.
- **Menu lateral:** o item `Converter(DATA_STORAGE)` aparece sozinho, por vir de `UnitCategory.entries`; esta spec só dá o ícone (`ic_storage`) e o texto (`converter_category_data_storage`) no mapeamento do `AppDrawer`, também por `when` exaustivo.

## 5. Decisões

| # | Decisão | Alternativa | Motivo |
|---|---|---|---|
| D1 | SI e IEC como unidades separadas | Chave "MB binário" | Decisão do autor; sem ambiguidade e sem estado extra. |
| D2 | Base em bit | Base em byte | Fatores todos inteiros, incluindo `bit` (com base em byte, bit seria 1/8). |
| D3 | Item próprio no menu lateral | Abas no conversor | Decisão do autor (um item por categoria, spec 17 D6). |
| D4 | Seletor simples separado do composto | Um seletor genérico para as duas | Velocidade escolhe distância e tempo; armazenamento escolhe de uma lista. Um seletor genérico seria mais complexo que os dois juntos. |
| D5 | Definição na linha de apoio, sem cabeçalhos de grupo | Grupos "bits / bytes (SI) / bytes (binário)" no menu | Grupos mudariam o modelo (`UnitGroup`); a definição resolve a dúvida MB × MiB onde ela aparece. |

**Decisões de UseCase:** nenhuma; nada muda na política da 17.

## 6. Testes mínimos

- `DataUnitTest` e `DataUnitConversionTest` (§3), sem tocar no `UnitConverterTest` da 17.
- `ConverterViewModelTest` (casos novos, código do ViewModel intocado): rota `data_storage` abre com GB → GiB e entrada `1`; par gravado de armazenamento não afeta o de velocidade.
- `DataStoreConverterPreferencesRepositoryTest` (casos novos): pares por categoria independentes.
- `ConverterScreenRobolectricTest` (en e pt-BR): título "Armazenamento de dados"; `1` GB mostra `0,931322574615` GiB (pt-BR) e `0.931322574615` (en); o menu de unidades mostra `10⁹ bytes` em GB e `2³⁰ bytes` em GiB; sem filtros de tempo; 13 linhas na lista; descrição falada da opção com a definição por extenso.
- `AppDrawerRobolectricTest` (casos novos): item Armazenamento de dados abaixo de Velocidade; selecionado quando aberto; trocar Velocidade ↔ Armazenamento não empilha (voltar vai à calculadora).
- Ponta a ponta com a `MainActivity`: abrir o menu, Armazenamento de dados, converter `1 TB` para `GiB` (`931,322574615`), recriar a Activity, conferir a categoria e o par.
