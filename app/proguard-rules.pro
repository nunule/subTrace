# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Keep BillingCycle enum constants/methods because enum names are persisted in Room,
# SharedPreferences JSON feeds, and Excel exports, and resolved via BillingCycle.valueOf().
-keep enum com.example.data.model.BillingCycle { *; }

# Keep SubscriptionViewModel's Application constructor invoked via reflection by
# AndroidViewModelFactory / Compose viewModel().
-keepclassmembers class com.example.ui.viewmodel.SubscriptionViewModel {
    public <init>(android.app.Application);
}

# Keep Room database class and its KSP-generated implementation instantiated via reflection.
-keep class com.example.data.local.AppDatabase
-keep class com.example.data.local.AppDatabase_Impl {
    <init>();
}
