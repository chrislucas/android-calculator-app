plugins {
    alias(libs.plugins.persistentcalculator.android.application)
    alias(libs.plugins.persistentcalculator.android.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.persistentcalculator.room)
}

android {
    namespace = "com.br.persistentcalculator"

    defaultConfig {
        applicationId = "com.br.persistentcalculator"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    androidResources {
        // Gera o locale config a partir de values/ e values-pt-rBR/ (sem android:localeConfig no manifest).
        generateLocaleConfig = true
    }
}

coverageRules {
    // Motor de expressões (spec 02): Kotlin puro, regra crítica.
    packageLineCoverage.put("com.br.persistentcalculator.core.expression*", 0.90)
    // Motor de gráficos (spec 10): domínio puro, amostragem e análise numérica.
    packageLineCoverage.put("com.br.persistentcalculator.feature.graph.domain*", 0.90)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    testImplementation(libs.androidx.navigation.testing)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
    testImplementation(platform(libs.koin.bom))
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
