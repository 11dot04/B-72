# Only used when the build is run with -Pminify (release builds are not shrunk by default).
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
# kotlinx.serialization
-keepclassmembers class **$$serializer { *; }
-keepclassmembers class com.b72.keep_canvas.** { *** Companion; }
-keepclasseswithmembers class com.b72.keep_canvas.** { kotlinx.serialization.KSerializer serializer(...); }
# the on-device assistant and sentence encoder reach native code and protobuf by reflection
-keep class com.google.ai.edge.litertlm.** { *; }
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.auto.value.**
-dontwarn javax.annotation.**
# MediaPipe refers to these (profiling, graph templates) but its library does not ship them; the text embedder does not use either
-dontwarn com.google.mediapipe.proto.CalculatorProfileProto$CalculatorProfile
-dontwarn com.google.mediapipe.proto.GraphTemplateProto$CalculatorGraphTemplate
# MediaPipe logs through Flogger, which finds its caller by class name on the stack; renaming it breaks the embedder (silently, as Brain catches it)
-keep class com.google.common.flogger.** { *; }
# ML Kit's model manager and digital ink rely on reflection that R8's full mode breaks
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_digital_ink.** { *; }

# ML Kit entity extraction: it has its own Random that refuses setSeed once it is built, and R8 folds the "built" flag so that it
# refuses while still being built (ExceptionInInitializerError)
-keep class * extends java.util.Random { *; }
-keep class com.google.android.gms.internal.mlkit_entity_extraction.** { *; }
