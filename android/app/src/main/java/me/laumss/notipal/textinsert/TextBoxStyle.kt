package me.laumss.notipal.textinsert

import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.widget.LinearLayout
import android.widget.TextView
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.WritableMap
import me.laumss.notipal.common.Dirs
import me.laumss.notipal.common.Log
import me.laumss.notipal.common.Strings
import me.laumss.notipal.toolbar.SettingKey
import me.laumss.notipal.toolbar.Settings
import me.laumss.notipal.toolbar.SettingsPanel
import java.io.File
import kotlin.math.roundToInt

   
                                                                   
                                                                  
                                               
   
object TextBoxStyle {
    private const val TAG = "TextBoxStyle"
    val FONT_SIZE = SettingKey("textbox_font_size", 36)
    val FONT_PATH = SettingKey("textbox_font_path", "")
    val SIZES = intArrayOf(24, 28, 32, 36, 40, 48, 56, 64)
    const val FONTS_DIR = "/sdcard/Document/Fonts"

                                                    
    private const val BASE_SIZE = 36
    private const val BASE_LINE_HEIGHT = 42
    private const val BASE_RENDER_PAD = 28

    private var cachedPath = ""
    private var cachedFace: Typeface? = null

    fun fontSize(): Int = Settings.get(FONT_SIZE).coerceIn(SIZES.first(), SIZES.last())

                              
    fun fontPath(): String {
        val path = Settings.get(FONT_PATH)
        return if (path.isNotEmpty() && File(path).isFile) path else ""
    }

    @Synchronized
    fun typeface(): Typeface? {
        val path = fontPath()
        if (path.isEmpty()) return null
        if (path != cachedPath) {
            cachedPath = path
            cachedFace = try {
                Typeface.createFromFile(path)
            } catch (t: Throwable) {
                Log.w(TAG, "font not loaded: $path ${t.message}")
                null
            }
        }
        return cachedFace
    }

                           
    fun paint(): TextPaint = TextPaint().apply {
        isAntiAlias = true
        textSize = fontSize().toFloat()
        typeface = TextBoxStyle.typeface()
    }

    private fun spacing(face: Typeface?, size: Int): Float =
        Paint().apply { typeface = face; textSize = size.toFloat() }.fontSpacing

                                         
    fun lineHeight(): Int {
        val size = fontSize()
        val scaled = BASE_LINE_HEIGHT.toFloat() * size / BASE_SIZE
        val face = typeface() ?: return scaled.roundToInt()
        val normal = spacing(null, size)
        return if (normal > 0f) (scaled * spacing(face, size) / normal).roundToInt() else scaled.roundToInt()
    }

                         
    fun renderPad(): Int = (BASE_RENDER_PAD.toFloat() * fontSize() / BASE_SIZE).roundToInt()

                                                             
    fun toMap(): WritableMap = Arguments.createMap().apply {
        putInt("fontSize", fontSize())
        putString("fontPath", fontPath().let { if (it.isEmpty()) it else Dirs.hostForm(it) })
        putInt("lineHeight", lineHeight())
        putInt("renderPad", renderPad())
    }

                                   
    private fun fonts(): List<File> =
        File(FONTS_DIR).listFiles { f -> f.isFile && (f.name.endsWith(".ttf", true) || f.name.endsWith(".otf", true)) }
            ?.sortedBy { it.name.lowercase() } ?: emptyList()

                                                                              
    fun install() {
        Settings.registerSection("config_sec_textbox") { page -> buildSection(page) }
    }

    private fun buildSection(page: LinearLayout) {
        val sizeValue = SettingsPanel.valueText()
        fun refreshSize() { sizeValue.text = fontSize().toString() }
        val sizeBtn: TextView = SettingsPanel.smallButton(Strings.get("config_textbox_change")) {
            val at = SIZES.indexOf(fontSize())
            Settings.set(FONT_SIZE, SIZES[(at + 1) % SIZES.size])
            refreshSize()
        }
        refreshSize()
        page.addView(SettingsPanel.settingRow(Strings.get("config_textbox_size"), sizeValue, sizeBtn))

        val fontValue = SettingsPanel.valueText()
        fun refreshFont() {
            val path = fontPath()
            fontValue.text = if (path.isEmpty()) Strings.get("config_textbox_font_default") else File(path).name
        }
        val fontBtn: TextView = SettingsPanel.smallButton(Strings.get("config_textbox_change")) {
            val all = fonts()
            if (all.isEmpty()) {
                Settings.set(FONT_PATH, "")
                fontValue.text = Strings.get("config_textbox_font_none", FONTS_DIR)
                return@smallButton
            }
                                          
            val at = all.indexOfFirst { it.absolutePath == fontPath() }
            Settings.set(FONT_PATH, if (at + 1 < all.size) all[at + 1].absolutePath else "")
            refreshFont()
        }
        refreshFont()
        page.addView(SettingsPanel.settingRow(Strings.get("config_textbox_font"), fontValue, fontBtn))
    }
}
