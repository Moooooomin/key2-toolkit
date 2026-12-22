# Release builds of both apps (signing.gradle).

# Open source: nothing to hide, and "copy problem log" must show real class names and line numbers.
-dontobfuscate
-keepattributes SourceFile,LineNumberTable

# Shizuku starts this class by name in its own process.
-keep class io.github.moooooomin.key2toolkit.touchpad.VirtualMouseService { *; }
