plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
}

providers.gradleProperty("out").orNull?.let { out ->
    allprojects { layout.buildDirectory.set(file("$out/${project.name}")) }
}
