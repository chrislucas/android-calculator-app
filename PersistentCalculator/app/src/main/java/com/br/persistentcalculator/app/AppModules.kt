package com.br.persistentcalculator.app

import com.br.persistentcalculator.core.di.coreModules
import com.br.persistentcalculator.feature.calculator.di.calculatorModule
import org.koin.core.module.Module

/**
 * Todos os módulos Koin do app. Cada spec acrescenta aqui o módulo da sua feature e o cobre no
 * `KoinModulesVerificationTest`.
 */
val appModules: List<Module> = coreModules + calculatorModule
