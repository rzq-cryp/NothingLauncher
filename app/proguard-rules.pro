# Keep NothingLauncher classes & reflection targets
-keep class com.nothing.launcher.service.LockAccessibilityService { *; }
-dontwarn android.app.StatusBarManager

# Optimize Compose aggressively
-dontwarn androidx.compose.**
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
