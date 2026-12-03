plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.persistentcalculator.code.quality)
    alias(libs.plugins.persistentcalculator.android.lint)
    alias(libs.plugins.persistentcalculator.android.coverage)
}

android {
    namespace = "com.br.persistentcalculator"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.br.persistentcalculator"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        viewBinding = true
    }

    // https://blog.kotlin-academy.com/localization-in-jetpack-compose-71b7f7233243
    // https://developer.android.com/guide/topics/resources/app-languages?utm_source=android-studio-app&utm_medium=app#locale-names
    androidResources {
        /*
            Execution failed for task ':app:processDebugMainManifest'. >
            Locale config generation was requested but user locale config is present in manifest
            Option 1: Use Automatic Generation (Recommended)
                - Delete the following attribute from the <application> tag:
                    - android:localeConfig="@xml/locales_config"

            adicionar no app/build.gradle(.ktd)
            android {
                androidResources {
                    generateLocaleConfig = true
                }
            }


            Option 2: Use Manual Configuration

            - maintain our own res/xml/locales_config.xml

            - adicionar no app/build.gradle(.kts)
            android {
                androidResources {
                    generateLocaleConfig = false
                }
            }
                - Ou deixar sem esse bloco mesmo

         */
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    /*
    kotlinx-coroutines-core	Standard coroutine functions (launch, async, Flow).
    kotlinx-coroutines-android	Adds Dispatchers.Main and Android-specific exception logging.
    lifecycle-viewmodel-ktx	Provides viewModelScope for structured concurrency in ViewModels.
    kotlinx-coroutines-test	Utilities like runTest and TestDispatcher for unit tests.
     */

    // coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    testImplementation(libs.junit.jupiter)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")

    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")

    // Alternatively - without an Android dependency.
    implementation("androidx.datastore:datastore-preferences-core:1.2.1")

    // Alternatively - without an Android dependency.
    implementation("androidx.datastore:datastore-core:1.2.1")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    implementation("com.google.protobuf:protobuf-kotlin-lite:4.34.1")

    val workVersion = "2.11.2"

    // (Java only)
    implementation("androidx.work:work-runtime:$workVersion")

    // Kotlin + coroutines
    implementation("androidx.work:work-runtime-ktx:$workVersion")

    // optional - RxJava2 support
    implementation("androidx.work:work-rxjava2:$workVersion")

    // optional - GCMNetworkManager support
    implementation("androidx.work:work-gcm:$workVersion")

    // optional - Test helpers
    androidTestImplementation("androidx.work:work-testing:$workVersion")

    // optional - Multiprocess support
    implementation("androidx.work:work-multiprocess:$workVersion")

    testImplementation("io.mockk:mockk:1.14.9")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation("io.mockk:mockk-android:1.14.9")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.navigation:navigation-testing:2.9.7")
    testImplementation("org.robolectric:robolectric:4.16.1")

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
