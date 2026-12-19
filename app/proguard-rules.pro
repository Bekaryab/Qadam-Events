# --- Google Filament & SceneView 3D GLB Keep Rules ---

-keep class com.google.android.filament.proguard.UsedBy* { *; }
-keep @com.google.android.filament.proguard.UsedBy* class * { *; }
-keepclassmembers class * {
    @com.google.android.filament.proguard.UsedBy* *;
}

-keep class com.google.android.filament.NioUtils { *; }
-keep class com.google.android.filament.** {
    native <methods>;
    *;
}
-keep class com.google.android.filament.gltfio.** { *; }
-keep class com.google.android.filament.utils.** { *; }

-keep class io.github.sceneview.** { *; }
-dontwarn com.google.android.filament.**
-dontwarn io.github.sceneview.**
