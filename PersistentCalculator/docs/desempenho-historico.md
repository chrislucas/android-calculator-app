# Desempenho do histórico com 5 000 operações (spec 07, R5)

> Registro da verificação de R5.1 ("com 5 000 operações a rolagem SHALL continuar responsiva; se não for, registrar e abrir spec de Paging 3"), feita em 2026-12-04.
>
> O texto segue a ordem em que as coisas aconteceram: cada medição, o problema que ela mostrou, a hipótese e o que foi feito. No fim há a conclusão, os limites da medição e o roteiro para repetir.

## 1. O que precisava ser verificado

A tela de histórico mostra todas as operações gravadas numa `LazyColumn`:
- a lista é agrupada por dia;
- cada item tem `key = operation.id`;
- há dois `contentType`, um para cabeçalho e outro para linha.

O requisito pede que a rolagem continue fluida com 5 000 operações. Se não continuar, a resposta prevista é paginar com Paging 3.

Duas perguntas são diferentes e precisam de medições diferentes:

1. **A rolagem fica mais lenta quando o histórico cresce?** Isso decide se precisa de Paging. Uma `LazyColumn` só compõe as linhas visíveis. Então o custo por quadro não deveria depender do total, e o que cresce com o total é o trabalho feito **antes** da lista:
   - a leitura do Room;
   - o agrupamento por dia (`HistorySectionMapper`), que roda a cada mudança do banco.
2. **A rolagem é fluida em termos absolutos?** Isso depende do aparelho, do build e do renderizador, não só do app.

## 2. Montagem

### 2.1 Aparelho

Não havia aparelho conectado (`adb devices` vazio). Usei o AVD `Pixel_Tablet_Google_Api`, o mesmo das verificações manuais das specs 04 e 05: tablet de 2560×1600, imagem Google APIs, host Apple Silicon.

### 2.2 Dados: 5 000 operações reais no banco do app

Gerar 5 000 contas pela UI seria lento e não reproduzível. Por isso, um script Python gera um SQL com:
- 5 000 `INSERT`s numa transação só;
- datas espalhadas por 60 dias (61 dias distintos no fuso do aparelho);
- 30% das contas como continuação da anterior (`parent_id`), para o ícone de continuação aparecer;
- semente fixa (`random.seed(7)`), para o resultado ser sempre o mesmo.

O resultado conferido no banco foi **5 000 linhas, 1 583 com `parent_id` e 61 dias distintos**.

Para escrever no banco privado do app, usei `run-as`, que exige build *debuggable*, e o `sqlite3` que já vem na imagem (`/system/bin/sqlite3`):

```bash
adb push seed5000.sql /data/local/tmp/seed5000.sql
adb shell "run-as com.br.persistentcalculator sh -c 'sqlite3 databases/persistent_calculator.db < /data/local/tmp/seed5000.sql'"
adb shell "run-as com.br.persistentcalculator sqlite3 databases/persistent_calculator.db \
  'SELECT count(*), count(parent_id), count(DISTINCT date(timestamp/1000, \"unixepoch\")) FROM operations;'"
# 5000|1583|61
```

**Problema 1: o banco não existia depois de abrir o app.**
- **Causa:** o Room cria o arquivo na primeira consulta, não no `databaseBuilder`. A calculadora só toca no banco no `=`.
- **Solução:** abrir o histórico uma vez pela UI. A consulta `observeAll()` cria o banco já com o schema e o `identity_hash` do Room. Assim evitei criar tabela à mão, o que arriscaria um schema diferente do que o Room valida.
- **Como:** o toque usa a posição do botão "History" lida de um `uiautomator dump`.
- **Antes de escrever:** `am force-stop`, para o app não estar com o banco aberto.

### 2.3 Medição da rolagem

Para cada cenário:
1. Abrir o app e o histórico.
2. Zerar as estatísticas com `dumpsys gfxinfo <pacote> reset`.
3. Fazer 40 *flings* para baixo e 20 para cima com `input swipe` de 80 ms.
4. Ler `dumpsys gfxinfo`: quadros, % de jank, percentis p50/p90/p99 e "Slow UI thread".

A referência é o vsync de 60 Hz do AVD, ou seja, ~16,7 ms por quadro. Um p50 de 17 ms significa "dentro do quadro".

## 3. Linha do tempo: problemas e soluções

### 3.1 Primeira medição (build de debug): 96% dos quadros com jank

| Build | Itens | Quadros | Jank | p50 / p90 / p99 | Slow UI thread |
|---|---|---|---|---|---|
| debug | 5 000 | 253 | 96,44% | 73 / 133 / 200 ms | 166 |

Isso seria motivo para abrir a spec de Paging, se a causa fosse o tamanho da lista. Antes de concluir, separei as três causas possíveis: o build, o renderizador e a quantidade de itens.

**Hipótese 1: o build de debug.** Num app *debuggable*, o Compose roda bem mais devagar: sem otimizações de ART para código depurável e com checagens extras. Medição de debug não representa o usuário.

### 3.2 Build de release sem mexer no `build.gradle.kts`: quase igual

**Problema 2: o release precisa de assinatura para instalar, e o projeto não tem `signingConfig` de release.** Mudar o build só para medir seria escopo a mais.
- **Solução:** passar a assinatura por propriedades injetadas do AGP, com a chave de debug local. Nenhum arquivo do projeto muda:

```bash
./gradlew :app:assembleRelease \
  -Pandroid.injected.signing.store.file=$HOME/.android/debug.keystore \
  -Pandroid.injected.signing.store.password=android \
  -Pandroid.injected.signing.key.alias=androiddebugkey \
  -Pandroid.injected.signing.key.password=android
```

**Problema 3: o release não é *debuggable*, então o `run-as` não funciona para carregar os dados.**
- **Solução:** usar a mesma chave nos dois builds.
  1. Instalar o debug e carregar o banco.
  2. Instalar o release por cima com `adb install -r`.
- Como a assinatura é a mesma, o Android mantém os dados do app.
- `dumpsys package` confirmou que o release não é *debuggable*.

| Build | Itens | Quadros | Jank | p50 / p90 / p99 | Slow UI thread |
|---|---|---|---|---|---|
| release | 5 000 | 249 | 95,98% | 65 / 117 / 150 ms | 140 |

Melhorou pouco, então o build não explicava o problema.

### 3.3 Experimento de controle: 30 itens ficaram **piores**

**Hipótese 2: o tamanho da lista.** Se fosse isso, uma lista pequena rolaria bem. Para testar:
1. Reinstalei o debug.
2. Cortei o banco para as 30 operações mais recentes, transformando em raiz as filhas que perderam o pai.
3. Voltei ao release.

| Build | Itens | Quadros | Jank | p50 / p90 / p99 | Slow UI thread |
|---|---|---|---|---|---|
| release | 30 | 228 | 97,81% | 150 / 150 / 200 ms | 132 |

Com 30 itens, o resultado foi pior que com 5 000, o que **descarta a quantidade de itens** como causa. Uma lista de 30 linhas não tem como janckar por tamanho.

**Hipótese 3: o renderizador do emulador.** O log do emulador mostrou:

```text
emuglConfig_init: vulkan_mode_selected:host gles_mode_selected:swangle
```

`swangle` é SwiftShader via ANGLE: **OpenGL ES por software**, na CPU, numa tela de 2560×1600. Nessas condições, qualquer rolagem de qualquer app sai lenta. As medições anteriores mediam o emulador, não o histórico.

### 3.4 Emulador com a GPU do host

**Solução:** reiniciar o AVD com `-gpu host`. O log passou a mostrar `gles_mode_selected:host`.
- O boot foi a frio: o snapshot salvo não serve para outro renderizador ("different renderer configured").
- Rodei com `-no-snapshot-save`, então a configuração salva do AVD não mudou.

**Problema 4: a primeira medição com a GPU do host deu "0 quadros".**
- **Causa:** o emulador voltou noutra orientação. A coordenada salva do botão "History" caiu fora dele, o app ficou na calculadora e o script mediu uma tela parada.
- **Solução no script de medição:**
  - localizar o botão a cada execução, pelo `uiautomator dump`;
  - calcular as coordenadas do swipe a partir de `wm size`;
  - **imprimir os primeiros textos da tela antes de medir** ("History", "Today", …). Assim, uma medição na tela errada aparece na hora, em vez de virar número.

### 3.5 Resultado com a GPU do host

| Build | Itens | Quadros | Jank | p50 / p90 / p99 | Slow UI thread |
|---|---|---|---|---|---|
| release | 5 000 | 419 | 0,72% | 17 / 17 / 19 ms | 1 |
| release (2ª rodada) | 5 000 | 416 | 0,72% | 18 / 21 / 24 ms | 1 |
| release (controle) | 30 | 417 | 0,48% | 19 / 20 / 24 ms | 0 |
| debug | 5 000 | 404 | 2,97% | 17 / 22 / 73 ms | 7 |

Leitura:
- **Com 5 000 itens, a rolagem é igual à de 30**, dentro do ruído. Isso responde à pergunta 1 da seção 1: o total não pesa na rolagem.
- **No release, o p50 fica no vsync** e o p99 em ~1,5 quadro. Menos de 1% dos quadros tem jank.
- **O debug tem caudas maiores** (p99 de 73 ms), como esperado de um build *debuggable*. Isso não afeta o usuário.

### 3.6 Complemento na JVM: o trabalho que cresce com o total

A rolagem não depende do total, mas o agrupamento por dia depende: ele roda no `DEFAULT` a cada emissão do Room, por exemplo depois de cada `=` ou exclusão. Para manter essa parte vigiada no CI local, entrou o `HistorySectionMapperPerformanceTest`, no mesmo molde do `FunctionSamplerPerformanceTest` da spec 10:
- 5 000 operações em 61 dias, com um terço delas como continuação;
- 30 rodadas de aquecimento e 20 medidas;
- falha se a média passar de **50 ms**.

O resultado medido foi **~0,4 ms por agrupamento**, duas ordens de grandeza abaixo do limite. O limite é folgado de propósito: o teste existe para pegar uma regressão de complexidade, por exemplo um agrupamento quadrático, e não para virar um teste instável por causa da máquina.

### 3.7 Limpeza

Ao terminar:
- `adb shell pm clear com.br.persistentcalculator` apagou os dados de teste do app;
- removi o SQL de `/data/local/tmp`;
- `adb emu kill` desligou o emulador.

## 4. Conclusão

- **R5.1 verificado no emulador (GPU do host, build de release):** rolagem responsiva com 5 000 operações e indistinguível da de 30. A spec de Paging 3 **não** foi aberta.
- A `LazyColumn` com `key` e `contentType` cumpre o papel. A parte que cresce com o total, o agrupamento, custa menos de 1 ms para 5 000 operações.
- **Lição de método:**
  - antes de atribuir jank ao app, rode um **controle**: a mesma medição com uma lista pequena;
  - confira **o renderizador do emulador**: `gles_mode_selected` no log;
  - meça **release**, não debug.

  Sem o controle, a primeira medição teria levado a implementar Paging 3 sem necessidade.

## 5. Limites desta verificação

- **Foi um emulador, não um aparelho real.** Na GPU do host de um Mac M5, a renderização é mais rápida que num celular de entrada. A conclusão que vale fora do emulador é a **relativa** (5 000 ≈ 30 itens), não os milissegundos.
- **`input swipe` de 80 ms** gera *flings* regulares e rápidos, mas não reproduz o dedo de um usuário. Fluidez percebida em aparelho real fica no roteiro manual do PR.
- **O build de release mediu sem R8** (`isMinifyEnabled = false` no projeto), que é o build que existe hoje.
- **Quando revisitar:**
  - se o histórico passar de dezenas de milhares de operações;
  - se o `HistorySectionMapperPerformanceTest` passar de ~16 ms, o que travaria a primeira emissão perceptivelmente.

  Nesses casos, as opções seriam uma coluna de dia calculada no banco ou Paging 3 com cabeçalhos por `insertSeparators`.

## 6. Como repetir

```bash
SDK=~/Documents/android/sdk   # ajuste para o seu SDK
$SDK/emulator/emulator -avd Pixel_Tablet_Google_Api -no-boot-anim -no-snapshot-save -gpu host &
adb wait-for-device
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 2; done
grep gles_mode_selected <log do emulador>   # tem que ser "host", não "swangle"
```

1. **Dados.** Gere o SQL:

   ```python
   import random, uuid, time
   random.seed(7)
   now = int(time.time() * 1000)
   step = int(60 * 24 * 3600 * 1000 / 5000)
   ops, ids = ['+', '−', '×', '÷'], []
   lines = ['BEGIN TRANSACTION;', 'DELETE FROM operations;']
   for i in range(5000):
       ts = now - (5000 - i) * step
       a, b, op = random.randint(1, 9999), random.randint(1, 999), random.choice(ops)
       r = {'+': a + b, '−': a - b, '×': a * b, '÷': round(a / b, 10)}[op]
       parent = f"'{ids[-1]}'" if ids and random.random() < 0.3 else 'NULL'
       ids.append(str(uuid.uuid4()))
       lines.append(f"INSERT INTO operations VALUES('{ids[-1]}',{parent},{ts},'{a}{op}{b}','{a} {b} {op}','{r}','DEG');")
   lines.append('COMMIT;')
   open('seed5000.sql', 'w').write('\n'.join(lines) + '\n')
   ```

2. **Banco.**
   1. Instale o debug.
   2. Abra o app e toque em "History", para o Room criar o banco.
   3. Rode `am force-stop` e carregue o SQL como na seção 2.2.
3. **Release.** Gere o APK com a assinatura injetada (seção 3.2) e instale por cima com `adb install -r`.
4. **Medição**, para cada cenário:

   ```bash
   A=adb; P=com.br.persistentcalculator
   $A shell am force-stop $P && $A shell am start -W -n $P/.MainActivity >/dev/null
   $A shell uiautomator dump /sdcard/ui.xml >/dev/null
   XY=$($A shell cat /sdcard/ui.xml | python3 -c "
   import sys, re
   m = re.search(r'content-desc=\"History\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"', sys.stdin.read())
   print((int(m.group(1)) + int(m.group(3))) // 2, (int(m.group(2)) + int(m.group(4))) // 2)")
   $A shell input tap $XY; sleep 2
   $A shell uiautomator dump /sdcard/ui.xml >/dev/null
   $A shell cat /sdcard/ui.xml | grep -oE 'text="[^"]+"' | head -3   # confira: "History", "Today", ...
   read W H < <($A shell wm size | sed 's/.*: //; s/x/ /')
   $A shell dumpsys gfxinfo $P reset >/dev/null
   for i in $(seq 1 40); do $A shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*20/100)) 80; done
   for i in $(seq 1 20); do $A shell input swipe $((W/2)) $((H*20/100)) $((W/2)) $((H*80/100)) 80; done
   $A shell dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|percentile|Slow UI thread"
   ```

5. **Controle com 30 itens.**
   1. Com o debug instalado, rode:

      ```sql
      CREATE TABLE keep AS SELECT * FROM operations ORDER BY timestamp DESC LIMIT 30;
      DELETE FROM operations;
      INSERT INTO operations SELECT * FROM keep;
      DROP TABLE keep;
      UPDATE operations SET parent_id = NULL WHERE parent_id NOT IN (SELECT id FROM operations);
      ```

   2. Volte ao release e meça de novo.
6. **Limpeza.** `adb shell pm clear com.br.persistentcalculator`, depois `adb shell rm /data/local/tmp/seed5000.sql` e `adb emu kill`.
