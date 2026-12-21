package com.example.mtg.scanner

import android.graphics.BitmapFactory
import android.graphics.RectF
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class LandPackLines {

    @Test
    fun readLines() {
        val pictures = File("/data/local/tmp/lands/en").listFiles().orEmpty()
        assumeTrue("No pictures pushed", pictures.isNotEmpty())
        val reader = CardReader()
        val out = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "lands.jsonl")
        out.bufferedWriter().use { writer ->
            for (file in pictures) {
                val picture = BitmapFactory.decodeFile(file.path) ?: continue
                val lines = JSONArray()
                for (line in reader.lines(picture, RectF(0f, 0f, picture.width.toFloat(), picture.height.toFloat()))) {
                    lines.put(JSONArray(listOf(line.text, line.x, line.y)))
                }
                writer.appendLine(JSONObject().put("id", file.nameWithoutExtension).put("lines", lines).toString())
                picture.recycle()
            }
        }
        reader.close()
    }
}
