plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

// Regras, telas, bots, treinadores e puzzles são os arquivos do app Android: mudou lá, mudou aqui.
// Ficam de fora só os que falam direto com o Android; os substitutos estão em src/iosMain.
val codigoComum by tasks.registering(Sync::class) {
    from("../../android/app/src/main/java")
    into(layout.buildDirectory.dir("codigoComum"))
    listOf(
        "MainActivity", "XadrezApp", "plataforma/Plataforma", "plataforma/Internet",
        "audio/BoardFeedback", "audio/BoardSounds", "audio/Haptics",
        "coach/CoachVoice", "coach/RecordedVoice", "engine/StockfishEngine",
    ).forEach { exclude("io/github/batatinha/xadrez/$it.kt") }
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "XadrezKit"
            isStatic = true
            binaryOption("bundleId", "io.github.batatinha.xadrez.kit")
        }
    }

    sourceSets {
        iosMain {
            kotlin.srcDir(codigoComum)
            dependencies {
                implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
                implementation("org.jetbrains.compose.ui:ui:1.13.0")
                implementation("org.jetbrains.compose.ui:ui-backhandler:1.13.0")
                implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
                implementation("org.jetbrains.compose.animation:animation:1.13.0")
                implementation("org.jetbrains.compose.material3:material3:1.13.0")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-savedstate:2.11.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            }
        }
    }
}
