package me.laumss.notipal.formula

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactMethod
import me.laumss.notipal.BuildConfig
import me.laumss.notipal.common.Dirs
import me.laumss.notipal.common.FeatureModule
import me.laumss.notipal.common.Log
import me.laumss.notipal.common.PluginIdentity
import me.laumss.notipal.common.Strings
import me.laumss.notipal.toolbar.Settings
import me.laumss.notipal.toolbar.SettingsPanel
import me.laumss.notipal.ui_common.Style
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

   
                                                                          
                                                                                                        
                         
   
object FormulaBlocks {
       
                                                                         
                                                                                                   
                        
       
    val worker: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread({
            PluginIdentity.claim()
            r.run()
        }, "Formula").apply { isDaemon = true }
    }

                                                                           
    fun build(text: String, sizePx: Float): String? {
        if (!FormulaScan.hasMath(text) || !FormulaRender.ready()) return null
        val out = JSONArray()
        var inked = 0
        for (segment in FormulaScan.segments(text)) {
            if (!segment.math) {
                out.put(JSONObject().put("type", "text").put("text", segment.text))
                continue
            }
            val ink = FormulaInk.ink(segment.text, segment.display, sizePx)
            if (ink != null) inked++
            out.put(
                JSONObject().put("type", "math").put("tex", segment.text).put("display", segment.display)
                    .put("approx", TexApprox.approx(segment.text)).put("source", text.substring(segment.start, segment.end))
                    .put("ink", if (ink == null) JSONObject.NULL else FormulaInk.toJson(ink)),
            )
        }
        Log.i("Formula", "blocks=${out.length()} inked=$inked textLen=${text.length} size=$sizePx")
        return if (inked > 0) out.toString() else null
    }
}

                                              
internal object StrokesImage {
    private const val TAG = "Formula"
                                           
    private const val MAX_EDGE = 512
    private const val MAX_EDGE_MULTI = 1024
    private const val MARGIN = 8
    private const val LINE_PX = 2f

                                                                                 
    fun render(strokesJson: String, multiLine: Boolean): String? {
        val strokes = JSONArray(strokesJson)
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        val lines = ArrayList<FloatArray>()
        for (i in 0 until strokes.length()) {
            val a = strokes.optJSONArray(i) ?: continue
            if (a.length() < 4) continue
            val points = FloatArray(a.length() / 2 * 2) { a.optDouble(it, 0.0).toFloat() }
            for (j in points.indices step 2) {
                minX = min(minX, points[j]); maxX = max(maxX, points[j])
                minY = min(minY, points[j + 1]); maxY = max(maxY, points[j + 1])
            }
            lines += points
        }
        if (lines.isEmpty()) return null
        val spanX = max(1f, maxX - minX)
        val spanY = max(1f, maxY - minY)
        val cap = (if (multiLine) MAX_EDGE_MULTI else MAX_EDGE) - 2 * MARGIN
        val scale = min(1f, cap / max(spanX, spanY))
        val w = ceil(spanX * scale).toInt() + 2 * MARGIN
        val h = ceil(spanY * scale).toInt() + 2 * MARGIN
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Style.paper)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Style.ink
            style = Paint.Style.STROKE
            strokeWidth = LINE_PX
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (points in lines) {
            val path = Path()
            for (j in points.indices step 2) {
                val x = MARGIN + (points[j] - minX) * scale
                val y = MARGIN + (points[j + 1] - minY) * scale
                if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, paint)
        }
        val dir = Dirs.aiCapture
        if (!dir.exists() && !dir.mkdirs()) Log.w(TAG, "ai-capture dir not created: $dir")
        val file = File(dir, "${System.currentTimeMillis()}.png")
        try {
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bitmap.recycle()
        }
        Log.i(TAG, "strokes image ${w}x$h strokes=${lines.size} scale=$scale multi=$multiLine")
        return file.absolutePath
    }
}

                                                                                           
class FormulaModule(ctx: ReactApplicationContext) : FeatureModule(ctx, "NotipalFormula") {

                                         
    @ReactMethod
    fun ink(tex: String, display: Boolean, sizePx: Double, promise: Promise) {
        FormulaBlocks.worker.execute {
            promise.run { FormulaInk.ink(tex, display, sizePx.toFloat())?.let { FormulaInk.toJson(it).toString() } }
        }
    }

                                       
    @ReactMethod
    fun strokesImage(strokesJson: String, multiLine: Boolean, promise: Promise) {
        FormulaBlocks.worker.execute { promise.run { StrokesImage.render(strokesJson, multiLine) } }
    }

                            
    @ReactMethod
    fun selfTestFormulas(promise: Promise) = promise.run {
        Arguments.createArray().apply { SELF_TEST.forEach { pushString(it) } }
    }

                                                   
    fun requestSelfTest() = emit("formula:selfTest", Arguments.createMap())

    override fun initialize() {
        super.initialize()
        current = this
                                                  
        if (BuildConfig.DEV_BUILD) {
            Settings.registerSection("config_sec_formula_dev") { page ->
                val hint = SettingsPanel.valueText().apply { text = Strings.get("config_formula_selftest_hint") }
                val run = SettingsPanel.smallButton(Strings.get("config_formula_selftest_run")) { current?.requestSelfTest() }
                page.addView(SettingsPanel.settingRow(Strings.get("config_formula_selftest"), hint, run))
            }
        }
    }

    override fun invalidate() {
        if (current === this) current = null
        super.invalidate()
    }

    companion object {
        @Volatile var current: FormulaModule? = null
            private set

                                                             
        private val SELF_TEST = listOf(
            "x^2+y^2=r^2", "a^2-b^2=(a+b)(a-b)", "x=\\frac{-b\\pm\\sqrt{b^2-4ac}}{2a}", "\\frac{1}{2}mv^2", "E=mc^2",
            "F=ma", "\\sin^2\\alpha+\\cos^2\\alpha=1", "\\tan\\theta=\\frac{\\sin\\theta}{\\cos\\theta}", "a_n=a_1+(n-1)d",
            "S_n=\\frac{n(a_1+a_n)}{2}", "a_n=a_1q^{n-1}", "\\sum_{i=1}^{n}i=\\frac{n(n+1)}{2}", "\\lim_{x\\to0}\\frac{\\sin x}{x}=1",
            "f'(x)=2x", "\\int_0^1x^2\\,dx=\\frac{1}{3}", "\\log_ab=\\frac{\\ln b}{\\ln a}", "e^{i\\pi}+1=0", "\\sqrt{2}", "\\sqrt[3]{x}",
            "|x|\\geq0", "x\\in\\mathbb{R}", "A\\cup B", "A\\cap B=\\varnothing", "\\vec{a}\\cdot\\vec{b}=|\\vec{a}||\\vec{b}|\\cos\\theta",
            "\\overrightarrow{AB}", "y=kx+b", "\\frac{x^2}{a^2}+\\frac{y^2}{b^2}=1", "C_n^k=\\frac{n!}{k!(n-k)!}", "P(A)=\\frac{m}{n}",
            "\\Delta=b^2-4ac", "v=v_0+at", "s=v_0t+\\frac{1}{2}at^2", "F=G\\frac{Mm}{r^2}", "U=IR", "P=UI", "\\lambda=\\frac{v}{f}",
            "T=2\\pi\\sqrt{\\frac{l}{g}}", "\\begin{pmatrix}a&b\\\\c&d\\end{pmatrix}", "f(x)=\\begin{cases}x,&x\\geq0\\\\-x,&x<0\\end{cases}",
            "\\alpha\\beta\\gamma\\delta\\theta\\lambda\\mu\\pi\\omega", "0123456789", "a\\leq b\\neq c\\approx d",
        )
    }
}
