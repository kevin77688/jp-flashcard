# VOICEVOX's native library looks up these classes, fields and methods by name.
-keep class jp.hiroshiba.voicevoxcore.** { *; }

# Readable stack traces in crash logs.
-keepattributes SourceFile,LineNumberTable
