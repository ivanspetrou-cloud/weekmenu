plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "ru.weekmenu.app"
    compileSdk = 35
    defaultConfig {
        // тот же applicationId, что у старой веб-версии: APK ставится поверх и забирает её данные
        applicationId = "ru.weekmenu.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 5
        versionName = "2.3"
    }
    buildTypes {
        // переключатель Pro без покупки: в отладке всегда, в релизе — только в тестовой сборке
        // ./gradlew assembleRelease -PwithSteps -PproToggle
        debug { buildConfigField("boolean", "PRO_TOGGLE", "true") }
        release {
            buildConfigField("boolean", "PRO_TOGGLE", if (project.hasProperty("proToggle")) "true" else "false")
            isMinifyEnabled = true
            isShrinkResources = true
            // та же подпись, что у прежних сборок: ставится поверх и сохраняет данные
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures { compose = true; buildConfig = true }
    androidResources { noCompress += listOf("json") }
    // в Google Play картинки шагов приходят пакетом ресурсов (AAB);
    // в отладочной сборке — прямо в APK, чтобы проверять на эмуляторе
    assetPacks += listOf(":steps_pack")
    sourceSets.getByName("debug").assets.srcDir("../steps_pack/src/main/assets")
    // полный APK для ручной установки: ./gradlew assembleRelease -PwithSteps
    if (project.hasProperty("withSteps")) sourceSets.getByName("release").assets.srcDir(
        (project.findProperty("stepsDir") as String?) ?: "../steps_pack/src/main/assets")
}

kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.android.billingclient:billing-ktx:9.2.1")
    testImplementation("junit:junit:4.13.2")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.2")
}
