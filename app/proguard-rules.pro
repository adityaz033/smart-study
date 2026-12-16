# Keep Firestore POJO models (reflection deserialization via DocumentSnapshot.toObject)
-keepclassmembers class com.example.data.model.** {
    public *;
}
-keep class com.example.data.model.** { *; }

# Keep Navigation Compose @Serializable route types
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.example.ui.navigation.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }

# WebRTC JNI native bindings
-keep class org.webrtc.** { *; }
