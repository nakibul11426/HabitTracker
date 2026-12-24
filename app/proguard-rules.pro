# Hilt, Room, Compose and Kotlin serialization ship their own keep rules.

# Glance starts widget buttons by class name.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }

# Glance draws through WorkManager, which creates these by name. Without them the widget stays on its loading spinner.
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class * extends androidx.work.ListenableWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
