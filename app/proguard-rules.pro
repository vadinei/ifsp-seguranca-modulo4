# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
#############################################
# ANDROIDX SECURITY (EncryptedSharedPreferences)
#############################################
-keep class androidx.security.crypto.** { *; }
-dontwarn androidx.security.crypto.**

#############################################
# OKHTTP (SSL PINNING)
#############################################
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**

# Mantém nomes de métodos usados internamente
-keepattributes Signature
-keepattributes *Annotation*

#############################################
# CRYPTO (Javax)
#############################################
-keep class javax.crypto.** { *; }
-dontwarn javax.crypto.**

#############################################
# KOTLIN (evita problemas com metadata)
#############################################
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**

#############################################
# ANDROID (boas práticas)
#############################################
-dontwarn org.conscrypt.**

#############################################
# SEM PROTEÇÃO
#############################################
# Não realiza a proteção:
# -keep class * { *; }