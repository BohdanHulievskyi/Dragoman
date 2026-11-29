# Sherpa-ONNX is called through JNI from native code.
-keep class com.k2fsa.sherpa.onnx.** { *; }

# ML Kit uses reflection internally for model loading.
-keep class com.google.mlkit.nl.translate.** { *; }
-keep class com.google.mlkit.nl.languageid.** { *; }
-keep class com.google.mlkit.common.** { *; }
-dontwarn com.google.mlkit.**

# Apache Commons Compress references optional codecs.
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**

-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
