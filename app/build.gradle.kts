// ========================================================================================
// CONFIGURACIÓN DE PLUGINS (HERRAMIENTAS DE COMPILACIÓN)
// ========================================================================================
plugins {
    // Plugin oficial de Google para compilar aplicaciones Android.
    id("com.android.application")

    // Soporte para el lenguaje Kotlin en Android.
    id("org.jetbrains.kotlin.android")

    // [CRÍTICO] Plugin del Compilador de Compose.
    // A partir de Kotlin 2.0, Google transfirió el compilador de Compose a JetBrains.
    // Sin esta línea, el proyecto fallaría porque la forma antigua (composeOptions) está obsoleta.
    id("org.jetbrains.kotlin.plugin.compose")
}

// ========================================================================================
// CONFIGURACIÓN DEL ENTORNO ANDROID
// ========================================================================================
android {
    // Identificador único para la generación de recursos (R.java).
    // Debe coincidir con el paquete declarado en el Manifest.
    namespace = "com.example.securehome2"

    // Versión del SDK con la que compilamos el código.
    // Usamos API 34 (Android 14) para acceder a las últimas APIs de Bluetooth y Permisos.
    compileSdk = 34

    defaultConfig {
        // ID único de la aplicación en la Play Store y en el dispositivo.
        applicationId = "com.example.securehome2"

        // Versión mínima de Android soportada.
        // API 24 (Android 7.0) asegura compatibilidad con Bluetooth LE moderno.
        minSdk = 24

        // Versión objetivo (la versión con la que hemos probado la app).
        targetSdk = 34

        // Control de versiones interno (entero) y visible (texto).
        versionCode = 1
        versionName = "1.0"

        // Runner para pruebas instrumentadas (JUnit).
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Soporte para vectores (íconos SVG) en versiones antiguas de Android.
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // Configuración de tipos de compilación (Release vs Debug).
    buildTypes {
        release {
            // Minificación: Reduce el tamaño del APK eliminando código no usado.
            // Desactivado (false) por seguridad en esta entrega académica.
            isMinifyEnabled = false

            // Reglas de ofuscación (ProGuard) para proteger el código en producción.
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // Compatibilidad de Java. Aunque usamos Kotlin, la JVM subyacente requiere esto.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    // Configuración específica del compilador de Kotlin.
    kotlinOptions {
        jvmTarget = "1.8"
    }

    // [CRÍTICO] Activación de Jetpack Compose.
    // Esto le dice al Android Gradle Plugin (AGP) que habilite el soporte para
    // la interfaz de usuario declarativa.
    buildFeatures {
        compose = true
    }

    // Resolución de conflictos de empaquetado.
    // Excluye archivos de metadatos de licencias que suelen duplicarse en librerías.
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// ========================================================================================
// GESTIÓN DE DEPENDENCIAS (LIBRERÍAS EXTERNAS)
// ========================================================================================
dependencies {
    // --- LIBRERÍAS NUCLEARES DE ANDROID ---
    // Extensiones KTX para hacer el código Android más idiomático en Kotlin.
    implementation("androidx.core:core-ktx:1.12.0")
    // Gestión del ciclo de vida (Activity/Fragment) adaptada a corrutinas.
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

    // --- JETPACK COMPOSE (INTERFAZ DE USUARIO) ---
    // [IMPORTANTE] BOM (Bill of Materials):
    // Usamos la BOM para gestionar las versiones de todas las librerías de Compose.
    // Esto asegura que todas las sub-librerías (ui, material, graphics) sean compatibles entre sí
    // sin tener que especificar la versión en cada una.
    implementation(platform("androidx.compose:compose-bom:2024.04.01"))

    // Puente entre las Activities clásicas y Compose.
    implementation("androidx.activity:activity-compose:1.9.0")

    // Componentes fundamentales de UI (Layouts, Textos, etc.).
    implementation("androidx.compose.ui:ui")

    // Herramientas gráficas (Pintado, Vectores).
    implementation("androidx.compose.ui:ui-graphics")

    // Previsualización en Android Studio (@Preview).
    implementation("androidx.compose.ui:ui-tooling-preview")

    // Material Design 3: La última guía de diseño de Google (Botones, Tarjetas, Colores).
    implementation("androidx.compose.material3:material3")

    // --- TESTING (PRUEBAS UNITARIAS E INSTRUMENTADAS) ---
    // JUnit 4 para pruebas de lógica pura.
    testImplementation("junit:junit:4.13.2")
    // JUnit Extendido para pruebas en dispositivo.
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    // Espresso: Para pruebas de UI automatizadas.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    // Integración de tests con Compose BOM.
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.04.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")

    // Herramientas de depuración (solo se incluyen en la versión Debug).
    // 'ui-tooling' permite la inspección de layouts en tiempo real.
    debugImplementation("androidx.compose.ui:ui-tooling")
    // Manifest para pruebas de UI.
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}