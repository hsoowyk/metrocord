# O app não usa reflexão; o R8 pode encolher tudo.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-repackageclasses
-allowaccessmodification

# Ponte JS do login pelo navegador
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }

# Ponte JNI da libmetrodave: o código nativo procura estas classes e métodos pelo nome.
-keep class app.metrocord.voice.Dave { *; }
-keep class app.metrocord.voice.Opus { *; }
