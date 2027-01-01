package cz.vistio.player

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import cz.vistio.domain.OnAir
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Úvodní obrazovka kanálu: drží se, dokud přehrávač nevyplní obrazovku. */
internal class LoadingView(context: Context) : LinearLayout(context) {
    private val badge = text(13f, Color.WHITE).apply {
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(12), dp(4), dp(12), dp(4))
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#E5213D"))
            cornerRadius = dp(6).toFloat()
        }
    }
    private val name = text(46f, Color.WHITE).apply { typeface = Typeface.DEFAULT_BOLD }
    private val title = text(20f, Color.WHITE)
    private val times = text(14f, Color.parseColor("#C5CEDD"))
    private val spinner = ProgressBar(context).apply {
        indeterminateTintList = ColorStateList.valueOf(Color.parseColor("#2DD4BF"))
    }
    private val status = text(15f, Color.parseColor("#9AA6B8"))
    private var leaving = false

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(40), dp(24), dp(40), dp(24))
        add(badge, 0)
        add(name, 14)
        add(title, 6)
        add(times, 4)
        add(spinner, 26)
        add(status, 14)
    }

    fun show(channel: String, live: Boolean, current: OnAir?, color: Int) {
        animate().cancel()
        leaving = false
        alpha = 1f
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(color, Color.parseColor("#070A12"), Color.parseColor("#070A12")))
        badge.visibility = if (live) View.VISIBLE else View.GONE
        badge.setText(R.string.badge_live)
        name.text = channel
        title.text = current?.title.orEmpty()
        title.visibility = if (current == null) View.GONE else View.VISIBLE
        val format = SimpleDateFormat("H:mm", Locale.ROOT)
        times.text = current?.let { "${format.format(Date(it.start))} – ${format.format(Date(it.end))}" }.orEmpty()
        times.visibility = title.visibility
        spinner.visibility = View.VISIBLE
        status.setText(R.string.loading_player)
        visibility = View.VISIBLE
    }

    /** Plynulé zmizení. */
    fun dismiss() {
        if (leaving || visibility != View.VISIBLE) return
        leaving = true
        animate().alpha(0f).setDuration(220).withEndAction {
            visibility = View.GONE
            leaving = false
        }
    }

    private fun add(view: View, top: Int) = addView(
        view,
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(top) },
    )

    private fun text(size: Float, color: Int) = TextView(context).apply {
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
