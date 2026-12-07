# 14 — Modularização para medição — Design

## 1. Grafo de módulos

```mermaid
flowchart TD
    app[":app<br/>(aplicativo: telas, ViewModels, dados, Koin)"]
    expr[":core:expression<br/>(Kotlin/JVM)"]
    gdom[":feature:graph:domain<br/>(Kotlin/JVM)"]
    db[":core:database<br/>(biblioteca Android + Room)"]
    micro[":benchmark:micro<br/>(spec 15)"]
    macro[":benchmark:macro<br/>(spec 15)"]

    app --> expr
    app --> gdom
    app --> db
    gdom -- api --> expr
    micro -. androidTest .-> expr
    micro -. androidTest .-> gdom
    micro -. androidTest .-> db
    macro -. instrumenta o APK .-> app
```

Regras de dependência, que valem a partir desta spec:

| De | Pode depender de | Não pode |
|---|---|---|
| `:core:expression` | só da biblioteca padrão do Kotlin | qualquer módulo do projeto, Android, corrotinas, Koin |
| `:feature:graph:domain` | `:core:expression` | Android, Room, Koin, outra feature |
| `:core:database` | Room, corrotinas (DAO com `Flow`) | `:app`, Koin, features |
| `:app` | os três | — |
| `:benchmark:*` (spec 15) | os módulos que mede | nada depende deles |

As setas tracejadas do `:benchmark:*` são da spec 15 e aparecem aqui só para mostrar por que a extração existe.

## 2. Estrutura de pastas

```text
PersistentCalculator/
├── app/
├── core/
│   ├── expression/
│   │   ├── build.gradle.kts
│   │   └── src/{main,test}/kotlin/com/br/persistentcalculator/core/expression/…
│   └── database/
│       ├── build.gradle.kts
│       ├── schemas/com.br.persistentcalculator.core.database.CalculatorDatabase/1.json
│       └── src/
│           ├── main/kotlin/com/br/persistentcalculator/core/{database,operation/data/local}/…
│           ├── test/kotlin/…/core/operation/data/local/OperationDaoTest.kt
│           └── testFixtures/kotlin/…/core/operation/data/OperationFixtures.kt
├── feature/
│   └── graph/
│       └── domain/
│           ├── build.gradle.kts
│           └── src/{main,test}/kotlin/com/br/persistentcalculator/feature/graph/domain/…
└── build-logic/
```

- **Pastas espelham os nomes dos módulos** (`:core:expression` → `core/expression`), como no Now in Android.
- **Código em `src/<set>/kotlin`**, não `java`: os módulos novos são Kotlin puro. O `:app` continua com `src/main/java`, para não mexer em 200 arquivos sem ganho.
- **Os arquivos são movidos com `git mv`**, um módulo por commit, para o `git log --follow` continuar mostrando a história de cada arquivo.

## 3. Convention plugins

### 3.1 `persistentcalculator.jvm.library`

```kotlin
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        pluginManager.apply("com.android.lint")               // Android Lint também roda em módulo JVM
        pluginManager.apply("persistentcalculator.code.quality")
        pluginManager.apply("jacoco")
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
        extensions.configure<KotlinJvmProjectExtension> { compilerOptions.jvmTarget.set(JvmTarget.JVM_17) }
        registerLifecycle(unitTests = "test", coverage = "jacocoTestCoverageVerification")
        configureJvmCoverage()       // lê a mesma extensão coverageRules do plugin Android
    }
}
```

O alvo é Java 17, como no `AndroidApplicationConventionPlugin`. O D8 converte para DEX sem nada especial.

### 3.2 `persistentcalculator.android.library`

Aplica `com.android.library`, `persistentcalculator.code.quality`, `persistentcalculator.android.lint` e `persistentcalculator.android.coverage`. Os dois últimos já aceitam `LibraryExtension`. A configuração comum (`compileSdk` com `compileSdkMinor`, `minSdk`, Java 17 e desugaring) sai do `AndroidApplicationConventionPlugin` para uma função `configureAndroidCommon(CommonExtension)`, usada pelos dois plugins. Assim o app e as bibliotecas não divergem.

### 3.3 Tarefas de ciclo de vida

| Tarefa | Módulo Android | Módulo JVM |
|---|---|---|
| `unitTests` | `testDebugUnitTest` | `test` |
| `coverageVerification` | `jacocoDebugCoverageVerification` | `jacocoTestCoverageVerification` |
| `qualityCheck` (já existe) | ktlint + detekt + `lintDebug` | ktlint + detekt + `lint` |

Com isso, a verificação completa fica igual em qualquer número de módulos:

```bash
./gradlew qualityCheck unitTests coverageVerification :app:assembleDebug
```

Um nome comum é melhor que pôr nomes de tarefa na CI. `./gradlew testDebugUnitTest` ignoraria em silêncio os módulos JVM, e `./gradlew test` rodaria debug e release nos Android, dobrando o tempo.

### 3.4 Catálogo e raiz

- **Catálogo:** `kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }` e `android-library = { id = "com.android.library", version.ref = "agp" }`.
- **`build-logic`:** troca `kotlin-gradlePluginApi` por `kotlin-gradlePlugin` (`compileOnly`), porque o plugin JVM precisa de `KotlinJvmProjectExtension`.
- **Raiz:** `alias(libs.plugins.kotlin.jvm) apply false` e `alias(libs.plugins.android.library) apply false`.
- **`settings.gradle.kts`:** `include(":core:expression", ":core:database", ":feature:graph:domain")` e `enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")`.

**Risco principal:** o AGP 9 traz o Kotlin embutido nos módulos Android e convive com o `org.jetbrains.kotlin.jvm` aplicado em módulo JVM. A task 1 cria o `:core:expression` vazio e roda `assembleDebug` antes de mover qualquer código. Se a combinação falhar, use a skill `agp-9-upgrade` e registre o desvio.

## 4. Os três módulos

### 4.1 `:core:expression`

```kotlin
plugins { alias(libs.plugins.persistentcalculator.jvm.library) }

coverageRules { packageLineCoverage.put("com.br.persistentcalculator.core.expression*", 0.90) }

dependencies { testImplementation(libs.junit) }
```

Os testes do pacote só importam JUnit e o próprio pacote, conferido no planejamento. Por isso vão sem adaptação.

### 4.2 `:feature:graph:domain`

```kotlin
plugins { alias(libs.plugins.persistentcalculator.jvm.library) }

coverageRules { packageLineCoverage.put("com.br.persistentcalculator.feature.graph.domain*", 0.90) }

dependencies {
    api(projects.core.expression)
    testImplementation(libs.junit)
}
```

- **`FunctionSamplerPerformanceTest`** (teto de sanidade de 20 ms na JVM) vai junto. Ele continua sendo um alarme grosseiro de regressão. A medição de verdade passa a ser a da spec 15.
- **Interfaces de repositório:** só usam `suspend` e tipos do próprio domínio, sem `Flow`. O módulo não precisa de corrotinas.

### 4.3 `:core:database`

```kotlin
plugins {
    alias(libs.plugins.persistentcalculator.android.library)
    alias(libs.plugins.persistentcalculator.room)
}

android {
    namespace = "com.br.persistentcalculator.core.database"
    testFixtures { enable = true }
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)   // DAO com Flow
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
```

- **Diretório do schema:** a convention `persistentcalculator.room` já usa o diretório `schemas` do projeto, então o `1.json` só muda de pasta. O `identityHash` depende das entidades e não do caminho, e as entidades não mudam. A task 4 confere que o hash é igual e que o Room não pede migração.
- **Robolectric em biblioteca:** o `OperationDaoTest` cria o banco com `ApplicationProvider`. A biblioteca precisa de `testOptions.unitTests.isIncludeAndroidResources = true`, como o app.
- **Visibilidade do DAO:** hoje é público. O repositório no `:app` precisa dele, então continua público.

### 4.4 O que fica no `:app`

O `:app` passa a declarar:

```kotlin
implementation(projects.core.expression)
implementation(projects.feature.graph.domain)
implementation(projects.core.database)
testImplementation(testFixtures(projects.core.database))
```

As `coverageRules` dos dois pacotes extraídos saem do `app/build.gradle.kts`. O `databaseModule` (Koin) continua igual: só importa `CalculatorDatabase` de outro módulo.

## 5. Decisões

| # | Decisão | Alternativa descartada | Por quê |
|---|---|---|---|
| D1 | Motor e domínio dos gráficos como **Kotlin/JVM** | Biblioteca Android | São Kotlin puro (o steering já exige). O teste roda sem Robolectric, o build é mais leve e o módulo não consegue passar a usar Android por acidente. O Microbenchmark (biblioteca Android) depende de módulo JVM sem problema. |
| D2 | **Mesmos pacotes** | Renomear para o nome do módulo | Nenhum `import` do app muda; o diff é só de caminho e de build. |
| D3 | **Koin fica no `:app`** | Módulo Koin dentro de cada módulo | Os três módulos não têm DI própria. Pôr Koin neles traria dependência e um `module {}` a mais para registrar, sem ganho. A ligação continua num lugar só. |
| D4 | **`graph.db` fica no `:app`** | Levar também para `:core:database` | É da feature (D1 da spec 12). Movê-lo para `core` quebraria a regra "um banco por dono", e o micro não precisa dele. |
| D5 | Tarefas **`unitTests` e `coverageVerification`** | Pseudônimos `testDebugUnitTest` nos módulos JVM | Um nome que diz o que faz em todo módulo; um pseudônimo com nome de variante Android num módulo JVM confunde. |
| D6 | Features **continuam em pacotes** | Modularizar todas as features | Fora do escopo. Só o necessário para medir; a regra "extrair quando houver dor" continua valendo para o resto. |

## 6. Verificação

1. Antes de mover, a task 1 anota o total de testes por pacote: 139 + 133 + 10 vão para os módulos e os outros ficam no app. A soma depois tem que dar 909.
2. Cada task de módulo termina com:
   - `./gradlew qualityCheck unitTests coverageVerification :app:assembleDebug` verde;
   - `git log --follow` de um arquivo movido mostrando a história.
3. O schema é o mesmo: `identityHash` igual no JSON e `CalculatorDatabase_Impl` gerado com o mesmo hash, conferido com `grep`.
4. A atualização por cima é testada no emulador: APK da `main` → gravar 3 operações com uma cadeia → APK da branch por cima → histórico e linhagem intactos.
5. Fumaça no emulador: calculadora, histórico, linhagem e gráfico com 3 funções e a análise ligada.
6. O tempo de build fica numa tabela no PR e no `docs/build-logic.md`. São 3 rodadas de `clean assembleDebug` e 3 incrementais, com a mediana de cada.
