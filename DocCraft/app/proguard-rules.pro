# Keep DocCraft models & enums used via valueOf()
-keep class com.acrofree.pdfstudio.model.** { *; }

# PDFBox-Android, FontBox & Encryption (BouncyCastle / SpongyCastle)
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-keep class com.tom_roush.harmony.** { *; }
-dontwarn com.tom_roush.**
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**
-keep class org.spongycastle.** { *; }
-dontwarn org.spongycastle.**

# Standalone Offline ML Kit (Text Recognition & Barcode Scanning)
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# AndroidX Biometric
-dontwarn androidx.biometric.**
