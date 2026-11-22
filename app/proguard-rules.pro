# Folio — R8 kuralları

# PdfBox-Android: isteğe bağlı JPEG2000 çözücü uygulamada yok; uyarıları sustur.
-dontwarn com.gemalto.jp2.**
-dontwarn org.bouncycastle.**
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-keep class com.tom_roush.harmony.** { *; }

# kotlinx.serialization (Room dönüştürücülerindeki not blokları, profil)
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class com.okanm.folio.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
