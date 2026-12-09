# 18 — Conversor de unidades: armazenamento de dados — Requisitos

## Introdução

A spec 17 criou o menu lateral e o conversor com a categoria velocidade. Esta spec acrescenta a categoria **armazenamento de dados**: bits e bytes, de bit a tera, com os prefixos **SI** (decimais: 1 MB = 1 000 000 bytes, como fabricantes de disco e operadoras) e **IEC** (binários: 1 MiB = 1 048 576 bytes, o que sistemas operacionais costumam mostrar) como unidades **separadas**.

É a prova do requisito R6.3 da spec 17: a categoria nova entra sem mudar o `UnitConverter` nem o `ConverterViewModel`. Na interface, ela ganha um item próprio no menu lateral e um seletor de unidade simples (uma lista), porque suas unidades não são compostas como as de velocidade.

Decisões do autor (2026-12-08): SI e IEC separados (sem "MB = 1024²"); escala completa de bit a tera; um item de menu por categoria.

## Requisitos

### R1 — Unidades de armazenamento
1. A categoria armazenamento de dados SHALL ter estas unidades, nesta ordem, com fator **inteiro** em bits:

   | id | Símbolo | Nome en / pt-BR | Definição exibida | Fator (bits) |
   |---|---|---|---|---|
   | `bit` | bit | bit / bit | — | 1 |
   | `kilobit` | kbit | kilobit / quilobit | 10³ bits | 10³ |
   | `megabit` | Mbit | megabit / megabit | 10⁶ bits | 10⁶ |
   | `gigabit` | Gbit | gigabit / gigabit | 10⁹ bits | 10⁹ |
   | `terabit` | Tbit | terabit / terabit | 10¹² bits | 10¹² |
   | `byte` | B | byte / byte | 8 bits | 8 |
   | `kilobyte` | kB | kilobyte / quilobyte | 10³ bytes | 8 × 10³ |
   | `megabyte` | MB | megabyte / megabyte | 10⁶ bytes | 8 × 10⁶ |
   | `gigabyte` | GB | gigabyte / gigabyte | 10⁹ bytes | 8 × 10⁹ |
   | `terabyte` | TB | terabyte / terabyte | 10¹² bytes | 8 × 10¹² |
   | `kibibyte` | KiB | kibibyte / kibibyte | 2¹⁰ bytes | 8 × 2¹⁰ |
   | `mebibyte` | MiB | mebibyte / mebibyte | 2²⁰ bytes | 8 × 2²⁰ |
   | `gibibyte` | GiB | gibibyte / gibibyte | 2³⁰ bytes | 8 × 2³⁰ |
   | `tebibyte` | TiB | tebibyte / tebibyte | 2⁴⁰ bytes | 8 × 2⁴⁰ |

2. Toda combinação SHALL ser convertível: 182 pares distintos mais as 14 identidades.
3. Os símbolos seguem o SI e a IEC 80000-13: `k` minúsculo nos decimais, `Ki` nos binários, `B` para byte. São iguais em en e pt-BR (`translatable="false"`).
4. Com valor 1, toda conversão SHALL ser **exata**, sem arredondamento: os fatores só têm 2 e 5 nos denominadores das razões, e o resultado mais longo (como `1 bit` em `TiB` = 2⁻⁴³) tem 31 dígitos significativos, dentro dos 34 do DECIMAL128.

### R2 — Mesma base da spec 17
1. A conversão SHALL usar o `UnitConverter` da spec 17 **sem mudança** (R2 da 17: frações exatas, uma divisão, DECIMAL128).
2. O `ConverterViewModel` SHALL continuar **sem mudança** de código. A categoria nova entra pelo `UnitCategory`, pela rota e pelos textos (R6.3 da 17).
3. Teclado, resultado, inverter, copiar e persistência do valor SHALL funcionar como na velocidade (R3, R4.1, R4.2, R4.4 e R7 da 17).

### R3 — Acesso pelo menu lateral
1. O menu lateral SHALL ganhar, na seção **Conversores**, o item **Armazenamento de dados** (ícone próprio), abaixo de Velocidade. Ele abre o conversor nessa categoria (`ConverterRoute("data_storage")`), com o título "Armazenamento de dados".
2. Trocar entre Velocidade e Armazenamento pelo menu SHALL substituir o conversor aberto, sem empilhar (R8.5 da 17); o item da categoria aberta aparece selecionado.
3. Cada categoria SHALL lembrar o próprio par de unidades (chaves `converter_data_storage_from/_to`). Na primeira vez, o par SHALL ser **GB → GiB** (a confusão mais comum: o disco de "1 TB" que o sistema mostra como 931 GiB).

### R4 — Escolha das unidades e lista
1. Origem e destino SHALL ser escolhidos num menu único com as 14 unidades, na ordem de R1.1, cada uma com símbolo, nome e a **definição** (coluna "Definição exibida") na linha de apoio da spec 17, para deixar clara a diferença entre `MB` e `MiB`.
2. A definição SHALL ser falada pelo TalkBack depois do nome ("megabyte, dez à sexta bytes"), com texto próprio para leitura em resource (`unit_<id>_definition_spoken`), porque o leitor não lê expoentes sobrescritos.
3. A lista de todas as unidades SHALL mostrar as 13 outras unidades, sem a linha de filtros de tempo (que é só de unidades compostas).
4. Escolher como origem a unidade que já é o destino (ou o contrário) SHALL inverter as duas (R5.2 da 17).

### R5 — Qualidade
1. Testes da tabela de referência (design §3), das identidades e da ida e volta nos 182 pares, sem mudar os testes da spec 17.
2. Nenhum texto literal na UI; strings em en e pt-BR.
3. Sem mudança no motor de expressões, no banco nem na calculadora.

### R6 — Fora do escopo
- Taxa de transferência (Mbit/s, MB/s) e tempo de download: seria uma categoria composta (dados ÷ tempo), com spec própria. A composição da spec 17 (`Compound`) é o ponto de partida.
- Prefixos binários de bits (`Kibit`, `Mibit`), petabyte e acima.
- "MB = 1024²" (convenção JEDEC/Windows) como opção: a tela mostra MiB, e a definição deixa a diferença visível.
