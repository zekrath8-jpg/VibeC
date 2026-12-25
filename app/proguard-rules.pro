# junrar uses reflection-free Java APIs, but keep the public model classes intact.
-keep class com.github.junrar.** { *; }
-dontwarn org.slf4j.**
-dontwarn com.github.junrar.**
