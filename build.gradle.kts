// Root build file — only declares plugin versions.
// Modules apply plugins themselves via id("...") in their own build.gradle.kts.
plugins {
    id("com.android.application") version "8.2.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false
}