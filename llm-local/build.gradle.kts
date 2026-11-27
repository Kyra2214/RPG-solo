plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}
android {
    namespace = "dev.rpgsolo.llm"
    compileSdk = 35
    // 5.1.2: NDK fixo, o mesmo instalado pelo CI (.github/workflows/android-ci.yml); r27c.
    ndkVersion = "27.2.12479018"
    defaultConfig {
        minSdk = 26
        // 5.1.1: ABIs limitadas ao necessário. arm64-v8a é o aparelho real; x86_64 só para o emulador do CI.
        // Sem armeabi-v7a/x86: o 1,5B em Q4 não é viável em 32 bits e cada ABI extra incha o APK.
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        externalNativeBuild { cmake { arguments += listOf("-DANDROID_STL=c++_shared") } }
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    // 5.2.1: o LocalLlmProvider implementa o contrato AiProvider do módulo :ai.
    implementation(project(":ai"))
    // 5.4.2: exportação/leitura dos resultados da bateria em JSON (mesma dependência do módulo :ai).
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
