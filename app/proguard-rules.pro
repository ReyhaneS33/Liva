# Keep entrypoints & broadcast receivers intact if minification is enabled
-keep public class com.liva.app.LivaApplication
-keep public class com.liva.app.ui.** { *; }
-keep public class com.liva.app.notification.** { *; }
-keep public class com.liva.app.provider.** { *; }
