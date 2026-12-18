plugins {
    kotlin("js") version "2.1.20"
}

group = "com.campusbite"
version = "1.0.0"

kotlin {
    js(IR) {
        browser {
            commonWebpackConfig {
                outputFileName = "campusbite.js"
            }
        }
        binaries.executable()
    }
}
