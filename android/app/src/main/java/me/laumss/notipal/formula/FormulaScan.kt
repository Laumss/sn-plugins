package me.laumss.notipal.formula

   
                                                                             
                                                                            
  
                                                                    
                                      
   
object FormulaScan {

                                                                               
    data class Segment(val math: Boolean, val display: Boolean, val text: String, val start: Int, val end: Int)

                                                  
    private val ENVS = setOf(
        "equation", "align", "aligned", "alignat", "alignedat", "flalign", "gather", "gathered", "cases", "matrix",
        "pmatrix", "bmatrix", "vmatrix", "Bmatrix", "Vmatrix", "smallmatrix", "array", "split", "multline", "eqnarray",
    )
    private const val BEGIN = "\\begin{"
                                            
    private const val TRAILING = ".,;:，。；：、"
    private const val MAX_BLOCK_LINES = 80

    private class Found(val display: Boolean, val tex: String, val end: Int)

    fun hasMath(text: String): Boolean =
        (text.indexOf('$') >= 0 || text.indexOf('\\') >= 0) && segments(text).any { it.math }

                                   
    fun segments(text: String): List<Segment> {
        val out = ArrayList<Segment>()
        var plain = 0
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '`') {
                val close = text.indexOf('`', i + 1)
                i = if (close < 0) i + 1 else close + 1
                continue
            }
            if (c == '\\' && text.getOrNull(i + 1) == '$') { i += 2; continue }
            val found = if (c == '$' || c == '\\') mathAt(text, i) else null
            if (found == null) { i++; continue }
            if (i > plain) out += Segment(false, false, text.substring(plain, i), plain, i)
            out += Segment(true, found.display, found.tex, i, found.end)
            i = found.end
            plain = i
        }
        if (plain < text.length) out += Segment(false, false, text.substring(plain), plain, text.length)
        return out
    }

                                         
    private fun mathAt(text: String, i: Int): Found? {
        if (text.startsWith("$$", i)) {
            val close = text.indexOf("$$", i + 2)
            if (close < 0) return null
            val tex = text.substring(i + 2, close).trim()
            return if (tex.isEmpty()) null else Found(true, tex, close + 2)
        }
        if (text[i] == '$') return inlineDollar(text, i)
        if (text.startsWith("\\[", i)) return delimited(text, i, "\\]", display = true)
        if (text.startsWith("\\(", i)) return delimited(text, i, "\\)", display = false)
        if (text.startsWith(BEGIN, i)) return environment(text, i)
        return null
    }

    private fun delimited(text: String, i: Int, close: String, display: Boolean): Found? {
        val end = text.indexOf(close, i + 2)
        if (end < 0) return null
        val tex = text.substring(i + 2, end).trim()
        return if (tex.isEmpty()) null else Found(display, tex, end + close.length)
    }

    private fun inlineDollar(text: String, i: Int): Found? {
        val first = text.getOrNull(i + 1) ?: return null
        if (first.isWhitespace() || first == '$') return null
        var j = i + 1
        while (j < text.length) {
            val c = text[j]
            if (c == '\\') { j += 2; continue }
            if (c == '\n' && text.getOrNull(j + 1) == '\n') return null
            if (c == '$') {
                val closes = !text[j - 1].isWhitespace() && text.getOrNull(j + 1)?.isDigit() != true
                if (closes) return Found(false, text.substring(i + 1, j), j + 1)
                return null
            }
            j++
        }
        return null
    }

    private fun environment(text: String, i: Int): Found? {
        val nameEnd = text.indexOf('}', i + BEGIN.length)
        if (nameEnd < 0) return null
        val name = text.substring(i + BEGIN.length, nameEnd)
        val bare = name.removeSuffix("*")
        if (bare !in ENVS) return null
        val closer = "\\end{$name}"
        val close = text.indexOf(closer, nameEnd)
        if (close < 0) return null
        val end = close + closer.length
        val tex = if (bare == "equation") text.substring(nameEnd + 1, close).trim() else text.substring(i, end)
        return if (tex.isEmpty()) null else Found(true, tex, end)
    }

       
                                                                          
                                                                
       
    fun blockMath(first: Int, count: Int, line: (Int) -> String): Pair<String, Int>? {
        val head = line(first).trim()
        if (!(head.startsWith("$$") || head.startsWith("\\[") || head.startsWith(BEGIN))) return null
        if (head.startsWith(BEGIN)) {
            val name = head.substring(BEGIN.length).substringBefore('}').removeSuffix("*")
            if (name !in ENVS) return null
        }
        val joined = StringBuilder(head)
        var last = first
        while (true) {
            val found = mathAt(joined.toString(), 0)
            if (found != null) {
                if (!found.display) return null
                val rest = joined.substring(found.end).trim()
                return if (rest.all { it in TRAILING }) found.tex to last else null
            }
            last++
            if (last >= count || last - first > MAX_BLOCK_LINES) return null
            val next = line(last)
            if (next.isBlank()) return null
            joined.append('\n').append(next.trim())
        }
    }
}
