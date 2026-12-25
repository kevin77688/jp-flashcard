package com.kevin77688.jpflashcard.data

import android.content.Context
import java.util.zip.ZipFile

/**
 * Identifies the contents of files packed in the APK by their checksum and size. Unlike the install
 * time it stays the same across updates that did not touch them, so unpacked copies can be kept.
 */
internal fun apkFilesStamp(context: Context, entries: List<String>): String =
    ZipFile(context.applicationInfo.sourceDir).use { apk ->
        entries.joinToString("\n") { name ->
            val entry = apk.getEntry(name)
            if (entry == null) "$name -" else "$name ${entry.crc} ${entry.size}"
        }
    }
