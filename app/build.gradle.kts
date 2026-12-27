import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.util.Locale

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
// The production key is owned by the publisher. Never commit it or its passwords.
val signingEnv = listOf("SEPIDEH_KEYSTORE_PATH", "SEPIDEH_STORE_PASSWORD", "SEPIDEH_KEY_ALIAS", "SEPIDEH_KEY_PASSWORD").associateWith { System.getenv(it)?.takeIf { value -> value.isNotBlank() } }
val releaseSigningReady = signingEnv.values.all { it != null }
require(signingEnv.values.none { it != null } || releaseSigningReady) { "Supply all four Sepideh signing environment variables or none." }
// A public certificate fingerprint is safe to commit; the private key is not.
// Fail closed on a different signing identity, even if a different keystore is valid.
if (releaseSigningReady) {
    val pinFile = rootProject.file("release-signing.sha256")
    require(pinFile.isFile) { "Initialize the owner's release certificate pin before signing." }
    val expected = pinFile.readText().trim().lowercase(Locale.ROOT)
    require(expected.matches(Regex("[0-9a-f]{64}"))) { "Invalid release certificate fingerprint." }
    val keyFile = file(requireNotNull(signingEnv["SEPIDEH_KEYSTORE_PATH"]))
    require(keyFile.isFile) { "Owner release keystore is missing." }
    val store = KeyStore.getInstance(keyFile, requireNotNull(signingEnv["SEPIDEH_STORE_PASSWORD"]).toCharArray())
    val alias = requireNotNull(signingEnv["SEPIDEH_KEY_ALIAS"])
    require(store.isKeyEntry(alias)) { "Release alias does not identify a key." }
    val cert = requireNotNull(store.getCertificate(alias))
    val actual = MessageDigest.getInstance("SHA-256").digest(cert.encoded).joinToString("") { "%02x".format(it.toInt() and 255) }
    require(actual == expected) { "Signing certificate differs from the permanent Sepideh pin. Do not publish." }
    require(store.getKey(alias, requireNotNull(signingEnv["SEPIDEH_KEY_PASSWORD"]).toCharArray()) is PrivateKey) { "Private release key unavailable." }
}
android {
    namespace = "ir.clockapp"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.clockapp"
        minSdk = 26
        targetSdk = 35
        versionCode = 27
        versionName = "3.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true; buildConfig = true }
    signingConfigs {
        if (releaseSigningReady) create("sepidehRelease") {
            storeFile = file(requireNotNull(signingEnv["SEPIDEH_KEYSTORE_PATH"]))
            storePassword = signingEnv["SEPIDEH_STORE_PASSWORD"]
            keyAlias = signingEnv["SEPIDEH_KEY_ALIAS"]
            keyPassword = signingEnv["SEPIDEH_KEY_PASSWORD"]
        }
    }
    buildTypes {
        // Test builds install next to the real app and never touch its data.
        getByName("debug") { applicationIdSuffix = ".neo" }
        getByName("release") {
            isDebuggable = false
            if (releaseSigningReady) signingConfig = signingConfigs.getByName("sepidehRelease")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
dependencies {
    implementation("androidx.compose.animation:animation-core")
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.7")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
