// Top-level build file. Plugins are declared here without applying them so that
// the versions live in one place (gradle/libs.versions.toml) and modules opt in.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.paparazzi) apply false
}
