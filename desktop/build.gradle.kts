import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
}

sourceSets {
    main {
        // Comparte los stickers PNG de Android sin duplicar archivos en el repo.
        resources.srcDir("../app/src/main/assets")
    }
}

dependencies {
    implementation(project(":core"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(libs.kotlinx.coroutines.swing)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

compose.desktop {
    application {
        mainClass = "com.vidcam.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb)
            packageName = "vidcam"
            packageVersion = "1.12.0"
            description = "VidCam Studio — Editor rápido de vídeos verticales para Linux"
            vendor = "Alex Zamorano"

            linux {
                menuGroup = "AudioVideo;Video;AudioVideoEditing;"
                shortcut = true
            }
        }
    }
}
