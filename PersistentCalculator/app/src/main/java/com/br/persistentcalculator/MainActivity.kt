package com.br.persistentcalculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.br.persistentcalculator.ui.components.CalculatorScreen
import com.br.persistentcalculator.ui.components.ScientificCalculatorScreen
import com.br.persistentcalculator.ui.theme.PersistentCalculatorTheme

/**
 *  App de calculadora
 *  - Funcionalidades
 *      - Executar expressões aritméticas simples
 *          - Requisitos funcionais
 *              - Usar Parenteses e aplicar corretamente as regras de prioridades
 *              - Mostrar a expressão num visor
 *              - Executar expressão sempre que for válida e mostrar o resultado num visor abaixo
 *              - sempre que um
 *          - Requisito não funcional
 *              - Manter as expressões válidadas e executadas em memória numa estrutura de chave e valor
 *                  - a chave é a data e hora (timestamp),
 *                  - o valor é uma estrutura de dados que armaz
 *          - Futuro
 *              - auto completar parenteses, chaves e colchetes
 *              - Posssibilitar chaves e colchetes
 *              - implementar uma estrutura de dados ou pattern que armazena as operações realizadas
 *              em memória e permita realizar um desfazer
 *              - Criar um repositório local usando um banco de dados relacional
 *              para armazenar a expressão númerica ou funçào executada e pelo usuário, sqlite
 *                  - Chamemos de Operação
 *                  - A estrutura de dados que representa essa operação é mais complexa
 *                      - Operation
 *                          - id: String (UUUID)
 *                          - parentId: String? (UUDI) -
 *                          - timestamp: long
 *                          - mathExpression: String
 *                          - result: String|Number
 *                  - Requisito funcional
 *                      - Armazenar uma operação no banco de dados
 *                      - Permitir voltar a uma operação e continuar dela, gerando um novo registro
 *                      cujo pai é a operação inicial
 *                      - mostrar uma lista de operações
 *                      - navegar entre as listas de operações
 *
 *
 *
 *          - Ter recurso para aplicar funções:
 *              - trignonometricas
 *              - trigométricas inversas
 *              - constantes: PI, euler, euler^x
 */

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PersistentCalculatorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CalculatorScreen(
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun GreetingPreview() {
    PersistentCalculatorTheme {
        Greeting("Android")
    }
}
