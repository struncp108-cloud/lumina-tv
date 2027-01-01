package cz.vistio.player

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

/** Ukazatel ovládaný šipkami dálkového ovladače. */
internal class CursorView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2DD4BF") }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
    }
    var cursorX = 0f
    var cursorY = 0f

    override fun onDraw(canvas: Canvas) {
        canvas.drawCircle(cursorX, cursorY, 8 * density, fill)
        canvas.drawCircle(cursorX, cursorY, 8 * density, outline)
    }
}
