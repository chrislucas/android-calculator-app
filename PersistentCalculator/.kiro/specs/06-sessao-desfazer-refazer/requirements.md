# 06 — Sessão e desfazer/refazer — Requisitos

## Introdução

Atende a dois itens do comentário original:
- **Não funcional**: "manter as expressões validadas e executadas em memória numa estrutura de chave e valor; a chave é a data e hora (timestamp)". Vira a **fita da sessão**: um registro em memória das operações da sessão atual, chaveado por timestamp, exibido acima do visor como uma fita de calculadora de mesa.
- **Futuro**: "implementar uma estrutura de dados ou pattern que armazena as operações realizadas em memória e permita realizar um desfazer". Vira **desfazer/refazer** da edição, com o padrão **Memento**.

O banco (spec 05) continua sendo a fonte de verdade do histórico; a fita é a memória rápida da sessão.

## Requisitos

### R1 — Fita da sessão (chave → valor)
1. `SessionOperationLog` (interface em `core.operation.domain`) SHALL guardar `Operation`s em memória numa estrutura ordenada **chave → valor** com chave = `timestamp` (`Long`), expondo `put(operation)`, `observe(): Flow<List<Operation>>` (ordem crescente de timestamp), `get(timestamp)`, `clear()`.
2. A implementação SHALL ser *thread-safe* e de escopo **Singleton** (vive enquanto o processo vive); não sobrevive à morte do processo (por definição de sessão).
3. Chaves SHALL ser únicas: o `RoomOperationRepository` passa a usar um `MonotonicTimeProvider` no `record` que garante timestamps estritamente crescentes dentro do processo (dois `=` no mesmo milissegundo recebem `t` e `t+1`).
4. Toda operação gravada com sucesso no banco SHALL entrar na fita (depois do banco, para a fita nunca ter o que o banco não tem). Quem orquestra as duas fontes é o próprio `OperationRepository.record` (o repositório coordena suas fontes de dados); a calculadora não muda e não há UseCase.
5. A fita SHALL ter limite de 200 entradas (descarta as mais antigas).
6. O `CalculatorViewModel` SHALL observar a fita por `SessionOperationLog.observe()` direto (delegação pura, sem UseCase).

### R2 — Fita na tela
1. A calculadora SHALL mostrar a fita acima do visor: lista rolável com `expressão = resultado`, a mais recente embaixo, rolando sozinha para a última ao chegar uma nova.
2. Tocar numa linha da fita SHALL inserir o **resultado** dela na expressão atual (com multiplicação implícita quando couber; com resultado exibido, começa expressão nova com esse valor).
3. A fita SHALL ficar recolhida quando não há espaço (altura < 600 dp em retrato com painel científico aberto), com um controle para expandir. *(2026-12-07: o limite passou a 888,5 dp, a altura em que fita, visor e teclas de 48 dp cabem juntos; com 600 dp, as teclas de um celular de 411 × 891 dp ficavam com ~36 dp e o texto era cortado. Ver `PortraitKeyLayout`.)*

### R3 — Desfazer/refazer (Memento)
1. Toda mudança do editor (tecla, apagar, limpar, `=`, inserir da fita) SHALL guardar o estado anterior (`EditorState`, o *memento*) numa pilha de desfazer limitada a 100 passos.
2. **Desfazer** SHALL restaurar o estado anterior e empilhá-lo em refazer; **refazer** SHALL reaplicar. Nova edição depois de desfazer SHALL limpar a pilha de refazer.
3. Desfazer depois de um `=` SHALL voltar à expressão antes do `=`; **não** apaga a operação gravada no banco nem da fita.
4. Botões de desfazer/refazer SHALL aparecer na barra, desabilitados quando a pilha correspondente estiver vazia (`canUndo`/`canRedo` no estado), com descrição falada.
5. As pilhas SHALL sobreviver à rotação (vivem no ViewModel); não precisam sobreviver à morte do processo (registrado como decisão).
