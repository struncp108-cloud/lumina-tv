package cz.vistio.player

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import cz.vistio.domain.OnAir
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Kanál v liště a co na něm právě běží. */
internal data class StripItem(val name: String, val show: OnAir?)

/** Lišta kanálů přes spodek obrazu; vybírá se šipkami vlevo a vpravo. */
internal class ChannelStrip(context: Context, private val onPick: (Int) -> Unit) : HorizontalScrollView(context) {
    private val row = LinearLayout(context)
    private val cards = ArrayList<View>()
    var selected = 0
        private set

    init {
        isFocusable = false
        isHorizontalScrollBarEnabled = false
        setBackgroundColor(Color.parseColor("#E6070A12"))
        row.setPadding(dp(24), dp(16), dp(24), dp(20))
        addView(row)
        visibility = View.GONE
    }

    fun show(items: List<StripItem>, current: Int) {
        row.removeAllViews()
        cards.clear()
        items.forEachIndexed { position, item ->
            val card = card(item)
            card.setOnClickListener { onPick(position) }
            row.addView(card, LinearLayout.LayoutParams(dp(196), dp(108)).apply { marginEnd = dp(12) })
            cards.add(card)
        }
        visibility = View.VISIBLE
        select(current)
    }

    fun move(step: Int) {
        if (cards.isNotEmpty()) select(Math.floorMod(selected + step, cards.size))
    }

    private fun select(position: Int) {
        selected = position
        cards.forEachIndexed { i, card -> card.background = shape(i == position) }
        post {
            cards.getOrNull(position)?.let { smoothScrollTo(it.left - (width - it.width) / 2, 0) }
        }
    }

    private fun card(item: StripItem): View {
        val now = System.currentTimeMillis()
        val show = item.show
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addView(text(item.name, 16f, Color.WHITE).apply { typeface = Typeface.DEFAULT_BOLD })
            val title = show?.title ?: context.getString(R.string.strip_live)
            addView(text(title, 13f, Color.WHITE))
            if (show != null) {
                val format = SimpleDateFormat("H:mm", Locale.ROOT)
                val times = "${format.format(Date(show.start))} – ${format.format(Date(show.end))}"
                addView(text(times, 11f, Color.parseColor("#C5CEDD")))
                val bar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 1000
                    progress = ((now - show.start) * 1000 / maxOf(show.end - show.start, 1)).toInt()
                    progressTintList = ColorStateList.valueOf(Color.parseColor("#2DD4BF"))
                }
                addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)))
            }
        }
    }

    private fun text(value: String, size: Float, color: Int) = TextView(context).apply {
        text = value
        textSize = size
        setTextColor(color)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    private fun shape(focused: Boolean) = GradientDrawable().apply {
        cornerRadius = dp(12).toFloat()
        setColor(Color.parseColor(if (focused) "#12665E" else "#141C2E"))
        if (focused) setStroke(dp(3), Color.parseColor("#2DD4BF"))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
