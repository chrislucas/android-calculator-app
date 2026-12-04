# `persistentcalculator.room`: o convention plugin de Room + KSP

> Guia de estudo para quem vai manter ou evoluir o banco local. Explica **o que** o plugin faz, **por que** cada peça existe e **como** tudo se encaixa no Gradle, no KSP e no Room, do `build.gradle.kts` até o banco aberto no aparelho.
>
> Tudo o que está aqui foi conferido no próprio projeto em 2026-12-04 (AGP 9.5.3, Gradle 9.6.0, Kotlin 2.5.0, KSP 2.3.15, Room 2.8.5): tarefas listadas, código gerado lido, bytecode do plugin do Room inspecionado e quatro experimentos (seção 8). Ao subir versões, refaça os experimentos antes de confiar no texto.
>
> Visão geral dos outros plugins: [`build-logic.md`](./build-logic.md).

## 1. Resumo

```kotlin
// app/build.gradle.kts
plugins {
    alias(libs.plugins.persistentcalculator.android.application)
    alias(libs.plugins.persistentcalculator.android.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.persistentcalculator.room) // ← esta linha
}
```

Com essa linha, o módulo ganha:

| O quê | Para quê |
|---|---|
| Plugin **KSP** (`com.google.devtools.ksp`) | Roda o compilador do Room sobre as anotações (`@Entity`, `@Dao`, `@Database`) e gera o código de acesso ao banco |
| Plugin Gradle do **Room** (`androidx.room`) | Liga o KSP ao diretório de schemas de forma cacheável e cria as tarefas que copiam o schema |
| `room { schemaDirectory("$projectDir/schemas") }` | O schema de cada versão do banco vira um JSON versionado no git (`app/schemas/…/1.json`) |
| `room-runtime`, `room-ktx` | Biblioteca usada em tempo de execução (`Room.databaseBuilder`, suporte a `suspend` e `Flow`) |
| `room-compiler` na configuração `ksp` | O processador de anotações que o KSP executa |
| `room-testing` nos testes | `MigrationTestHelper`, para testar migrações quando houver a versão 2 |

Em uma frase: **o plugin transforma "quero usar Room neste módulo" em uma linha**, e garante que todo módulo com Room exporte o schema do mesmo jeito.

## 2. Por que um convention plugin, e não as linhas direto no `app/build.gradle.kts`

Sem o plugin, cada módulo com banco repetiria:

```kotlin
plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}
room { schemaDirectory("$projectDir/schemas") }
dependencies {
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.androidx.room.testing)
}
```

Hoje só o `:app` usa Room. Mesmo assim, o plugin existe porque:

1. **A spec 12 terá um banco próprio** (`graph.db`, decisão D1 da spec 12). Se um dia ela virar módulo, basta aplicar o plugin.
2. **O schema exportado é uma regra do projeto, não uma preferência.** O `CalculatorDatabase` proíbe `fallbackToDestructiveMigration` (o histórico do usuário é o produto). Sem schema exportado, não há como escrever nem testar migração. Centralizar a configuração impede um módulo novo de "esquecer" essa parte.
3. **Mesmo padrão dos outros plugins** (`code.quality`, `android.lint`, `android.coverage`): o `build.gradle.kts` dos módulos fica só com o que é do módulo; versões vêm do catálogo; a configuração de ferramenta mora num lugar.

## 3. As cinco peças e onde cada uma mora

```text
gradle/libs.versions.toml                         ① versões, bibliotecas e ids de plugin
build.gradle.kts (raiz)                           ② "apply false": põe KSP e Room no classpath do build
build-logic/convention/build.gradle.kts           ③ compileOnly dos plugins + registro do id persistentcalculator.room
build-logic/convention/src/main/kotlin/
    AndroidRoomConventionPlugin.kt                ④ o plugin em si
app/build.gradle.kts                              ⑤ aplica o plugin
```

### ① Catálogo (`gradle/libs.versions.toml`)

```toml
[versions]
ksp = "2.3.15"
room = "2.8.5"

[libraries]
androidx-room-runtime  = { group = "androidx.room", name = "room-runtime",  version.ref = "room" }
androidx-room-ktx      = { group = "androidx.room", name = "room-ktx",      version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-room-testing  = { group = "androidx.room", name = "room-testing",  version.ref = "room" }
# Artefatos dos PLUGINS (não das bibliotecas), para o build-logic compilar contra eles:
ksp-gradlePlugin  = { group = "com.google.devtools.ksp", name = "com.google.devtools.ksp.gradle.plugin", version.ref = "ksp" }
room-gradlePlugin = { group = "androidx.room", name = "room-gradle-plugin", version.ref = "room" }

[plugins]
ksp  = { id = "com.google.devtools.ksp", version.ref = "ksp" }
room = { id = "androidx.room", version.ref = "room" }
persistentcalculator-room = { id = "persistentcalculator.room" }   # sem versão: vem do build incluído
```

Repare que o Room aparece **três vezes**, com papéis diferentes:

- **Biblioteca** (`room-runtime`, `room-ktx`): vai para o APK.
- **Processador** (`room-compiler`): roda só durante a compilação, dentro do KSP; nunca vai para o APK.
- **Plugin Gradle** (`room-gradle-plugin` / id `androidx.room`): roda dentro do Gradle e configura tarefas; não vai para o APK nem para o compilador.

A mesma `version.ref = "room"` amarra os três. Plugin, compilador e runtime de versões diferentes até podem funcionar, mas o plugin conversa com o compilador por argumentos internos (seção 6.3), e manter tudo igual é a forma barata de não descobrir incompatibilidade em produção.

Sobre a versão do KSP: desde a linha 2.3 ela não leva mais o prefixo do Kotlin (o formato antigo era `2.0.21-1.0.28`). A compatibilidade com Kotlin 2.5.0 e AGP 9.5.3 foi verificada aqui na task 1 da spec 05.

### ② Raiz (`build.gradle.kts`)

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    // …
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}
```

`apply false` significa: **"baixe este plugin e coloque-o no classpath do build, mas não o aplique na raiz"**. A raiz não é um módulo Android e não tem nada para o Room processar. O motivo de ele estar aqui é de classloader e está na seção 4.

### ③ `build-logic/convention/build.gradle.kts`

```kotlin
dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePluginApi)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.room.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidRoom") {
            id = "persistentcalculator.room"
            implementationClass = "AndroidRoomConventionPlugin"
        }
    }
}
```

- `register` associa o **id** `persistentcalculator.room` à **classe** `AndroidRoomConventionPlugin`. É esse id que o `alias(libs.plugins.persistentcalculator.room)` procura.
- `compileOnly(libs.room.gradlePlugin)` existe porque o código do plugin usa o tipo `RoomExtension` (para chamar `schemaDirectory`). O compilador precisa ver a classe; **em tempo de execução, quem fornece a classe é a raiz** (peça ②). É o mesmo arranjo que o projeto já usava para o AGP.

### ④ O plugin (`AndroidRoomConventionPlugin.kt`)

```kotlin
class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.google.devtools.ksp")          // (a)
        pluginManager.apply("androidx.room")                    // (b)

        extensions.configure<RoomExtension> {                    // (c)
            schemaDirectory("$projectDir/schemas")
        }

        dependencies {                                           // (d)
            add("implementation", libs.findLibrary("androidx-room-runtime").get())
            add("implementation", libs.findLibrary("androidx-room-ktx").get())
            add("ksp", libs.findLibrary("androidx-room-compiler").get())
            add("testImplementation", libs.findLibrary("androidx-room-testing").get())
        }
    }
}
```

Linha a linha:

- **(a)** Aplica o KSP **pelo id**, sem versão: a versão já foi decidida pela raiz. A partir daqui o módulo tem a configuração `ksp` e as tarefas `ksp<Variante>Kotlin`.
- **(b)** Aplica o plugin do Room. Ele procura o AGP e o KSP no projeto e se pendura nas tarefas de KSP de cada variante (seção 6). Sem um plugin Android aplicado antes, ele falha com *"Could not find the Android Gradle Plugin (AGP) extension"*. Por isso o KDoc pede para aplicar o `persistentcalculator.room` **depois** do `persistentcalculator.android.application`.
- **(c)** Configura a extensão `room { }`. Sem `schemaDirectory`, o plugin do Room reprova o build com *"The Room Gradle plugin was applied but no schema location was specified"*. Ou seja: aplicar o plugin do Room **obriga** a exportar o schema, e é justamente o que queremos. `$projectDir/schemas` resolve para `app/schemas` no `:app`.
- **(d)** Dependências:
  - `implementation` → classpath de compilação e de execução do app (vai para o APK).
  - `ksp` → classpath do **processador**, usado só pela tarefa do KSP. Por isso `room-compiler` nunca chega ao APK.
  - `testImplementation` → só nos testes unitários (Robolectric).
  - `libs.findLibrary(...)` é a forma de ler o catálogo de dentro de um convention plugin (o acessor tipado `libs.androidx...` só existe nos scripts `.kts`). O `libs` aqui é a extensão de `ProjectExtensions.kt`.

### ⑤ `app/build.gradle.kts`

Uma linha: `alias(libs.plugins.persistentcalculator.room)`. O módulo não declara KSP, Room nem as dependências do Room.

## 4. Como o Gradle encontra as classes: `compileOnly` + `apply false`

Esta é a parte menos óbvia e a que mais quebra em projetos com `build-logic`.

### 4.1 O modelo mental

Cada projeto Gradle tem um **classloader de script/plugins**. Eles formam uma árvore que segue a hierarquia de projetos:

```text
classloader da raiz            ← AGP, Kotlin, KSP, Room (todos via "apply false" na raiz)
 └── classloader do :app       ← persistentcalculator.* (jar do build-logic, pedido no plugins { } do app)
```

Quando o `:app` pede `persistentcalculator.room`, o jar do `build-logic` é carregado no classloader do `:app`, cujo **pai** é o da raiz. Quando a classe `AndroidRoomConventionPlugin` precisa de `androidx.room.gradle.RoomExtension`, a JVM pergunta ao classloader do `:app`; ele delega ao pai (raiz), que tem o plugin do Room. A classe é encontrada.

O mesmo vale para `pluginManager.apply("androidx.room")`: o id é resolvido entre os plugins visíveis para o projeto, e o da raiz é visível.

### 4.2 O experimento que prova

Removendo só a linha `alias(libs.plugins.room) apply false` da raiz:

```text
An exception occurred applying plugin request [id: 'persistentcalculator.room']
> Failed to apply plugin 'persistentcalculator.room'.
   > Could not create plugin of type 'AndroidRoomConventionPlugin'.
      > Could not generate a decorated class for type AndroidRoomConventionPlugin.
         > androidx/room/gradle/RoomExtension
```

A última linha é um `NoClassDefFoundError` disfarçado: o `build-logic` **compilou** contra `RoomExtension` (`compileOnly`), mas ninguém a forneceu em execução.

### 4.3 Por que não `implementation` no `build-logic`?

Funcionaria em um único módulo: o jar do Room viria junto com o jar do convention plugin. O problema aparece com vários módulos: cada módulo que aplica a convenção carrega o plugin no **próprio** classloader, e o mesmo plugin passa a existir em cópias diferentes no build. Plugins que compartilham estado por *build services* (Kotlin, KSP) podem se comportar mal quando carregados mais de uma vez, e o Gradle avisa sobre plugins "loaded multiple times". Com `compileOnly` + `apply false` na raiz há **uma** cópia, no classloader da raiz, e **uma** versão, a do catálogo.

Regra prática do projeto: **todo plugin de terceiros que um convention plugin aplica pelo id entra na raiz com `apply false` e no `build-logic` como `compileOnly`** (só se o código precisar dos tipos dele).

## 5. KSP em dois minutos

O Room precisa gerar código: a implementação do `@Dao` (`OperationDao_Impl`) e do `@Database` (`CalculatorDatabase_Impl`). Quem roda o gerador é um **processador de símbolos**:

- **KSP** (Kotlin Symbol Processing) lê o modelo do código Kotlin direto do compilador. É o caminho recomendado pelo Room.
- **kapt**, a alternativa antiga, gera stubs Java do código Kotlin para rodar processadores Java. É mais lento e está em manutenção. Com o Kotlin embutido do AGP 9 ele exige configuração extra. Não usamos.

O KSP cria uma tarefa por variante e por conjunto de fontes. No `:app` (lista real de `./gradlew :app:tasks --all`):

```text
kspDebugKotlin             fontes de main + debug           → gera *_Impl.kt
kspReleaseKotlin           fontes de main + release
kspDebugUnitTestKotlin     fontes de test (Robolectric)     → nada a gerar hoje
kspDebugAndroidTestKotlin  fontes de androidTest
```

O código gerado vai para `app/build/generated/ksp/<variante>/kotlin/…` e entra na compilação como se fosse fonte do projeto. **Não é versionado**: é refeito a cada build que precisar. Para ler (é instrutivo), abra:

```text
app/build/generated/ksp/debug/kotlin/com/br/persistentcalculator/core/database/CalculatorDatabase_Impl.kt
app/build/generated/ksp/debug/kotlin/com/br/persistentcalculator/core/operation/data/local/OperationDao_Impl.kt
```

O processador é o `room-compiler`, que o plugin pôs na configuração `ksp`. Por isso a árvore `kspDebugKotlinProcessorClasspath` tem exatamente `androidx.room:room-compiler:2.8.5`.

## 6. O que acontece num build, passo a passo

### 6.1 O caminho completo

```text
 @Entity/@Dao/@Database (Kotlin)
            │
            ▼
 :app:kspDebugKotlin ─────────────── room-compiler roda dentro do KSP
   │  argumentos injetados pelo plugin do Room:
   │    room.internal.schemaInput  = app/schemas                                (versionado)
   │    room.internal.schemaOutput = app/build/intermediates/room/schemas/kspDebugKotlin
   │
   ├──► app/build/generated/ksp/debug/kotlin/…/*_Impl.kt   → compileDebugKotlin
   └──► schema novo ou alterado → JSON em …/intermediates/room/schemas/kspDebugKotlin/
            │
            ▼
 :app:copyRoomSchemas  (finaliza a tarefa do KSP)
   copia o JSON para app/schemas/<pacote.Database>/<versão>.json
```

### 6.2 Por que entrada e saída separadas

O Gradle só consegue **cachear** e saber se uma tarefa está *up-to-date* se as entradas e saídas dela forem declaradas e não se sobrepuserem. Se o KSP escrevesse direto em `app/schemas` (que também é entrada), a tarefa leria e escreveria a mesma pasta, e o cache de build ficaria incorreto.

O plugin do Room resolve assim:

1. `app/schemas` é **entrada** do KSP (`schemaInput`). O compilador lê os schemas anteriores, o que é a base das *auto-migrations*.
2. Uma pasta em `build/intermediates/room/schemas/<tarefa>` é **saída** do KSP (`schemaOutput`).
3. A tarefa `copyRoomSchemas` (tipo `RoomSchemaCopyTask`) copia da saída para `app/schemas`.

Antes do plugin Gradle do Room, o padrão era `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`, que escreve direto na pasta versionada. Funciona, mas sem as garantias de cache. O plugin substitui esse argumento; não use os dois.

### 6.3 Como o plugin passa os argumentos

Inspecionando o bytecode do `room-gradle-plugin` 2.8.5: a classe `RoomArgumentProvider` implementa `CommandLineArgumentProvider` do Gradle e devolve `room.internal.schemaInput=…`, `room.internal.schemaOutput=…` e, se configurado, `room.generateKotlin=…`. O plugin registra esse provider em cada tarefa do KSP (`KspTask`/`KspAATask`).

Usar um `CommandLineArgumentProvider`, e não strings fixas, faz com que as pastas sejam **entradas e saídas declaradas** da tarefa. É isso que dá o cache correto da seção 6.2. O prefixo `internal` indica contrato entre o plugin e o compilador: não passe esses argumentos à mão.

### 6.4 O que o experimento mostrou sobre a cópia

- **Schema inalterado:** o KSP não escreve nada na pasta intermediária e o `copyRoomSchemas` termina como `NO-SOURCE`.
- **JSON apagado de `app/schemas`:** o KSP gera o arquivo na intermediária, o `copyRoomSchemas` o devolve, e o arquivo sai **idêntico** ao do git. A geração é determinística.

O `copyRoomSchemas` também confere *checksums*: se duas tarefas de KSP (por exemplo, `debug` e `release`) produzirem schemas diferentes para o mesmo banco e versão, ele falha com *"Inconsistency detected exporting Room schema files"*. Um único `schemaDirectory` para todas as variantes só é seguro porque o banco é o mesmo em todas.

### 6.5 Testes instrumentados ganham o schema de graça

O plugin também cria `copyRoomSchemasToAndroidTestAssetsDebugAndroidTest` (tipo `RoomSimpleCopyTask`). Ela coloca os JSON como **assets** do APK de `androidTest`, que é onde o `MigrationTestHelper` os procura num teste instrumentado.

**Não existe a tarefa equivalente para testes unitários (Robolectric).** Quando a versão 2 chegar e o teste de migração for em Robolectric (o padrão do projeto), será preciso expor `app/schemas` ao teste unitário. Isso fica registrado aqui para a spec que fizer a primeira migração decidir e testar.

## 7. O schema exportado e o que ele protege em tempo de execução

### 7.1 Anatomia do `1.json`

```text
app/schemas/com.br.persistentcalculator.core.database.CalculatorDatabase/1.json
{
  "formatVersion": 1,
  "database": {
    "version": 1,                                         ← @Database(version = 1)
    "identityHash": "d9aa01d013a141057959b3f3325908a6",   ← impressão digital do schema
    "entities": [ {
        "tableName": "operations",
        "createSql": "CREATE TABLE IF NOT EXISTS `${TABLE_NAME}` (… FOREIGN KEY(`parent_id`) REFERENCES `operations`(`id`) … ON DELETE SET NULL )",
        "fields": [ … colunas, afinidade, notNull … ],
        "primaryKey": { "columnNames": ["id"] },
        "indices": [ index_operations_parent_id, index_operations_timestamp ],
        "foreignKeys": [ { "table": "operations", "onDelete": "SET NULL", "columns": ["parent_id"], "referencedColumns": ["id"] } ]
    } ],
    "setupQueries": [
      "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
      "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'd9aa01d013a141057959b3f3325908a6')"
    ]
  }
}
```

É um retrato completo do banco numa versão: o SQL de criação, cada coluna e restrição. Serve para três coisas:

1. **Revisão:** mudança de schema aparece como diff no PR, legível sem abrir Kotlin.
2. **Migração:** o `MigrationTestHelper` cria o banco **exatamente** como era na versão N (a partir do JSON), aplica a migração e valida o resultado contra a versão N+1.
3. **Auto-migration:** o compilador compara `N.json` com o schema atual e gera a migração simples (adicionar coluna, por exemplo).

### 7.2 O `identityHash` e a `room_master_table`

O mesmo hash aparece em três lugares:

- no JSON (`identityHash`);
- no código gerado: `RoomOpenDelegate(1, "d9aa01d0…", …)` em `CalculatorDatabase_Impl`;
- **dentro do banco do usuário**, na tabela `room_master_table` (linha `id = 42`), gravado quando o banco é criado.

Ao abrir o banco, o Room compara o hash gravado com o do código:

| Situação no aparelho | O que o Room faz |
|---|---|
| Banco não existe | Roda `createAllTables` (o mesmo SQL do JSON) e grava o hash |
| Mesma versão, mesmo hash | Abre normalmente |
| Mesma versão, **hash diferente** | Lança `IllegalStateException`: o schema mudou sem subir a versão (seção 8.2) |
| Versão do código maior | Procura uma `Migration` de N para N+1; sem ela, e sem `fallbackToDestructiveMigration` (proibido aqui), lança `IllegalStateException` em vez de apagar os dados |

Depois de criar ou migrar, o `onValidateSchema` gerado lê a estrutura real da tabela (`TableInfo.read`) e compara coluna a coluna, incluindo chaves estrangeiras e índices. Uma migração escrita errado falha **na abertura do banco**, com o esperado e o encontrado na mensagem, e não mais tarde corrompendo dados.

### 7.3 Outros detalhes do código gerado

- `onOpen` executa `PRAGMA foreign_keys = ON`. O SQLite vem com chaves estrangeiras **desligadas**; é por causa dessa linha que o `ON DELETE SET NULL` funciona (o `OperationDaoTest` comprova).
- `@Insert(onConflict = ABORT)` vira `INSERT OR ABORT INTO operations …` (id repetido lança `SQLiteConstraintException`, o que o `RoomOperationRepositoryTest` usa).
- Métodos `suspend` viram `performSuspending(db, isReadOnly, inTransaction) { … }`: leituras com `(true, false)`, escritas com `(false, true)`, ou seja, em transação.
- Métodos que devolvem `Flow` viram `createFlow(db, inTransaction = false, tableNames = arrayOf("operations"))`. O `InvalidationTracker` observa a tabela `operations` e reexecuta a consulta quando ela muda; é assim que o `observeAll` reemite depois de cada `insert`.
- O Room 2.8 gera **Kotlin** (`*_Impl.kt`) e usa a API de *driver* do `androidx.sqlite` (`SQLiteConnection`, `step()`, `bindText`). No runtime, isso aparece como `androidx.sqlite:sqlite-framework-android`, trazido pelo `room-runtime`.

## 8. Experimentos e armadilhas

Feitos no projeto e revertidos. Vale repetir quando subir de versão.

### 8.1 O KSP valida o SQL na compilação

Acrescentando à `OperationEntity` uma coluna `note: String = ""` sem mexer no DAO:

```text
e: [ksp] …/OperationDao.kt:39: The columns returned by the query does not have the properties [note]
   in …OperationEntity even though they are annotated as non-null or primitive.
   Columns returned by the query: [id,parent_id,timestamp,expression,postfix,result,angle_mode]
> Task :app:kspDebugKotlin FAILED
```

O compilador do Room analisou o `WITH RECURSIVE` da linhagem, que lista as colunas uma a uma, e percebeu que ele não devolve a coluna nova. **Erro de SQL vira erro de build, não crash em produção.** É o maior benefício do Room sobre SQL cru. Consequência prática: ao adicionar coluna, atualize as consultas que listam colunas explicitamente (`getLineage`).

### 8.2 Mudar a entidade sem subir a versão sobrescreve o schema da versão atual

No mesmo experimento, **mesmo com o KSP falhando**, o `copyRoomSchemas` rodou e o `1.json` mudou:

```diff
-    "identityHash": "d9aa01d013a141057959b3f3325908a6",
+    "identityHash": "9b7fc5a4b659b3b320454340a8b1e8bf",
-        "createSql": "… `angle_mode` TEXT NOT NULL, PRIMARY KEY(`id`) …",
+        "createSql": "… `angle_mode` TEXT NOT NULL, `note` TEXT NOT NULL, PRIMARY KEY(`id`) …",
```

O build não reclamou de "versão 1 com outro conteúdo". O schema publicado da versão 1 foi reescrito em silêncio. Se isso chegasse a um aparelho com o banco antigo, o hash não bateria e o app quebraria ao abrir o banco (tabela da seção 7.2).

**Regra:** um `N.json` já mergeado é imutável. Diff num schema existente durante a revisão é sinal de erro: suba a versão do `@Database`, escreva a migração e deixe o KSP gerar `N+1.json`.

### 8.3 Sem `apply false` na raiz, o plugin nem carrega

Visto na seção 4.2.

### 8.4 Resíduo de cache do KSP

Na task 1 da spec 05, um `@Database` provisório foi criado para validar a cadeia e depois apagado, mas o JSON dele **reapareceu** em `app/schemas` no build seguinte, vindo do estado incremental do KSP. Rodar `./gradlew :app:assembleDebug --rerun-tasks` e apagar a pasta à mão resolveu. Ao remover ou renomear um `@Database`, confira `git status app/schemas` antes do commit.

### 8.5 O incremental do KSP quebrou de vez (spec 06)

Na spec 06, o primeiro build depois de mudar um `.kt` qualquer passou a falhar em `:app:kspDebugKotlin` com *"Number of loaded files in snapshots differs"*. Era reproduzível com uma mudança trivial. `--rerun-tasks` não bastava; só apagar `app/build/kspCaches` destravava, e o erro voltava na mudança seguinte. A correção foi `ksp.incremental=false` no `gradle.properties`: o Room é reprocessado inteiro a cada mudança (~1,5 s com um banco e um DAO), e a mesma sonda passou três vezes seguidas. Ao subir KSP ou AGP, tente religar o incremental e repita a sonda antes de manter a linha.

## 9. Evoluindo o banco: o roteiro da versão 2

O que o plugin já resolve e o que continua sendo trabalho de quem muda o banco:

1. Mude a entidade **e** suba `@Database(version = 2)`.
2. Rode `./gradlew :app:kspDebugKotlin`. Nasce `app/schemas/…/2.json`, e o `1.json` **não muda** (confira com `git diff`).
3. Escreva a migração: uma `Migration(1, 2)` manual, ou uma `@AutoMigration(from = 1, to = 2)` para casos simples. O compilador gera a automática comparando `1.json` com `2.json`, por isso o `schemaInput` existe.
4. Registre a migração no `databaseModule` (`.addMigrations(…)`). Nunca `fallbackToDestructiveMigration`.
5. Teste com `MigrationTestHelper` (do `room-testing`, já no classpath de teste): criar o banco na versão 1 com dados, migrar e validar. Em Robolectric, exponha antes os schemas ao teste unitário (seção 6.5).
6. Commite o `2.json` junto com a migração, no mesmo commit.

## 10. Usando em outro módulo

```kotlin
// :novo/build.gradle.kts
plugins {
    alias(libs.plugins.persistentcalculator.android.application) // ou um plugin de library Android
    alias(libs.plugins.persistentcalculator.room)
}
```

O schema vai para `novo/schemas/`. Nada a mudar na raiz nem no catálogo.

Limite atual: o plugin assume um módulo Android. O plugin do Room também suporta Kotlin Multiplatform (o jar tem `KotlinMultiplatformPluginIntegration`), mas a convenção não foi pensada nem testada para isso.

## 11. Comandos úteis

| Comando | Para quê |
|---|---|
| `./gradlew :app:kspDebugKotlin` | Roda só o processamento: gera `*_Impl.kt` e, se mudou, o schema |
| `./gradlew :app:tasks --all \| grep -iE "room\|ksp"` | Lista as tarefas que os plugins criaram |
| `./gradlew :app:help --task copyRoomSchemas` | Tipo da tarefa e qual plugin a registrou |
| `./gradlew :app:dependencies --configuration kspDebugKotlinProcessorClasspath` | O que roda dentro do KSP (deve ser só o `room-compiler`) |
| `./gradlew :app:dependencies --configuration debugRuntimeClasspath \| grep -E "room\|sqlite"` | O que do Room vai para o APK |
| `git diff app/schemas` | Revisão obrigatória em qualquer PR que mexa em entidade |
| `adb shell "run-as com.br.persistentcalculator cat databases/persistent_calculator.db" > local.db` (e os `-wal`/`-shm`) + `sqlite3 local.db` | Inspecionar o banco real do emulador (como no marco M2) |

## 12. Referências no código

| Arquivo | Papel |
|---|---|
| `build-logic/convention/src/main/kotlin/AndroidRoomConventionPlugin.kt` | O plugin |
| `build-logic/convention/build.gradle.kts` | `compileOnly` e registro do id |
| `build.gradle.kts` (raiz) | `apply false` de KSP e Room |
| `gradle/libs.versions.toml` | Versões, bibliotecas e ids |
| `app/src/main/java/…/core/database/CalculatorDatabase.kt` | `@Database(version = 1, exportSchema = true)` |
| `app/src/main/java/…/core/operation/data/local/` | `OperationEntity`, `OperationDao` |
| `app/schemas/…CalculatorDatabase/1.json` | Schema versionado |
| `app/src/test/java/…/core/operation/data/local/OperationDaoTest.kt` | Ordem, reemissão do `Flow`, linhagem, `ON DELETE SET NULL` em Room de verdade (em memória) |
| `.kiro/specs/05-persistencia-operacoes/` | Requisitos e decisões da spec que criou o plugin |
