# Arquitetura e Algoritmos para um Aplicativo de Calculadora

Este documento reúne a visão geral dos algoritmos utilizados por calculadoras modernas para processar expressões matemáticas, seguida pela recomendação de arquitetura ideal para o desenvolvimento de um aplicativo de calculadora completo.

---

## Parte 1: Algoritmos Usados em Calculadoras

Calculadoras resolvem expressões matemáticas transformando o texto digitado pelo usuário em uma estrutura que respeita a ordem de precedência das operações e, em seguida, calculando o resultado passo a passo.

### 1. Análise Sintática (Parsing) e Ordem das Operações
* **Tokenização (Lexer):** Divide a string de entrada (como `2+3*4`) em peças individuais chamadas *tokens* — números, operadores, funções e parênteses.
* **Algoritmo Shunting Yard:** Reordena expressões na notação infixa padrão (`2 + 3 * 4`) para a **notação pós-fixada (Notação Polonesa Reversa - RPN)**, como `2 3 4 * +`, utilizando pilhas (*stacks*) para que a precedência de operadores e os parênteses sejam respeitados automaticamente.
* **Árvores de Expressão / AST (Abstract Syntax Trees):** Constrói uma árvore (geralmente binária) onde os nós filhos são os operandos e os nós pais são as operações, facilitando a avaliação de parênteses aninhados e funções complexas.

### 2. Avaliação da Expressão
* **Avaliação de Pilha Pós-fixada (RPN):** Lê a expressão da esquerda para a direita — empilha os números e, sempre que encontra um operador, desempilha os números necessários, calcula o valor e empilha o resultado de volta até restar apenas o resultado final.
* **Avaliação Recursiva de Árvore:** Avalia primeiro os ramos filhos da árvore e aplica o operador pai de baixo para cima até chegar à raiz.

### 3. Funções Científicas e Equações
* **Redução de Intervalo e Aproximação Polinomial/Tabelas:** Funções trigonométricas, logarítmicas e exponenciais costumam reduzir os valores de entrada para um intervalo pequeno e aproximar os resultados usando séries ou algoritmos otimizados (como CORDIC ou polinômios de Taylor/Chebyshev).
* **Busca Numérica de Raízes (ex: Método de Newton / Secante):** Para resolver equações como `f(x) = 0`, calculadoras partem de uma estimativa inicial e a refinam iterativamente até atingir a precisão desejada.
* **Manipulação Simbólica / Algébrica (Calculadoras CAS):** Calculadoras algébricas manipulam árvores de expressão simbolicamente (simplificando, fatorando ou reorganizando termos) antes ou em vez de substituir variáveis por números.

---

## Parte 2: Recomendação para um App de Calculadora Completa

Para construir um aplicativo de calculadora completa (com suporte a operações básicas, parênteses, potências e funções científicas como `sin`, `cos`, `sqrt`, `log`), a melhor abordagem é combinar o **Algoritmo Shunting Yard** com a **Avaliação Pós-fixada (RPN)**.

Essa dupla é o padrão da indústria porque é muito mais simples de implementar e depurar do que uma árvore sintática (AST) construída do zero, além de lidar naturalmente com precedência de operadores e chamadas de funções.

### 1. Fluxo do Motor de Cálculo (Pipeline)

```
[Entrada do Usuário] 
       │
       ▼
[1. Tokenizar Entrada (Regex)]
       │
       ▼
[2. Validar Sintaxe] ──(Erro de Sintaxe)──► [Exibir Erro]
       │
   (Válida)
       ▼
[3. Aplicar Shunting Yard (Infixa -> RPN)]
       │
       ▼
[4. Avaliar Pilha RPN]
       │
       ▼
<Erro Matemático?> ────(Sim: ex. Divisão por 0)──► [Exibir Erro]
       │
     (Não)
       ▼
[Mostrar Resultado]
```

#### Etapas Detalhadas:
* **Tokenização (Lexer) com Regex:** Utilize expressões regulares simples para quebrar o texto digitado (ex: `2 * sin(30) + 5`) em uma lista de tokens: `['2', '*', 'sin', '(', '30', ')', '+', '5']`.
* **Shunting Yard (Conversão):** O algoritmo lê a lista de tokens e a reorganiza na notação pós-fixada, posicionando os números na ordem exata de execução e resolvendo automaticamente a regra de precedência (multiplicação antes da soma), parênteses aninhados e funções.
* **Avaliação com Pilha (RPN):** Um laço simples percorre os tokens pós-fixados empilhando os números. Ao encontrar um operador (`+`, `*`, `^`) ou função (`sin`, `log`), desempilha os operandos necessários, executa o cálculo usando a biblioteca matemática nativa da linguagem (`Math.sin`, `Math.sqrt`, etc.) e empilha o resultado novamente.

### 2. Quando Usar os Outros Algoritmos?
* **Use AST (Árvore Sintática):** Apenas se o aplicativo precisar exibir o **passo a passo da resolução** (estilo Photomath) ou realizar **álgebra simbólica** (como simplificar `x + x` para `2x`). Para retornar apenas o resultado numérico, a AST adiciona complexidade desnecessária.
* **Use Método de Newton (Numérico):** Apenas se você incluir um módulo dedicado a **"Resolver Equações"** (ex: encontrar `x` em `x^2 - 4 = 0`) ou plotagem de gráficos com cálculo de interseções e raízes.
* **Evite implementar Taylor / CORDIC manualmente:** As linguagens de programação modernas (JavaScript, Python, Swift, Kotlin, C#) já contam com bibliotecas matemáticas nativas (`Math`) altamente otimizadas em baixo nível para calcular funções trigonométricas e logarítmicas com máxima precisão e desempenho.

### 3. Boas Práticas para Evitar Bugs Comuns
* **Operador Unário (Números Negativos):** No Shunting Yard, diferencie o sinal `-` de subtração (ex: `5 - 3`) do `-` negativo unário (ex: `-3 + 5` ou `2 * -3`). Trate o negativo unário como um operador especial com alta precedência.
* **Precisão de Ponto Flutuante:** Na aritmética binária padrão (IEEE 754), operações como `0.1 + 0.2` resultam em `0.30000000000000004`. Utilize bibliotecas de precisão decimal (como `decimal.js` em JavaScript ou o módulo `decimal` em Python) para evitar exibir erros de arredondamento ao usuário.
* **Multiplicação Implícita:** Durante a etapa de tokenização, insira automaticamente o operador `*` quando o usuário digitar expressões como `2(3+4)` ou `2π`, convertendo-as para `2*(3+4)` e `2*π` antes de enviá-las ao Shunting Yard.
