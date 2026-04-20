package com.manit.indoor.rfmapper.utils

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.google.gson.Gson
import com.manit.indoor.rfmapper.data.RoomMap
import java.io.File

object JsonExporter {

    fun export(context: Context, roomMap: RoomMap) {
        try {
            val file = exportToFile(context, roomMap)

            Toast.makeText(
                context,
                "Saved: ${file.absolutePath}",
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportToFile(context: Context, roomMap: RoomMap): File {
        val gson = Gson()
        val json = gson.toJson(roomMap)
        val safeRoomName = roomMap.roomName.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(
            context.getExternalFilesDir(null),
            "rfmap_${safeRoomName}_${System.currentTimeMillis()}.json"
        )

        file.writeText(json)
        return file
    }

    fun share(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Send RF map JSON"))
    }
}
