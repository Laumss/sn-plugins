package me.laumss.notipal.formula

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import me.laumss.notipal.common.Log
import me.laumss.notipal.ui_common.Style
import org.json.JSONArray
import org.json.JSONObject
import org.scilab.forge.jlatexmath.FontInfo
import ru.noties.jlatexmath.awt.Font
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

                                                              
class Ink(val width: Float, val height: Float, val baseline: Float, val penPx: Float, val strokes: List<FloatArray>)

   
                                                           
                                                                             
                                     
   
object FormulaInk {
    private const val TAG = "Formula"
                                          
    private const val PEN_PER_EM = 6f / 144f
                                                                 
    private const val CAP_HEIGHT_EM = 0.683f
                                                      
    private const val MAX_INK_IN_ADVANCE = 0.95f
    private const val ARC_SEGMENTS = 16

    private val lock = Any()

                                                       
    fun ink(tex: String, display: Boolean, sizePx: Float): Ink? = synchronized(lock) {
        val icon = FormulaRender.newIcon(tex, display, sizePx) ?: return@synchronized null
        try {
            val recorder = Recorder()
            FormulaRender.draw(icon, recorder, Style.ink)
            val strokes = ArrayList<FloatArray>()
            for (item in recorder.items) {
                when (item) {
                    is Item.Lines -> strokes += item.points
                    is Item.Glyph -> glyphStrokes(item, strokes)
                }
            }
            recorder.release()
            val height = icon.iconHeight.toFloat()
            Ink(icon.iconWidth.toFloat(), height, height * icon.baseLine, sizePx * PEN_PER_EM, strokes.filter { it.size >= 4 })
        } catch (t: Throwable) {
            Log.w(TAG, "formula ink failed: ${t.message} tex=${tex.take(80)}", t)
            null
        }
    }

    fun toJson(ink: Ink): JSONObject {
        val strokes = JSONArray()
        for (s in ink.strokes) {
            val points = JSONArray()
            for (v in s) points.put(round1(v))
            strokes.put(points)
        }
        return JSONObject().put("w", round1(ink.width)).put("h", round1(ink.height)).put("base", round1(ink.baseline))
            .put("pen", round1(ink.penPx)).put("strokes", strokes)
    }

    private fun round1(v: Float): Double = (v * 10).roundToInt() / 10.0

                   

    private sealed class Item {
                                                         
        class Glyph(val matrix: Matrix, val typeface: Typeface?, val textSize: Float, val char: Char, val x: Float, val y: Float) : Item()
                                        
        class Lines(val points: FloatArray) : Item()
    }

                                                                  
    private class Recorder private constructor(private val bitmap: Bitmap) : Canvas(bitmap) {
        constructor() : this(Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8))

        val items = ArrayList<Item>()
        private val one = CharArray(1)

        fun release() = bitmap.recycle()

        @Suppress("DEPRECATION")
        private fun current(): Matrix = Matrix().also { getMatrix(it) }

        private fun lines(vararg local: Float) {
            val points = local.copyOf()
            current().mapPoints(points)
            items += Item.Lines(points)
        }

        override fun drawText(text: CharArray, index: Int, count: Int, x: Float, y: Float, paint: Paint) {
            val matrix = current()
            var advance = 0f
            for (i in index until index + count) {
                items += Item.Glyph(matrix, paint.typeface, paint.textSize, text[i], x + advance, y)
                one[0] = text[i]
                advance += paint.measureText(one, 0, 1)
            }
        }

        override fun drawRect(left: Float, top: Float, right: Float, bottom: Float, paint: Paint) {
            if (paint.style == Paint.Style.STROKE) {
                lines(left, top, right, top, right, bottom, left, bottom, left, top)
                return
            }
                                               
            if (right - left >= bottom - top) lines(left, (top + bottom) / 2, right, (top + bottom) / 2)
            else lines((left + right) / 2, top, (left + right) / 2, bottom)
        }

        override fun drawRect(rect: RectF, paint: Paint) = drawRect(rect.left, rect.top, rect.right, rect.bottom, paint)

        override fun drawLine(startX: Float, startY: Float, stopX: Float, stopY: Float, paint: Paint) = lines(startX, startY, stopX, stopY)

        override fun drawArc(oval: RectF, startAngle: Float, sweepAngle: Float, useCenter: Boolean, paint: Paint) {
            val points = FloatArray((ARC_SEGMENTS + 1) * 2)
            for (i in 0..ARC_SEGMENTS) {
                val a = (startAngle + sweepAngle * i / ARC_SEGMENTS) * PI / 180.0
                points[i * 2] = oval.centerX() + (oval.width() / 2 * cos(a)).toFloat()
                points[i * 2 + 1] = oval.centerY() + (oval.height() / 2 * sin(a)).toFloat()
            }
            lines(*points)
        }

        override fun drawRoundRect(rect: RectF, rx: Float, ry: Float, paint: Paint) =
            lines(rect.left, rect.top, rect.right, rect.top, rect.right, rect.bottom, rect.left, rect.bottom, rect.left, rect.top)
    }

                   

    private val measure = Paint()
    private val one = CharArray(1)

    private fun glyphStrokes(item: Item.Glyph, out: MutableList<FloatArray>) {
        if (item.char.isWhitespace()) return
        val font = FontNames.of(item.typeface)
        val hershey = font?.let { Hershey.unicodeOf(it, item.char.code) }?.let { Hershey.glyph(it) }
        val local = if (hershey != null && hershey.strokes.isNotEmpty()) hersheyStrokes(item, hershey) else centerlineStrokes(item)
        for (stroke in local) {
            item.matrix.mapPoints(stroke)
            out += stroke
        }
    }

                                                            
    private fun hersheyStrokes(item: Item.Glyph, glyph: Hershey.Glyph): List<FloatArray> {
        measure.typeface = item.typeface
        measure.textSize = item.textSize
        one[0] = item.char
        val advance = measure.measureText(one, 0, 1)
        val scale = item.textSize * CAP_HEIGHT_EM / Hershey.CAP_HEIGHT
        val inkWidth = (glyph.inkRight - glyph.inkLeft) * scale
        val squeeze = if (advance > 0 && inkWidth > advance * MAX_INK_IN_ADVANCE) advance * MAX_INK_IN_ADVANCE / inkWidth else 1f
        val left = item.x + (advance - inkWidth * squeeze) / 2
        return glyph.strokes.map { s ->
            FloatArray(s.size) { i ->
                if (i % 2 == 0) left + (s[i] - glyph.inkLeft) * scale * squeeze
                else item.y + (s[i] - Hershey.BASELINE) * scale
            }
        }
    }

    private fun centerlineStrokes(item: Item.Glyph): List<FloatArray> =
        Centerline.of(item.typeface, item.char).map { s ->
            FloatArray(s.size) { i -> (if (i % 2 == 0) item.x else item.y) + s[i] * item.textSize }
        }

       
                                                                            
                            
       
    private object FontNames {
        private val names = HashMap<Typeface, String>()
        private var failed = false

        fun of(typeface: Typeface?): String? {
            if (typeface == null) return null
            names[typeface]?.let { return it }
            if (!failed) refresh()
            return names[typeface]
        }

        private fun refresh() {
            try {
                val cls = FontInfo::class.java
                val all = cls.getDeclaredField("fonts").apply { isAccessible = true }.get(null) as? Map<*, *> ?: return
                val fontField = cls.getDeclaredField("font").apply { isAccessible = true }
                val nameField = cls.getDeclaredField("fontName").apply { isAccessible = true }
                for (info in all.values) {
                    val font = fontField.get(info) as? Font ?: continue
                    val name = nameField.get(info) as? String ?: continue
                    names[font.typeface()] = name.removePrefix("jlm_").substringBefore('.')
                }
            } catch (t: Throwable) {
                failed = true
                Log.w(TAG, "font names unavailable, every glyph takes its centerline: ${t.message}")
            }
        }
    }

                    

       
                                                                   
                                         
       
    private object Centerline {
                          
        private const val RASTER = 96f
        private const val PAD = 2
                                           
        private const val SPUR_EM = 0.07f
                                                 
        private const val DOT_EM = 0.14f
        private const val DOT_SIDES = 8
        private const val SIMPLIFY_EM = 0.008f
                                          
        private const val STRAIGHT_COS = 0.75f

        private val cache = HashMap<Pair<Typeface?, Char>, List<FloatArray>>()
        private val paint = Paint().apply {
            isAntiAlias = false
            style = Paint.Style.FILL
            color = Style.ink
        }

        fun of(typeface: Typeface?, char: Char): List<FloatArray> = cache.getOrPut(typeface to char) { trace(typeface, char) }

        private fun trace(typeface: Typeface?, char: Char): List<FloatArray> {
            paint.typeface = typeface
            paint.textSize = RASTER
            val path = Path()
            paint.getTextPath(charArrayOf(char), 0, 1, 0f, 0f, path)
            val bounds = RectF()
            path.computeBounds(bounds, true)
            if (bounds.width() <= 0f && bounds.height() <= 0f) return emptyList()
            val w = ceil(bounds.width()).toInt() + 2 * PAD + 1
            val h = ceil(bounds.height()).toInt() + 2 * PAD + 1
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
            val offX = PAD - bounds.left
            val offY = PAD - bounds.top
            Canvas(bitmap).apply { translate(offX, offY) }.drawPath(path, paint)
            val rowBytes = bitmap.rowBytes
            val buffer = ByteBuffer.allocate(rowBytes * h)
            bitmap.copyPixelsToBuffer(buffer)
            bitmap.recycle()
            val raw = buffer.array()
            val grid = Array(h) { y -> BooleanArray(w) { x -> (raw[y * rowBytes + x].toInt() and 0xFF) >= 128 } }

            val out = ArrayList<FloatArray>()
            for (blob in blobs(grid, w, h)) {
                val bw = blob.right - blob.left + 1
                val bh = blob.bottom - blob.top + 1
                if (bw < DOT_EM * RASTER && bh < DOT_EM * RASTER) {
                    out += dot((blob.left + blob.right + 1) / 2f, (blob.top + blob.bottom + 1) / 2f, max(bw, bh) / 4f)
                } else {
                    thin(blob.cells, w, h)
                    out += polylines(blob.cells, w, h)
                }
            }
                                 
            return out.map { s -> FloatArray(s.size) { i -> (s[i] - if (i % 2 == 0) offX else offY) / RASTER } }
        }

        private class Blob(val cells: Array<BooleanArray>, val left: Int, val top: Int, val right: Int, val bottom: Int)

                                                
        private fun blobs(grid: Array<BooleanArray>, w: Int, h: Int): List<Blob> {
            val seen = Array(h) { BooleanArray(w) }
            val out = ArrayList<Blob>()
            val stack = ArrayDeque<Int>()
            for (y0 in 0 until h) for (x0 in 0 until w) {
                if (!grid[y0][x0] || seen[y0][x0]) continue
                val cells = Array(h) { BooleanArray(w) }
                var left = x0; var right = x0; var top = y0; var bottom = y0
                seen[y0][x0] = true
                stack.addLast(y0 * w + x0)
                while (stack.isNotEmpty()) {
                    val p = stack.removeLast()
                    val x = p % w; val y = p / w
                    cells[y][x] = true
                    left = min(left, x); right = max(right, x); top = min(top, y); bottom = max(bottom, y)
                    for (dy in -1..1) for (dx in -1..1) {
                        val nx = x + dx; val ny = y + dy
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h || seen[ny][nx] || !grid[ny][nx]) continue
                        seen[ny][nx] = true
                        stack.addLast(ny * w + nx)
                    }
                }
                out += Blob(cells, left, top, right, bottom)
            }
            return out.sortedBy { it.left }
        }

        private fun dot(cx: Float, cy: Float, r: Float): FloatArray {
            val radius = max(r, 1.5f)
            return FloatArray((DOT_SIDES + 1) * 2) { i ->
                val a = 2 * PI * (i / 2) / DOT_SIDES
                if (i % 2 == 0) cx + (radius * cos(a)).toFloat() else cy + (radius * sin(a)).toFloat()
            }
        }

                                             
        private fun thin(g: Array<BooleanArray>, w: Int, h: Int) {
            val remove = ArrayList<Int>()
            var changed = true
            while (changed) {
                changed = false
                for (pass in 0..1) {
                    remove.clear()
                    for (y in 1 until h - 1) for (x in 1 until w - 1) {
                        if (!g[y][x]) continue
                        val p2 = g[y - 1][x]; val p3 = g[y - 1][x + 1]; val p4 = g[y][x + 1]; val p5 = g[y + 1][x + 1]
                        val p6 = g[y + 1][x]; val p7 = g[y + 1][x - 1]; val p8 = g[y][x - 1]; val p9 = g[y - 1][x - 1]
                        val ring = booleanArrayOf(p2, p3, p4, p5, p6, p7, p8, p9)
                        val count = ring.count { it }
                        if (count < 2 || count > 6) continue
                        var transitions = 0
                        for (i in 0 until 8) if (!ring[i] && ring[(i + 1) % 8]) transitions++
                        if (transitions != 1) continue
                        val keep = if (pass == 0) (p2 && p4 && p6) || (p4 && p6 && p8) else (p2 && p4 && p8) || (p2 && p6 && p8)
                        if (!keep) remove += y * w + x
                    }
                    for (p in remove) g[p / w][p % w] = false
                    if (remove.isNotEmpty()) changed = true
                }
            }
        }

        private val DX = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)
        private val DY = intArrayOf(-1, -1, 0, 1, 1, 1, 0, -1)

                                                              
        private fun polylines(g: Array<BooleanArray>, w: Int, h: Int): List<FloatArray> {
            fun on(x: Int, y: Int) = x in 0 until w && y in 0 until h && g[y][x]
                                                      
            fun neighbours(p: Int): List<Int> {
                val x = p % w; val y = p / w
                val out = ArrayList<Int>(4)
                for (d in 0 until 8) {
                    val nx = x + DX[d]; val ny = y + DY[d]
                    if (!on(nx, ny)) continue
                    if (d % 2 == 1 && (on(x + DX[d], y) || on(x, y + DY[d]))) continue
                    out += ny * w + nx
                }
                return out
            }
            val pixels = ArrayList<Int>()
            for (y in 0 until h) for (x in 0 until w) if (g[y][x]) pixels += y * w + x
            if (pixels.isEmpty()) return emptyList()
            if (pixels.size == 1) return listOf(dot(pixels[0] % w + 0.5f, pixels[0] / w + 0.5f, 1.5f))
            val degree = HashMap<Int, Int>()
            for (p in pixels) degree[p] = neighbours(p).size
            val nodes = pixels.filter { degree[it] != 2 }
            val used = HashSet<Long>()
            fun edge(a: Int, b: Int): Long = if (a < b) a.toLong() shl 32 or b.toLong() else b.toLong() shl 32 or a.toLong()
            val paths = ArrayList<MutableList<Int>>()
            fun walk(start: Int, first: Int) {
                val path = mutableListOf(start, first)
                used += edge(start, first)
                var prev = start
                var cur = first
                while (degree[cur] == 2 && cur != start) {
                    val next = neighbours(cur).firstOrNull { it != prev && edge(cur, it) !in used } ?: break
                    used += edge(cur, next)
                    path += next
                    prev = cur
                    cur = next
                }
                paths += path
            }
            for (n in nodes) for (m in neighbours(n)) if (edge(n, m) !in used) walk(n, m)
                           
            for (p in pixels) {
                if (degree[p] != 2) continue
                val m = neighbours(p).firstOrNull { edge(p, it) !in used } ?: continue
                walk(p, m)
            }

            fun length(path: List<Int>): Float {
                var sum = 0f
                for (i in 1 until path.size) sum += hypot((path[i] % w - path[i - 1] % w).toFloat(), (path[i] / w - path[i - 1] / w).toFloat())
                return sum
            }
                                    
            val spur = SPUR_EM * RASTER
            val kept = paths.filter { path ->
                val a = degree[path.first()] ?: 0
                val b = degree[path.last()] ?: 0
                val dangling = (a == 1 && b >= 3) || (b == 1 && a >= 3)
                !(dangling && length(path) < spur) && path.size >= 2
            }.toMutableList()
            if (kept.isEmpty()) return paths.maxByOrNull { length(it) }?.let { listOf(toPoints(it, w)) } ?: emptyList()
            join(kept, w)
            return kept.filter { length(it) >= 1.5f }.map { simplify(toPoints(it, w), SIMPLIFY_EM * RASTER) }
        }

                                                      
        private fun join(paths: MutableList<MutableList<Int>>, w: Int) {
            fun direction(path: List<Int>, atEnd: Boolean): Pair<Float, Float> {
                                                    
                val n = min(path.size - 1, 5)
                val from = if (atEnd) path.last() else path.first()
                val to = if (atEnd) path[path.size - 1 - n] else path[n]
                val dx = (to % w - from % w).toFloat(); val dy = (to / w - from / w).toFloat()
                val len = hypot(dx, dy).coerceAtLeast(0.001f)
                return dx / len to dy / len
            }
            var merged = true
            while (merged) {
                merged = false
                val at = HashMap<Int, MutableList<Pair<Int, Boolean>>>()
                paths.forEachIndexed { i, path ->
                    if (path.first() == path.last()) return@forEachIndexed
                    at.getOrPut(path.first()) { ArrayList() } += i to false
                    at.getOrPut(path.last()) { ArrayList() } += i to true
                }
                var best: Triple<Pair<Int, Boolean>, Pair<Int, Boolean>, Float>? = null
                for (ends in at.values) {
                    if (ends.size < 2) continue
                    for (a in 0 until ends.size) for (b in a + 1 until ends.size) {
                        if (ends[a].first == ends[b].first) continue
                        val da = direction(paths[ends[a].first], ends[a].second)
                        val db = direction(paths[ends[b].first], ends[b].second)
                                                        
                        val straight = -(da.first * db.first + da.second * db.second)
                        val ok = ends.size == 2 || straight >= STRAIGHT_COS
                        if (ok && (best == null || straight > best!!.third)) best = Triple(ends[a], ends[b], straight)
                    }
                }
                val pick = best ?: break
                val (ia, endA) = pick.first
                val (ib, endB) = pick.second
                val first = if (endA) paths[ia] else paths[ia].asReversed().toMutableList()
                val second = if (endB) paths[ib].asReversed().toMutableList() else paths[ib]
                val joined = (first + second.drop(1)).toMutableList()
                val drop = listOf(ia, ib).sortedDescending()
                for (i in drop) paths.removeAt(i)
                paths += joined
                merged = true
            }
        }

        private fun toPoints(path: List<Int>, w: Int): FloatArray =
            FloatArray(path.size * 2) { i -> if (i % 2 == 0) path[i / 2] % w + 0.5f else path[i / 2] / w + 0.5f }

                               
        private fun simplify(points: FloatArray, tolerance: Float): FloatArray {
            val n = points.size / 2
            if (n <= 2) return points
            val keep = BooleanArray(n)
            keep[0] = true
            keep[n - 1] = true
            val stack = ArrayDeque<Pair<Int, Int>>()
            stack.addLast(0 to n - 1)
            while (stack.isNotEmpty()) {
                val (a, b) = stack.removeLast()
                val ax = points[a * 2]; val ay = points[a * 2 + 1]
                val bx = points[b * 2]; val by = points[b * 2 + 1]
                val len = hypot(bx - ax, by - ay)
                var far = -1
                var farDist = tolerance
                for (i in a + 1 until b) {
                    val px = points[i * 2]; val py = points[i * 2 + 1]
                    val dist = if (len < 0.001f) hypot(px - ax, py - ay) else abs((bx - ax) * (ay - py) - (ax - px) * (by - ay)) / len
                    if (dist > farDist) { farDist = dist; far = i }
                }
                if (far >= 0) {
                    keep[far] = true
                    stack.addLast(a to far)
                    stack.addLast(far to b)
                }
            }
            val out = FloatArray(keep.count { it } * 2)
            var o = 0
            for (i in 0 until n) if (keep[i]) { out[o++] = points[i * 2]; out[o++] = points[i * 2 + 1] }
            return out
        }
    }
}
