# Prompt de execução — Spec 11-plotagem-interativa

Cole o texto abaixo no chat do Kiro:

---

Execute a spec **Plotagem interativa** do projeto PersistentCalculator, localizada em `.kiro/specs/11-plotagem-interativa/`.

1. **Leia antes de qualquer código**: `.kiro/steering/produto.md`, `.kiro/steering/arquitetura.md`, `.kiro/steering/fluxo-de-trabalho.md`, `.kiro/specs/README.md` (convenções comuns e decisões), `.kiro/specs/criterios-de-aceite.md` e `requirements.md`, `design.md` e `tasks.md` desta spec. Leia também `.kiro/specs/ordem-de-execucao.md` e confira que as specs/tasks das quais esta depende (§1 e §3) já estão implementadas e mergeadas; se não estiverem, pare e me avise.
2. **Prepare**: crie a branch `feat/11-plotagem-interativa` a partir de `main` atualizada. A raiz do git é o diretório pai (`android-calculator-app/`); os comandos Gradle rodam em `PersistentCalculator/`. Abra o PR somente ao final (passo 8).
3. **Execute `tasks.md` em ordem**, uma task por vez. Para cada uma: escreva os testes primeiro quando indicado (TDD), implemente, rode os testes do que mudou e só então marque `- [x]` no próprio `tasks.md`. Ao terminar, verifique **um a um** os critérios de aceite da spec e os gerais, marcando `[x]` só o que foi realmente verificado. Commits por camada (conventional commits em pt-BR), cada commit compilando.
4. **Respeite a arquitetura** (imagem `docs/arch_android.jpeg`): pacotes `core.*`/`feature.<nome>.{data,domain,presentation,navigation,di}` sob `com.br.persistentcalculator`; fluxo `ViewModel → Repository` (ViewModel injeta o repositório ou a classe de domínio pura direto; **UseCase só para regra compartilhada entre 2+ ViewModels**, justificado na seção "Decisões de UseCase" do `design.md`; nunca UseCase de delegação pura); nenhuma feature importa outra; `domain` sem Android; ViewModel sem classe base, `UiState` `sealed class` em `StateFlow`, `UiEvent` `sealed interface` (famílias em telas grandes), `UiEffect` `sealed interface` em `Channel(BUFFERED)` coletado por `CollectEffects`; conteúdo Compose stateless com `@Preview` por estado; `testTag` em `SemanticsTags`; strings em en **e** pt-BR; testes `given/when/then` em inglês, sem Turbine.
5. **Use Koin, nunca Hilt/Dagger** (nada de `@Inject`, `@HiltViewModel`, `@AndroidEntryPoint`): módulo `module { … }` da feature em `di/`, registrado em `app.AppModules`; `viewModel { … }` + `koinViewModel()` na tela; dispatchers por `get(named(DispatcherNames.MAIN|IO|DEFAULT))`; `TimeProvider`/`IdProvider` injetados; todo módulo novo coberto pelo `KoinModulesVerificationTest`; testes Robolectric com `TestPersistentCalculatorApp`; destinos de navegação registrados só no `AppNavHost`.
6. **Verifique** ao final: `./gradlew ktlintFormat` e depois `./gradlew ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug --rerun-tasks` → BUILD SUCCESSFUL, duas vezes. Rode também a checagem por commit (`fluxo-de-trabalho.md` §1.1). Não diga que terminou sem ter rodado.
7. **Atualize `.kiro/specs/ordem-de-execucao.md`**: status desta spec em §6 (data, branch/PR, desvios) e, se alguma dependência real diferiu do previsto, corrija §1–§4, a tabela do `README.md` e registre no histórico.
8. **Abra UM PR** (push da branch + `gh pr create` contra `main`) somente com todos os critérios de aceite marcados e a verificação verde; o corpo segue o modelo de `criterios-de-aceite.md`. Peça o review do Copilot. Se algum critério não puder ser verificado, não abra o PR: explique e me consulte.
9. **Relatório final** (curto): o que foi implementado por requisito, resultado da verificação (número de testes), o que **não** foi possível verificar (ex.: comportamento em aparelho), desvios do design com justificativa.

Observações específicas desta spec: O viewport muda no mesmo evento do gesto; a amostragem roda fora da main com `conflate`/`mapLatest`, chamada pelo `GraphViewModel` direto no `FunctionSampler` (sem UseCase). Animações respeitam a escala do sistema (teste com escala 0). Faça o marco M4 no emulador (fluidez, assíntotas de `tan`, animações removidas) e registre o resultado no PR; use as skills `perfetto-trace-analysis`/`perfetto-sql` se precisar medir quadros.

---
