import java.util.Properties

plugins {
	// AGP 9 compiles Kotlin itself, so there is no separate kotlin-android plugin.
	alias(libs.plugins.android.application)
	alias(libs.plugins.kotlin.compose)
	alias(libs.plugins.kotlin.serialization)
}

// Release signing: signing.properties for local builds, environment variables on CI.
val signing = Properties().apply {
	rootProject.file("signing.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
fun signingValue(key: String, env: String): String? =
	signing.getProperty(key) ?: providers.environmentVariable(env).orNull?.takeIf { it.isNotBlank() }

android {
	namespace = "ir.mmd.androidDev.fastQr"
	compileSdk {
		version = release(37) { minorApiLevel = 2 }
	}
	
	defaultConfig {
		applicationId = "ir.mmd.androidDev.fastQr"
		minSdk = 26
		targetSdk = 37
		versionCode = 3
		versionName = "2.0.0"
	}
	
	signingConfigs {
		val store = signingValue("storeFile", "SIGNING_STORE_FILE")
		if (store != null) {
			create("release") {
				storeFile = rootProject.file(store)
				storePassword = signingValue("storePassword", "SIGNING_STORE_PASSWORD")
				keyAlias = signingValue("keyAlias", "SIGNING_KEY_ALIAS")
				keyPassword = signingValue("keyPassword", "SIGNING_KEY_PASSWORD")
					?: signingValue("storePassword", "SIGNING_STORE_PASSWORD")
			}
		}
	}
	
	buildTypes {
		release {
			isMinifyEnabled = true
			isShrinkResources = true
			proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
			signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
		}
	}
	
	lint {
		warningsAsErrors = false
		abortOnError = true
		disable += listOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable")
	}
	
	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}
	
	buildFeatures {
		compose = true
	}
	
	packaging {
		resources {
			excludes += "/META-INF/{AL2.0,LGPL2.1}"
		}
	}
	
	testOptions {
		unitTests {
			isIncludeAndroidResources = true
			all {
				it.maxHeapSize = "2g"
				it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
				// ./gradlew testDebugUnitTest -Pscreenshots refreshes the pictures in docs/screenshots.
				if (providers.gradleProperty("screenshots").isPresent) {
					it.systemProperty("screenshots", rootDir.resolve("docs/screenshots").path)
				}
			}
		}
	}
}

kotlin {
	compilerOptions {
		optIn.addAll(
			"androidx.compose.material3.ExperimentalMaterial3Api",
			"androidx.compose.material3.ExperimentalMaterial3ExpressiveApi"
		)
	}
}

dependencies {
	implementation(platform(libs.compose.bom))
	implementation(libs.androidx.core)
	implementation(libs.androidx.activity.compose)
	implementation(libs.androidx.lifecycle.runtime.compose)
	implementation(libs.androidx.datastore)
	implementation(libs.androidx.graphics.shapes)
	implementation(libs.compose.ui)
	implementation(libs.compose.ui.graphics)
	implementation(libs.compose.ui.tooling.preview)
	implementation(libs.compose.material3)
	implementation(libs.kotlinx.serialization.json)
	implementation(libs.kotlinx.coroutines.android)
	implementation(libs.zxing.core)
	
	debugImplementation(libs.compose.ui.tooling)
	debugImplementation(libs.compose.ui.test.manifest)
	
	testImplementation(platform(libs.compose.bom))
	testImplementation(libs.junit)
	testImplementation(libs.robolectric)
	testImplementation(libs.compose.ui.test.junit4)
}
