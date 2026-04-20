package com.manit.indoor.rfmapper.utils

import android.content.Context
import android.widget.Toast
import com.google.gson.Gson
import com.manit.indoor.rfmapper.data.RoomMap
import java.io.File

object JsonExporter {

    fun export(context: Context, roomMap: RoomMap) {
        try {
            val gson = Gson()
            val json = gson.toJson(roomMap)

            val file = File(
                context.getExternalFilesDir(null),
                "heatmap_${System.currentTimeMillis()}.json"
            )

            file.writeText(json)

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
}