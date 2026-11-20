package me.laumss.notipal.formula

import me.laumss.notipal.common.App
import me.laumss.notipal.common.Log

   
                                                                                  
                                                           
   
internal object Hershey {
    private const val TAG = "Formula"
    private const val ASSET = "formula/hershey.txt"
                                                 
    const val BASELINE = 9f
                               
    const val CAP_HEIGHT = 21f

                                                               
    class Glyph(val left: Float, val right: Float, val strokes: List<FloatArray>) {
        val inkLeft: Float = strokes.minOfOrNull { s -> (0 until s.size step 2).minOf { s[it] } } ?: left
        val inkRight: Float = strokes.maxOfOrNull { s -> (0 until s.size step 2).maxOf { s[it] } } ?: right
    }

    @Volatile private var glyphs: Map<Int, Glyph>? = null

    fun glyph(codePoint: Int): Glyph? = (glyphs ?: load())[codePoint]

    private fun load(): Map<Int, Glyph> = synchronized(this) {
        glyphs ?: read().also { glyphs = it }
    }

    private fun read(): Map<Int, Glyph> {
        val map = HashMap<Int, Glyph>()
        try {
            App.context.assets.open(ASSET).bufferedReader().useLines { lines ->
                lines.forEach { raw ->
                    val line = raw.trimEnd('\r')
                    if (line.isBlank() || line.startsWith("#")) return@forEach
                    val parts = line.split('\t')
                    if (parts.size < 3) return@forEach
                    val strokes = parts.getOrNull(3).orEmpty().split(';').filter { it.isNotBlank() }.map { stroke ->
                        stroke.trim().split(' ').flatMap { it.split(',') }.map { it.toFloat() }.toFloatArray()
                    }
                    map[parts[0].toInt(16)] = Glyph(parts[1].toFloat(), parts[2].toFloat(), strokes)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "hershey glyphs not read: ${e.message}", e)
        }
        return map
    }

                                     
    private val LATIN = setOf(
        "cmr10", "cmmi10", "cmmib10", "cmbx10", "cmti10", "cmbxti10", "cmss10", "cmssi10", "cmssbx10", "cmtt10",
        "jlmr10", "jlmi10", "jlmbx10", "jlmbi10", "jlmss10", "jlmssi10", "jlmssbx10", "jlmtt10",
    )

       
                                                                                           
                                                                            
       
    private val SYMBOLS: Map<String, Map<Int, Int>> = mapOf(
        "cmmi10" to mapOf(
            33 to 0x03C9, 34 to 0x03B5, 35 to 0x03B8, 36 to 0x03C0, 37 to 0x03C1, 38 to 0x03C3, 39 to 0x03C6, 58 to 0x002E,
            59 to 0x002C, 60 to 0x003C, 61 to 0x002F, 62 to 0x003E, 63 to 0x002A, 64 to 0x2202, 96 to 0x006C,
            111 to 0x03BF, 123 to 0x0069, 124 to 0x006A, 174 to 0x03B1, 175 to 0x03B2, 176 to 0x03B3, 177 to 0x03B4, 178 to 0x03B5,
            179 to 0x03B6, 180 to 0x03B7, 181 to 0x03B8, 182 to 0x03B9, 183 to 0x03BA, 184 to 0x03BB, 185 to 0x03BC, 186 to 0x03BD,
            187 to 0x03BE, 188 to 0x03C0, 189 to 0x03C1, 190 to 0x03C3, 191 to 0x03C4, 192 to 0x03C5, 193 to 0x03C6, 194 to 0x03C7,
            195 to 0x03C8,
        ),
        "cmr10" to mapOf(
            33 to 0x0021, 40 to 0x0028, 41 to 0x0029, 43 to 0x002B, 45 to 0x002D, 58 to 0x003A, 59 to 0x003B, 61 to 0x003D,
            63 to 0x003F, 91 to 0x005B, 93 to 0x005D, 161 to 0x0393, 162 to 0x0394, 163 to 0x0398, 164 to 0x039B, 165 to 0x039E,
            166 to 0x03A0, 167 to 0x03A3, 168 to 0x03A5, 169 to 0x03A6, 170 to 0x03A8, 198 to 0x03A9,
        ),
        "cmsy10" to mapOf(
            33 to 0x2192, 34 to 0x2191, 35 to 0x2193, 36 to 0x2194, 39 to 0x2243, 40 to 0x21D0, 41 to 0x21D2, 44 to 0x21D4,
            47 to 0x221D, 48 to 0x2032, 49 to 0x221E, 50 to 0x2208, 56 to 0x2200, 57 to 0x2203, 58 to 0x00AC, 59 to 0x2205,
            63 to 0x22A5, 64 to 0x2135, 91 to 0x222A, 92 to 0x2229, 94 to 0x2227, 95 to 0x2228, 98 to 0x230A, 99 to 0x230B,
            100 to 0x2308, 101 to 0x2309, 102 to 0x007B, 103 to 0x007D, 104 to 0x27E8, 105 to 0x27E9, 106 to 0x007C, 107 to 0x2016,
            110 to 0x005C, 114 to 0x2207, 161 to 0x2212, 162 to 0x22C5, 163 to 0x00D7, 164 to 0x002A, 165 to 0x00F7, 167 to 0x00B1,
            168 to 0x2213, 177 to 0x2218, 178 to 0x22C5, 180 to 0x2261, 181 to 0x2286, 182 to 0x2287, 183 to 0x2264, 184 to 0x2265,
            187 to 0x223C, 188 to 0x2248, 189 to 0x2282, 190 to 0x2283, 195 to 0x2190,
        ),
        "msam10" to mapOf(
            41 to 0x2234, 54 to 0x2264, 62 to 0x2265, 92 to 0x2220,
        ),
        "msbm10" to mapOf(
            63 to 0x2205,
        ),
    )

    fun unicodeOf(font: String, code: Int): Int? {
        SYMBOLS[font]?.get(code)?.let { return it }
        val letter = code in '0'.code..'9'.code || code in 'A'.code..'Z'.code || code in 'a'.code..'z'.code
        return if (letter && font in LATIN) code else null
    }
}
