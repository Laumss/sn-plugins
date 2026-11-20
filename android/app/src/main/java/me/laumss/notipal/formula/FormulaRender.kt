package me.laumss.notipal.formula

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.ReplacementSpan
import android.util.LruCache
import android.view.View
import me.laumss.notipal.common.App
import me.laumss.notipal.common.Log
import me.laumss.notipal.ui_common.Style
import org.scilab.forge.jlatexmath.TeXConstants
import org.scilab.forge.jlatexmath.TeXFormula
import org.scilab.forge.jlatexmath.TeXIcon
import ru.noties.jlatexmath.JLatexMathAndroid
import ru.noties.jlatexmath.JLatexMathSplitter
import ru.noties.jlatexmath.awt.AndroidGraphics2D
import kotlin.math.ceil
import kotlin.math.min
import ru.noties.jlatexmath.awt.Color as AwtColor

   
                                                                                
                                                                  
   
object FormulaRender {
    private const val TAG = "Formula"
    private const val CACHE_SIZE = 200
                                     
    private const val MIN_BLOCK_SCALE = 0.6f
    private const val UNKNOWN = 0
    private const val OK = 1
    private const val FAILED = -1

    private val lock = Any()
    @Volatile private var state = UNKNOWN
    @Volatile private var warming = false
    private val failedIcon = Any()
    private val cache = LruCache<String, Any>(CACHE_SIZE)
    private val g2 = AndroidGraphics2D()

                                                               
    fun ready(): Boolean {
        if (state == UNKNOWN) init()
        return state == OK
    }

    fun warmUp() {
        if (state != UNKNOWN || warming) return
        warming = true
        Thread({ ready() }, "FormulaWarmUp").apply { isDaemon = true }.start()
    }

    private fun init() = synchronized(lock) {
        if (state != UNKNOWN) return@synchronized
        val started = System.currentTimeMillis()
        state = try {
                                                                                        
            JLatexMathAndroid.init(object : ContextWrapper(App.context) {
                override fun getApplicationContext(): Context = this
            })
            build("x^2", true, 20f)
            Log.i(TAG, "Formula init ok ms=${System.currentTimeMillis() - started}")
            OK
        } catch (t: Throwable) {
            Log.e(TAG, "Formula init failed: ${t.message}", t)
            FAILED
        }
    }

    private fun build(tex: String, display: Boolean, sizePx: Float): TeXIcon =
        TeXFormula(tex).TeXIconBuilder()
            .setStyle(if (display) TeXConstants.STYLE_DISPLAY else TeXConstants.STYLE_TEXT)
            .setSize(sizePx)
            .build()

                                                              
    fun icon(tex: String, display: Boolean, sizePx: Float): TeXIcon? {
        if (!ready()) return null
        val key = "${if (display) 'D' else 'T'}${sizePx.toInt()}:$tex"
        cache.get(key)?.let { return it as? TeXIcon }
        val icon = newIcon(tex, display, sizePx)
        cache.put(key, icon ?: failedIcon)
        return icon
    }

                                          
    fun newIcon(tex: String, display: Boolean, sizePx: Float): TeXIcon? {
        if (!ready()) return null
        return synchronized(lock) {
            try {
                build(tex, display, sizePx)
            } catch (t: Throwable) {
                Log.i(TAG, "formula not laid out: ${t.message} tex=${tex.take(80)}")
                null
            }
        }
    }

                                    
    fun draw(icon: TeXIcon, canvas: Canvas, color: Int) = synchronized(lock) {
        try {
            icon.setForeground(AwtColor(color))
            g2.setCanvas(canvas)
            icon.paintIcon(null, g2, 0, 0)
        } catch (t: Throwable) {
            Log.w(TAG, "formula draw failed: ${t.message}", t)
        }
    }

                                                                   
    private fun split(tex: String, maxWidthPx: Float, sizePx: Float, color: Int): List<TeXIcon>? = synchronized(lock) {
        try {
            JLatexMathSplitter.split(tex, maxWidthPx, sizePx, color).map { it.icon() }.takeIf { it.size > 1 }
        } catch (t: Throwable) {
            Log.i(TAG, "formula split failed: ${t.message}")
            null
        }
    }

                                                       
    fun inlineSpan(tex: String, display: Boolean, sizePx: Float, color: Int): InlineSpan? {
        val icon = icon(tex, display, sizePx) ?: return null
        return InlineSpan(icon, color)
    }

                                            
    fun blockView(ctx: Context, tex: String, sizePx: Float, color: Int): View? {
        val icon = icon(tex, true, sizePx) ?: return null
        return BlockView(ctx, tex, sizePx, color, icon)
    }

    class InlineSpan internal constructor(private val icon: TeXIcon, private val color: Int) : ReplacementSpan() {
        private val pad = Style.rawDp(1)
        private var scale = 1f
        private val width: Int get() = ceil(icon.iconWidth * scale).toInt()
        private val above: Int get() = ceil(icon.iconHeight * icon.baseLine * scale).toInt()
        private val below: Int get() = ceil(icon.iconHeight * (1f - icon.baseLine) * scale).toInt()

                                                                
        fun fit(maxWidthPx: Int): Boolean {
            val room = maxWidthPx - 2 * pad
            val next = if (room > 0 && icon.iconWidth > room) room.toFloat() / icon.iconWidth else 1f
            if (next == scale) return false
            scale = next
            return true
        }

        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            if (fm != null) {
                                 
                if (-above < fm.ascent) fm.ascent = -above
                if (-above < fm.top) fm.top = -above
                if (below > fm.descent) fm.descent = below
                if (below > fm.bottom) fm.bottom = below
            }
            return width + 2 * pad
        }

        override fun draw(canvas: Canvas, text: CharSequence?, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) {
            val save = canvas.save()
            canvas.translate(x + pad, (y - above).toFloat())
            canvas.scale(scale, scale)
            FormulaRender.draw(icon, canvas, color)
            canvas.restoreToCount(save)
        }
    }

    private class BlockView(
        ctx: Context,
        private val tex: String,
        private val sizePx: Float,
        private val color: Int,
        private val icon: TeXIcon,
    ) : View(ctx) {
        private val padV = Style.rawDp(6)
        private val gap = Style.rawDp(4)
        private var parts: List<TeXIcon> = listOf(icon)
        private var laidOutFor = -1

        private fun scaleOf(part: TeXIcon, avail: Int): Float =
            if (avail > 0 && part.iconWidth > avail) avail.toFloat() / part.iconWidth else 1f

        private fun layoutFor(avail: Int) {
            if (avail == laidOutFor) return
            laidOutFor = avail
            parts = listOf(icon)
            if (avail <= 0 || icon.iconWidth <= avail || avail.toFloat() / icon.iconWidth >= MIN_BLOCK_SCALE) return
            split(tex, avail.toFloat(), sizePx, color)?.let { parts = it }
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val bounded = MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED
            val avail = if (bounded) MeasureSpec.getSize(widthMeasureSpec) else 0
            layoutFor(avail)
            var height = 2 * padV + gap * (parts.size - 1)
            var widest = 0
            for (part in parts) {
                val s = scaleOf(part, avail)
                height += ceil(part.iconHeight * s).toInt()
                widest = maxOf(widest, ceil(part.iconWidth * s).toInt())
            }
            setMeasuredDimension(if (bounded) avail else widest, height)
        }

        override fun onDraw(canvas: Canvas) {
            var y = padV.toFloat()
            for (part in parts) {
                val s = min(1f, scaleOf(part, width))
                val w = part.iconWidth * s
                val save = canvas.save()
                canvas.translate(((width - w) / 2f).coerceAtLeast(0f), y)
                canvas.scale(s, s)
                FormulaRender.draw(part, canvas, color)
                canvas.restoreToCount(save)
                y += part.iconHeight * s + gap
            }
        }
    }
}
