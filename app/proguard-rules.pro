# Project-specific R8 / ProGuard rules for release builds.
# Room, Compose, Glance and Play Services ship their own consumer rules.

# osmdroid (map tiles / config use reflection-free APIs, but keep logging classes quiet)
-dontwarn org.osmdroid.**

# Keep line numbers in crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
