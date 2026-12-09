import java.util.Base64

plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }

val releaseKeystorePath = System.getenv("FLIXORA_KEYSTORE_PATH")
val releaseStorePassword = System.getenv("FLIXORA_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("FLIXORA_KEY_ALIAS")
val releaseKeyPassword = System.getenv("FLIXORA_KEY_PASSWORD")

android {
 namespace="com.flixora.nativetv"; compileSdk=35
 defaultConfig { applicationId="com.flixora.nativetv"; minSdk=23; targetSdk=33; versionCode=System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?:1; versionName="1.0.${System.getenv("GITHUB_RUN_NUMBER") ?: "1"}"; ndk{abiFilters += listOf("arm64-v8a","armeabi-v7a")}; externalNativeBuild{cmake{cppFlags += "-std=c++17"}} }
 signingConfigs {
  create("release") {
   storeFile = file(requireNotNull(releaseKeystorePath) { "Missing FLIXORA_KEYSTORE_PATH; configure the permanent FLIXORA signing secrets." })
   storePassword = requireNotNull(releaseStorePassword) { "Missing FLIXORA_STORE_PASSWORD." }
   keyAlias = requireNotNull(releaseKeyAlias) { "Missing FLIXORA_KEY_ALIAS." }
   keyPassword = requireNotNull(releaseKeyPassword) { "Missing FLIXORA_KEY_PASSWORD." }
  }
 }
 buildTypes{debug{isMinifyEnabled=false};release{isMinifyEnabled=true;isShrinkResources=true;signingConfig=signingConfigs.getByName("release");proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro")}}
 buildFeatures{compose=true;buildConfig=true};compileOptions{sourceCompatibility=JavaVersion.VERSION_17;targetCompatibility=JavaVersion.VERSION_17};kotlinOptions{jvmTarget="17"}
 externalNativeBuild{cmake{path=file("src/main/cpp/CMakeLists.txt");version="3.22.1"}}
 packaging{jniLibs{useLegacyPackaging=true};resources{excludes += setOf("/META-INF/{AL2.0,LGPL2.1}","/META-INF/DEPENDENCIES","/META-INF/LICENSE*","/META-INF/NOTICE*")}}
}
dependencies{
 val bom=platform("androidx.compose:compose-bom:2025.02.00");implementation(bom)
 implementation("androidx.activity:activity-compose:1.10.1");implementation("androidx.compose.ui:ui");implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.foundation:foundation");implementation("androidx.compose.material3:material3")
 implementation("androidx.media3:media3-exoplayer:1.6.1");implementation("androidx.media3:media3-exoplayer-hls:1.6.1");implementation("androidx.media3:media3-exoplayer-dash:1.6.1");implementation("androidx.media3:media3-ui:1.6.1")
 implementation("androidx.work:work-runtime-ktx:2.10.0")
 implementation("io.coil-kt:coil-compose:2.7.0");implementation("com.google.zxing:core:3.5.3");implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1");debugImplementation("androidx.compose.ui:ui-tooling")
}
val decodeBuild600Fonts by tasks.registering {
    val root = rootProject.layout.projectDirectory
    val robotoSource = root.file("font-assets/RobotoSlab-wght.ttf.base64")
    val logoSource = root.file("font-assets/BlackOpsOne.ttf.base64")
    val playerRobotoSource = root.file("font-assets/Roboto-variable.ttf.base64")
    val robotoOutput = layout.projectDirectory.file("src/main/res/font/roboto_slab_variable.ttf")
    val logoOutput = layout.projectDirectory.file("src/main/res/font/black_ops_one_regular.ttf")
    val playerRobotoOutput = layout.projectDirectory.file("src/main/res/font/roboto_variable.ttf")
    inputs.files(robotoSource, logoSource, playerRobotoSource)
    outputs.files(robotoOutput, logoOutput, playerRobotoOutput)
    doLast {
        robotoOutput.asFile.parentFile.mkdirs()
        robotoOutput.asFile.writeBytes(Base64.getMimeDecoder().decode(robotoSource.asFile.readText()))
        logoOutput.asFile.writeBytes(Base64.getMimeDecoder().decode(logoSource.asFile.readText()))
        playerRobotoOutput.asFile.writeBytes(Base64.getMimeDecoder().decode(playerRobotoSource.asFile.readText()))
    }
}
tasks.configureEach {
    if (name == "preBuild") dependsOn(decodeBuild600Fonts)
}
