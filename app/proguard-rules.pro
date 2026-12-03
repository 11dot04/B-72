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
