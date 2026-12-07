# 15 — Benchmarks e diagnóstico de desempenho — Requisitos

## Introdução

Hoje o desempenho do app tem poucos números ([`docs/tecnico/03`](../../../docs/tecnico/03-desenho-dos-graficos.md) §8):
- um teto de sanidade de 20 ms para a amostragem numa JVM de desenvolvimento;
- um "~0,6 ms" sem aparelho nem função registrados;
- o marco M4, medido no emulador com a GPU do computador: p50 de 17 ms e 1,15% de quadros atrasados.

Nenhuma dessas medidas diz onde o app gasta tempo num celular de verdade, nem se ele piora de uma versão para outra.

Esta spec cria a infraestrutura para medir no aparelho físico e mede:
- **Microbenchmark:** o custo isolado do motor de expressões, da amostragem, da análise, dos eixos e do banco;
- **Macrobenchmark:** o que o usuário sente, ou seja, a inicialização, a digitação na calculadora, os gestos no gráfico e o histórico com muitos dados;
- **Baseline Profile:** gerado e embarcado no app, com o ganho medido.

O resultado é um documento de desempenho com uma linha de base, metas por fluxo, os gargalos encontrados (com a evidência do trace) e as correções propostas. **As correções não fazem parte desta spec.** Cada uma vira uma spec ou um PR próprio, medido antes e depois com esta infraestrutura.

Depende da spec 14 (módulos `:core:expression`, `:feature:graph:domain` e `:core:database`).

**Decisões do autor (2026-12-07):**
- medição em aparelho físico;
- módulos extraídos na spec 14;
- Macrobenchmark de inicialização, calculadora, gráfico e histórico com cadeias;
- Microbenchmark do motor, da amostragem, da análise e do banco;
- Baseline Profile gerado e embarcado;
- a CI só compila os módulos de benchmark;
- resultados com linha de base e metas, sem reprovar o build.

O [design](./design.md) explica em detalhe como cada benchmark funciona, o que mede e com quais critérios.

## Requisitos

### R1 — Módulos e build
1. SHALL existir o módulo `:benchmark:micro`:
   - biblioteca Android com o plugin `androidx.benchmark`;
   - código em `src/androidTest`;
   - dependências de `:core:expression`, `:feature:graph:domain` e `:core:database`.
2. SHALL existir o módulo `:benchmark:macro`:
   - módulo de teste Android (`com.android.test`) com o plugin `androidx.baselineprofile`, apontando para o `:app`;
   - contém os Macrobenchmarks e os geradores de Baseline Profile.
3. Os dois módulos SHALL aplicar convention plugins novos do `build-logic` (`persistentcalculator.benchmark.micro` e `persistentcalculator.benchmark.macro`), com qualidade (detekt, ktlint, Lint) e trava de avisos.
4. As versões SHALL ser as estáveis no Maven do Google na data da execução. No planejamento, eram:
   - `androidx.benchmark` 1.5.0;
   - `profileinstaller` 1.4.1;
   - `uiautomator` 2.4.1;
   - `tracing` 2.0.5.
5. A CI SHALL **compilar** os dois módulos e o APK `benchmarkRelease`, sem rodar nada. A medição é local, no aparelho.

### R2 — Preparação do app para medir
1. A raiz da UI SHALL expor as `testTag` como resource id (`testTagsAsResourceId = true`), para o UiAutomator achar os elementos pelas tags de `SemanticsTags`.
2. A calculadora SHALL avisar quando está totalmente desenhada (`ReportDrawnWhen`, quando o estado sai de `Loading`), para a métrica de inicialização medir até a tela utilizável, e não só até o primeiro quadro.
3. O app SHALL marcar **seções de trace** com nomes estáveis (lista fechada no design §4.2) nos pontos que importam:
   - prévia ao vivo e fechamentos fantasmas;
   - amostragem por pedido e por função;
   - análise, eixos e desenho do gráfico;
   - carga do histórico e da linhagem;
   - inicialização do Koin.

   As seções SHALL envolver só código síncrono: início e fim na mesma thread.
4. SHALL existir um ponto de entrada de **preparação de dados** (semente) para os benchmarks:
   - cria cenários determinísticos: histórico com N operações, cadeias profundas e conjuntos de funções no gráfico;
   - limpa o estado;
   - existe **só** nos tipos de build de benchmark. A busca nas classes do APK `release` SHALL provar que ele não existe lá.
5. Nada do R2 SHALL mudar o comportamento visível do app. Os 925 testes continuam verdes, e os testes novos cobrem a semente.

### R3 — Microbenchmark (design §5)
1. **Motor de expressões (MB-E):**
   - compilação;
   - avaliação em `BigDecimal` a partir do texto e já compilada;
   - avaliação em `Double` por chamada;
   - fechamentos fantasmas;

   tudo sobre um corpus fixo de expressões curtas, científicas, longas e aninhadas.
2. **Amostragem (MB-S):** `FunctionSampler.sample` para 8 funções × 2 larguras (celular e tablet), com a mesma margem de 25% do app, mais o conjunto de 3 funções do marco M4 somado.
3. **Análise e eixos (MB-A):**
   - `FunctionAnalyzer.analyze` com 1, 3 e 6 funções;
   - cada buscador isolado;
   - a granularidade do cancelamento;
   - `ValueTableBuilder` com 200 linhas;
   - `AxisTicks.compute` (roda na main a cada quadro).
4. **Banco (MB-D):** em banco em arquivo, com 1 000 e 10 000 operações:
   - gravação;
   - consulta do histórico com o número de filhas;
   - linhagem com profundidade 10, 100 e 1 000;
   - filhas de um nó;
   - limpeza;
   - a comparação com o banco em memória.
5. Cada benchmark SHALL registrar tempo (mínimo, mediana, máximo, coeficiente de variação) e **alocações por iteração**.

### R4 — Macrobenchmark (design §6)
1. **Inicialização (MC-1):**
   - fria e morna;
   - sem perfil, com Baseline Profile e com compilação total;
   - com o banco vazio e com 10 000 operações;
   - métricas: primeiro quadro (TTID), tela utilizável (TTFD) e seção do Koin.
2. **Calculadora (MC-2):** uma expressão longa digitada tecla a tecla, `=`, abrir e fechar o painel científico, trocar o tema. Métricas: quadros e seções da prévia e dos fechamentos fantasmas.
3. **Gráfico (MC-3):** com 1, 3 e 6 funções, arrastar com inércia, pinçar e tocar duas vezes. A análise é medida à parte, depois que o gesto para. Métricas: quadros e seções de amostragem, desenho, eixos e análise.
4. **Histórico e cadeias (MC-4):** com 1 000 e 10 000 operações, abrir o histórico, rolar, abrir a linhagem de um nó a 1 000 níveis de profundidade e trocar de ramo. Métricas: tempo até o conteúdo, quadros na rolagem e seções de carga.
5. Todo cenário SHALL guardar o trace do Perfetto de cada iteração, para a análise dos gargalos.

### R5 — Baseline Profile (design §7)
1. Os geradores SHALL percorrer a inicialização (perfil de inicialização) e as jornadas críticas: digitação com o painel científico, gráfico com gestos e histórico com rolagem.
2. Os perfis gerados (`baseline-prof.txt` e `startup-prof.txt`) SHALL ser versionados no `:app`, e o `profileinstaller` SHALL instalá-los em instalações fora da Play Store.
3. O perfil SHALL ser aceito só se o MC-1 frio, com perfil, tiver **mediana de TTID ≤ 90%** da mediana sem perfil, e se nenhum cenário de quadros piorar além da variação medida entre duas rodadas.
4. O efeito do R8 (`release` hoje sem minificação) SHALL ser medido como **experimento**. Ligar o R8 no `release` fica como proposta, não como mudança desta spec.

### R6 — Protocolo de medição (design §3)
1. O aparelho de referência SHALL ser físico, com Android 13 ou mais novo (API 33+). Abaixo disso, o Baseline Profile exige root, e o atraso de quadro (`frameOverrunMs`) exige API 31+. Modelo, SoC, RAM, versão do Android e taxa de atualização da tela SHALL ser registrados. **Aparelho escolhido pelo autor: Samsung Galaxy Tab S9** (design §3.1).
2. Um script SHALL:
   - conferir o aparelho, recusando emulador fora do modo de verificação;
   - registrar o ambiente;
   - rodar as suítes;
   - copiar o JSON e os traces para `benchmark-results/<data>_<modelo>/` (fora do git).
3. Um segundo script SHALL resumir os resultados em tabelas Markdown e comparar cada número com as metas de `benchmark/metas.json`. Ele marca ✅, ❌ ou "diagnóstico", **sem reprovar o build**.
4. Um resultado SHALL valer só se cumprir os critérios de validade do design §3.4: coeficiente de variação, diferença entre rodadas e ausência de aquecimento térmico. Um número que não vale é repetido ou registrado como instável, nunca usado em silêncio.
5. SHALL existir um modo de verificação no emulador (`dryRun`): cada benchmark roda uma vez para provar que funciona. Os números desse modo nunca são registrados como medição.

### R7 — Diagnóstico e documento
1. SHALL ser criado `docs/tecnico/05-desempenho.md` (design §8) com:
   - o aparelho;
   - o método;
   - a tabela de cada cenário com a meta e o status;
   - os achados;
   - como reproduzir.
2. Cada meta não atingida e cada cenário marcado como "diagnóstico" que mostre custo dominante SHALL virar um **achado**, com:
   - a evidência do trace (thread, seção e duração);
   - a causa provável;
   - a correção proposta;
   - o ganho esperado.
3. As hipóteses levantadas na leitura do código (design §8.2, H1 a H8) SHALL ser confirmadas ou descartadas, cada uma com o número que decide.
4. O README da raiz e a seção 8 do `docs/tecnico/03` SHALL apontar para o documento novo.
