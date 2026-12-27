# Protege classes JNI da libtorrent4j
-keep class org.libtorrent4j.swig.libtorrent_jni { *; }
-keep class org.libtorrent4j.** { *; }
-dontwarn org.libtorrent4j.**

# Manter classes do servidor HTTP nativo do Java
-keep class com.sun.net.httpserver.** { *; }
-dontwarn com.sun.net.httpserver.**

# Manter ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Regras gerais
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception

# Otimizações
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification