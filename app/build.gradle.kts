plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// Google Play gets the app bundle, and it must not contain a donation link. Building a bundle leaves
// the Ko-fi code, texts and logo out; every APK build (F-Droid, GitHub, Run in Android Studio) has them.
val forPlay = gradle.startParameter.taskNames.any { it.substringAfterLast(':').startsWith("bundle") }

// The check above only sees the names as typed, so an abbreviation such as `bR` would slip through.
// The task graph has the real tasks: stop before a bundle with the Ko-fi button gets built.
gradle.taskGraph.whenReady {
    val buildsBundle = allTasks.any { it.project == project && it.name.matches(Regex("package.*Bundle")) }
    if (buildsBundle && !forPlay) {
        throw GradleException(
            "This bundle would contain the Ko-fi button, which is not allowed on Google Play. " +
                "Write the task name out in full, e.g. ./gradlew bundleRelease"
        )
    }
}

android {
    sourceSets["main"].apply {
        kotlin.srcDir(if (forPlay) "src/supportOff/kotlin" else "src/supportOn/kotlin")
        if (!forPlay) res.srcDir("src/supportOn/res")
    }

    namespace = "com.quantum_prof.vtscansuite"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.quantum_prof.vtscansuite"
        minSdk = 30
        targetSdk = 36
        versionCode = 8
        versionName = "3.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            vcsInfo {
                // F-Droid baut den getaggten Commit und vergleicht das Ergebnis mit der
                // veroeffentlichten APK. Der eingebettete Commit-Hash wuerde dabei immer
                // abweichen, also wird er nicht in die APK geschrieben.
                include = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        // Wird für BuildConfig.DEBUG gebraucht (HTTP-Logging nur im Debug-Build).
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { test ->
            // Screenshots liegen in app/src/test/screenshots:
            //   ./gradlew testDebugUnitTest -Pscreenshots=record   neu aufnehmen
            //   ./gradlew testDebugUnitTest -Pscreenshots=verify   mit den Aufnahmen vergleichen
            // Ohne Angabe wird nur geprüft, dass alles rendert: Schriftglättung unterscheidet
            // sich je nach Betriebssystem, ein Vergleich in der CI wäre deshalb unzuverlässig.
            val mode = providers.gradleProperty("screenshots").orNull
            test.inputs.property("screenshots", mode ?: "off")
            if (mode != null) {
                test.systemProperty("roborazzi.test.$mode", "true")
                test.outputs.upToDateWhen { false }
            }
            test.maxHeapSize = "1536m"
            test.maxParallelForks = 2
        }
    }

    lint {
        // Existing lint findings are recorded in the baseline so CI only fails on new issues.
        baseline = file("lint-baseline.xml")
    }

    dependenciesInfo {
        // Deaktiviert die Metadaten für Abhängigkeiten in der APK
        includeInApk = false
        // Deaktiviert die Metadaten für Abhängigkeiten im App Bundle (AAB)
        includeInBundle = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        // Opt-in auf das künftige Standardverhalten (Annotation gilt für Param + Feld), KT-73255
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}


dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    // Screenshot-Tests: laufen auf der JVM und landen nie in der App.
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.androidx.junit)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    val composeBom = platform("androidx.compose:compose-bom:2025.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    testImplementation(composeBom)

    // Core Compose libraries
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Integration with Activities
    implementation("androidx.activity:activity-compose:1.13.0")

    // Tooling support (debug)
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ... other dependencies
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0") // Hauptversion muss zu Retrofit passen

    implementation("androidx.datastore:datastore-preferences:1.2.1")
    // Falls du zusätzlich Proto DataStore nutzt:
    implementation("androidx.datastore:datastore:1.2.1")
}