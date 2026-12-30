import java.util.Base64
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun configurationValue(name: String): String {
    val local = localProperties.getProperty(name)?.trim()
    val gradle = providers.gradleProperty(name).orNull?.trim()
    val environment = providers.environmentVariable(name).orNull?.trim()
    return sequenceOf(local, gradle, environment).firstOrNull { !it.isNullOrBlank() }.orEmpty()
}

fun configString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

fun validatePublicKey(key: String) {
    if (key.contains("service_role", ignoreCase = true)) {
        throw GradleException("SUPABASE_PUBLISHABLE_KEY must never be a service-role key.")
    }
    if (key.startsWith("eyJ")) {
        val payload = key.split(".").getOrNull(1) ?: return
        val decoded = runCatching {
            Base64.getUrlDecoder().decode(payload)
                .toString(Charsets.UTF_8)
        }.getOrDefault("")
        if (decoded.contains("\"role\":\"service_role\"") ||
            decoded.contains("\"role\": \"service_role\"")
        ) {
            throw GradleException("SUPABASE_PUBLISHABLE_KEY must never be a service-role JWT.")
        }
    }
}

val supabaseUrl = configurationValue("SUPABASE_URL")
val supabasePublishableKey = configurationValue("SUPABASE_PUBLISHABLE_KEY")
    .ifBlank { configurationValue("SUPABASE_ANON_KEY") }

listOf(
    "SUPABASE_SERVICE_ROLE_KEY",
    "SUPABASE_DB_PASSWORD",
    "SUPABASE_DATABASE_PASSWORD"
).forEach { forbidden ->
    if (configurationValue(forbidden).isNotBlank()) {
        throw GradleException("$forbidden is forbidden in Android configuration.")
    }
}
validatePublicKey(supabasePublishableKey)

android {
    namespace = "com.tyretrack.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tyretrack.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "SUPABASE_URL", configString(supabaseUrl))
        buildConfigField(
            "String",
            "SUPABASE_PUBLISHABLE_KEY",
            configString(supabasePublishableKey)
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

}

dependencies {
    configurations.configureEach {
        resolutionStrategy {
            force("androidx.browser:browser:1.8.0")
            force("androidx.lifecycle:lifecycle-viewmodel-compose-android:2.8.7")
            force("androidx.lifecycle:lifecycle-runtime-compose-android:2.8.7")
            force("com.squareup.okhttp3:okhttp-android:5.0.0")
            force("co.touchlab:kermit-android:2.1.0")
            force("co.touchlab:kermit-core-android:2.1.0")
        }
    }
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation(platform("io.github.jan-tennert.supabase:bom:3.9.0"))
    implementation("io.github.jan-tennert.supabase:supabase-kt")
    implementation("io.github.jan-tennert.supabase:auth-kt")
    implementation("io.github.jan-tennert.supabase:postgrest-kt")
    implementation("io.ktor:ktor-client-okhttp:3.6.3")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    kapt("androidx.room:room-compiler:2.8.5")
    kapt("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.21")
    implementation("androidx.security:security-crypto:1.1.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
