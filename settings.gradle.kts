import java.net.URI

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
        maven { url = URI.create("https://artifact.bytedance.com/repository/pangle") }
        maven { url = URI.create("https://android-sdk.is.com/") }
        maven {
            url = URI.create("https://dl-maven-android.mintegral.com/repository/mbridge_android_sdk_oversea")
        }

        // GitHub Packages cho Ads-SDK & IAP-SDK.
        // Credentials live in ~/.gradle/gradle.properties, never in the project's gradle.properties.
        val username = providers.gradleProperty("ads_username").orNull
            ?: error("Missing 'ads_username'. Add it to ~/.gradle/gradle.properties")
        val password = providers.gradleProperty("ads_password").orNull
            ?: error("Missing 'ads_password'. Add it to ~/.gradle/gradle.properties")
        maven {
            url = URI.create("https://maven.pkg.github.com/Thai-Minh/Ads-SDK")
            isAllowInsecureProtocol = true
            credentials {
                this.username = username
                this.password = password
            }
        }

        maven {
            url = URI.create("https://maven.pkg.github.com/Thai-Minh/IAP-SDK")
            isAllowInsecureProtocol = true
            credentials {
                this.username = username
                this.password = password
            }
        }
    }
}

rootProject.name = "Base Code Compose"
include(":app")
include(":ads")
