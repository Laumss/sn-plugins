package me.laumss.notipal.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Parcel
import android.os.SystemClock
import android.util.JsonWriter
import android.util.Size
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableMap
import com.ratta.supernote.plugincommon.data.common.trail.Element
import com.ratta.supernote.plugincommon.data.common.trail.Geometry
import me.laumss.notipal.BuildConfig
import me.laumss.notipal.common.App
import me.laumss.notipal.common.Dirs
import me.laumss.notipal.common.Log
import me.laumss.notipal.common.Main
import me.laumss.notipal.common.Presets
import me.laumss.notipal.common.Strings
import me.laumss.notipal.host.NotePageCoordinates
import me.laumss.notipal.mosaic.PenSizeSpec
import me.laumss.notipal.toolbar.Toolbar
import me.laumss.notipal.toolbar.ToolbarMetrics
import me.laumss.notipal.ui_common.Dialogs
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

   
                                                                 
                                                                           
  
                                                                                      
                                                                                        
                                                                                  
   
object ClipboardIo {
    private const val TAG = "ClipboardIo"

                                                                                                                        
          
                                                                                                                        

                                                                             
    const val SLOT_COUNT = ToolbarMetrics.CLIP_SLOT_COUNT

                          
    private const val CLIPS_KEY = "clips"

                                  
    fun slotFiles(sticker: File): List<File> =
        sticker.parentFile?.listFiles()?.filter { it.isFile && it.name.startsWith(sticker.name) }.orEmpty()

                                                          
    fun deleteSlotFiles(sticker: File): Int = slotFiles(sticker).count { it.delete() }

                                       
    private fun readPresets(): JSONObject =
        Presets.load()?.let { raw ->
            try {
                JSONObject(raw)
            } catch (e: org.json.JSONException) {
                Log.w(TAG, "presets unreadable, clip slots treated as empty: ${e.message}")
                null
            }
        } ?: JSONObject()

                             
    fun slots(): Map<Int, String> {
        val clips = readPresets().optJSONObject(CLIPS_KEY) ?: return emptyMap()
        val out = LinkedHashMap<Int, String>()
        for (slot in 1..SLOT_COUNT) {
            val path = clips.optString(slot.toString(), "")
            if (path.isNotEmpty() && path != "null") out[slot] = path
        }
        return out
    }

                                                                          
    fun refreshToolbar() {
        val table = slots()
        Toolbar.setClips(BooleanArray(SLOT_COUNT) { i -> table[i + 1]?.let { File(it).exists() } == true })
    }

                                                                                                                        
                                         
                                                                                                                        

                                             
                                                                           
                                                
    private const val SYNC_PREFIX = "clipboard_sync_"
    private const val SYNC_SUFFIX = ".zip"
    private const val SYNC_INDEX = "clips.json"
    private const val SYNC_FILES = "stickers/"

                                                                
    fun isSyncPackage(name: String): Boolean = name.startsWith(SYNC_PREFIX) && name.endsWith(SYNC_SUFFIX)

                                                    
    val syncInbox: File get() = File(App.context.cacheDir, "clipboard-sync")

       
                                                                            
                       
       
    fun packageSync(): File? {
        val filtered = JSONObject()
        for ((slot, path) in slots()) {
            val exists = File(path).exists()
            if (BuildConfig.ENABLE_DEBUG) Log.i(TAG, "packageSync slot=$slot path='$path' exists=$exists")
            if (exists) filtered.put(slot.toString(), path)
        }
        if (filtered.length() == 0) return null

        val zipFile = File(App.context.cacheDir, "$SYNC_PREFIX${System.currentTimeMillis()}$SYNC_SUFFIX")
        ZipOutputStream(zipFile.outputStream().buffered()).use { zos ->
            zos.putNextEntry(ZipEntry(SYNC_INDEX))
            zos.write(filtered.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()
                                           
            val added = HashSet<String>()
            val keys = filtered.keys()
            while (keys.hasNext()) {
                for (f in slotFiles(File(filtered.getString(keys.next())))) {
                    if (!added.add(f.name)) continue
                    zos.putNextEntry(ZipEntry("$SYNC_FILES${f.name}"))
                    f.inputStream().buffered().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            if (BuildConfig.ENABLE_DEBUG) Log.i(TAG, "packageSync slots=${filtered.length()} files=${added.size}")
        }
        return zipFile
    }

                                                                                
    fun receiveSync(zipFile: File, senderAlias: String) {
        if (BuildConfig.ENABLE_DEBUG) Log.i(TAG, "Clipboard sync received from [$senderAlias], importing")
        thread(isDaemon = true, name = "Notipal-clipboard-sync") { importSync(zipFile) }
    }

       
                                                                            
                                                                     
                                           
       
    fun importSync(zipFile: File): Boolean {
        val stage = File(App.context.cacheDir, "clipboard-sync-${System.nanoTime()}")
        try {
            stage.mkdirs()
            var clipsJson: String? = null
            ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == SYNC_INDEX) {
                        clipsJson = zis.readBytes().toString(Charsets.UTF_8)
                    } else if (entry.name.startsWith(SYNC_FILES)) {
                                              
                        val name = File(entry.name.removePrefix(SYNC_FILES)).name
                        if (name.isNotEmpty()) File(stage, name).outputStream().buffered().use { out -> zis.copyTo(out) }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val sent = JSONObject(clipsJson ?: error("$SYNC_INDEX missing"))
            val clipDir = Dirs.clipboard.apply { mkdirs() }
                                                      
            val next = JSONObject()
            for (slot in 1..SLOT_COUNT) {
                val key = slot.toString()
                val name = sent.optString(key, "").takeIf { it.isNotEmpty() && it != "null" }?.let { File(it).name }
                next.put(key, if (name != null && File(stage, name).isFile) File(clipDir, name).absolutePath else JSONObject.NULL)
            }

            val old = slots()
            var removed = 0
            for (path in old.values) {
                if (path.startsWith("/")) removed += deleteSlotFiles(File(path))
            }
            var moved = 0
            for (file in stage.listFiles().orEmpty()) {
                if (Dirs.move(file, File(clipDir, file.name))) moved++
                else Log.w(TAG, "clip file not moved: ${file.name}")
            }
                                                                        
                                        
            if (!ClipSlots.applySyncedSlots(next)) {
                Log.w(TAG, "clip slots written natively: JS did not apply the synced table")
                Presets.save(readPresets().put(CLIPS_KEY, next).toString())
            }
            Log.i(TAG, "Clipboard sync imported slots=$next filesIn=$moved oldFilesDeleted=$removed")
            Dialogs.tip(Strings.get("sync_clipboard_ok"), isSuccess = true)
            refreshToolbar()
            return true
        } catch (e: Exception) {
            Log.e(TAG, "importSync failed, clipboard unchanged", e)
            return false
        } finally {
            zipFile.delete()
            stage.deleteRecursively()
        }
    }

                                                                                                                        
            
                                                                                                                        

                                                                               
    fun copyText(text: String) {
        Main.post {
            try {
                val cm = App.context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Notipal", text))
            } catch (e: Exception) {
                Log.w(TAG, "copyText failed: ${e.message}")
            }
        }
    }

                                                                                                                        
                                                        
                                                                                                                        

                                                              
    private const val NOTE_PRESSURE_MAX = 4095
    private val worker = Executors.newSingleThreadExecutor { r ->
        Thread(r, "Notipal-clipboard-io").apply { isDaemon = true }
    }
    private val contourBatches = mutableMapOf<String, List<Pair<Element, Array<FloatArray>?>>>()
    private var stickerEngine: ClipboardStickerEngine? = null                            

    internal fun stickerContours(
        hasSamplePoints: Boolean, contours: Array<FloatArray>?,
        displayWidth: Double, displayHeight: Double, pageWidth: Double, pageHeight: Double,
    ): Array<FloatArray>? {
        require(listOf(displayWidth, displayHeight, pageWidth, pageHeight).all { it.isFinite() && it > 0 })
        if (hasSamplePoints) return null
        val sx = pageWidth / displayWidth
        val sy = pageHeight / displayHeight
        return contours?.map { contour ->
            require(contour.size % 2 == 0 && contour.all { it.isFinite() })
            FloatArray(contour.size) { i -> (contour[i] * if (i % 2 == 0) sx else sy).toFloat() }
        }?.toTypedArray()
    }

    fun restoreContours(path: String, promise: Promise) {
        try {
            val originals = contourBatches.remove(path) ?: error("clipboard contour batch missing: $path")
            originals.forEach { (element, contours) -> element.contoursSrc = contours }
            Log.i(TAG, "[CLIP-COORD] restored path=$path elements=${originals.size}")
            promise.resolve(true)
        } catch (error: Throwable) {
            promise.reject("CLIP_CONTOURS_RESTORE", error.message, error)
        }
    }

    private fun rectMap(left: Int, top: Int, right: Int, bottom: Int): WritableMap =
        Arguments.createMap().apply {
            putInt("left", left); putInt("top", top)
            putInt("right", right); putInt("bottom", bottom)
        }

    private class CoordinateBounds {
        var count = 0
        var invalid = 0
        private var left = Double.POSITIVE_INFINITY
        private var top = Double.POSITIVE_INFINITY
        private var right = Double.NEGATIVE_INFINITY
        private var bottom = Double.NEGATIVE_INFINITY

        fun add(x: Double, y: Double) {
            if (!x.isFinite() || !y.isFinite()) { invalid++; return }
            count++
            left = minOf(left, x); top = minOf(top, y)
            right = maxOf(right, x); bottom = maxOf(bottom, y)
        }

        override fun toString(): String = if (count == 0) "empty(invalid=$invalid)"
            else "[$left,$top,$right,$bottom](count=$count,invalid=$invalid)"
    }

    fun clearContours(uuids: ReadableArray, context: ReadableMap, promise: Promise) {
        var preparedPath: String? = null
        try {
            val plugin = App.pluginApp()
            val getTrail = plugin.javaClass.getMethod("getTrail", String::class.java)
            val elements = (0 until uuids.size()).map { index ->
                getTrail.invoke(plugin, uuids.getString(index)) as? Element
                    ?: error("clipboard element cache missing at $index")
            }
            val path = context.getString("path") ?: error("clipboard path missing")
            check(!contourBatches.containsKey(path)) { "clipboard contour batch already active: $path" }
            val pageWidth = context.getDouble("pageWidth")
            val pageHeight = context.getDouble("pageHeight")
            val displayWidth = context.getDouble("displayWidth")
            val displayHeight = context.getDouble("displayHeight")
            val prepared = elements.map { el ->
                stickerContours(
                    el.type == Element.TRAIL_TYPE_STROKE && (el.stroke?.points?.size ?: 0) >= 2,
                    el.contoursSrc, displayWidth, displayHeight, pageWidth, pageHeight,
                )
            }
            contourBatches[path] = elements.map { it to it.contoursSrc }
            preparedPath = path
            val clearedIndexes = Arguments.createArray()
            Log.i(TAG, "[CLIP-COORD] before-clear context=${context.toHashMap()} " +
                "displayPx=${App.context.resources.displayMetrics.widthPixels}x${App.context.resources.displayMetrics.heightPixels} " +
                "elements=${elements.size}")
            elements.forEachIndexed { index, el ->
                val points = el.stroke?.points
                val contours = el.contoursSrc
                val pointBounds = CoordinateBounds()
                val contourBounds = CoordinateBounds()
                points?.let { data ->
                    for (i in 0 until data.size / 2) {
                        pointBounds.add(data[i * 2].toDouble(), data[i * 2 + 1].toDouble())
                    }
                }
                contours?.forEach { data ->
                    for (i in 0 until data.size / 2) {
                        contourBounds.add(data[i * 2].toDouble(), data[i * 2 + 1].toDouble())
                    }
                }
                Log.i(TAG, "[CLIP-COORD] before-clear index=$index uuid=${uuids.getString(index)} " +
                    "trailNum=${el.trailNumInPage} type=${el.type} layer=${el.layerNum} " +
                    "max=${el.maxX}x${el.maxY} pen=${el.stroke?.penType} " +
                    "thickness=${el.thickness} factorResize=${el.factorResize} " +
                    "pointValues=${points?.size ?: -1} points=$pointBounds " +
                    "contours=${contours?.size ?: -1} contourBounds=$contourBounds " +
                    "pressures=${el.stroke?.pressures?.size ?: -1} angles=${el.angles?.size ?: -1}")
                val hasSamplePoints = el.type == Element.TRAIL_TYPE_STROKE && (points?.size ?: 0) >= 2
                el.contoursSrc = prepared[index]
                if (hasSamplePoints) clearedIndexes.pushInt(index)
                val afterBounds = CoordinateBounds()
                el.contoursSrc?.forEach { data ->
                    for (i in 0 until data.size / 2) afterBounds.add(data[i * 2].toDouble(), data[i * 2 + 1].toDouble())
                }
                Log.i(TAG, "[CLIP-COORD] prepared trailNum=${el.trailNumInPage} " +
                    "action=${if (hasSamplePoints) "clear" else "preserve-scale"} " +
                    "scale=${pageWidth / displayWidth},${pageHeight / displayHeight} contours=$afterBounds")
            }
            Log.i(TAG, "[CLIP-COORD] prepared-summary processed=${elements.size} cleared=${clearedIndexes.size()} " +
                "remainingWithPoints=${elements.count { el -> el.contoursSrc?.any { it.isNotEmpty() } == true }}")
            promise.resolve(Arguments.createMap().apply {
                putInt("processed", elements.size)
                putArray("clearedIndexes", clearedIndexes)
                putInt("contourElements", prepared.count { rings -> rings?.any { it.isNotEmpty() } == true })
            })
        } catch (error: Throwable) {
            preparedPath?.let { path ->
                contourBatches.remove(path)?.forEach { (element, contours) -> element.contoursSrc = contours }
            }
            promise.reject("CLIP_CONTOURS", error.message, error)
        }
    }

    fun convertSticker(metadata: ReadableArray, context: ReadableMap, promise: Promise) {
        try {
            val path = context.getString("path") ?: error("clipboard path missing")
            val batch = contourBatches[path] ?: error("clipboard contour batch missing")
            require(metadata.size() == batch.size && batch.isNotEmpty())
            val pageWidth = context.getInt("pageWidth")
            val pageHeight = context.getInt("pageHeight")
            require(pageWidth > 0 && pageHeight > 0)
            val machine = context.getInt("machineType")
            val rotation = if (pageWidth > pageHeight) 1090 else 1000
                                                                                    
            val snapshots = batch.mapIndexed { index, (source, _) ->
                val meta = metadata.getMap(index) ?: error("clipboard metadata missing")
                check(meta.getString("uuid") == source.uuid) { "clipboard element order changed" }
                val parcel = Parcel.obtain()
                try {
                    source.writeToParcel(parcel, 0)
                    parcel.setDataPosition(0)
                    (Element.CREATOR.createFromParcel(parcel) as Element).apply {
                        maxX = meta.getInt("maxX")
                        maxY = meta.getInt("maxY")
                        layerNum = meta.getInt("layerNum")
                    }
                } finally { parcel.recycle() }
            }
            val note = App.context.packageManager.getApplicationInfo("com.ratta.supernote.note", 0)
            worker.execute {
                try {
                    val engine = stickerEngine ?: ClipboardStickerEngine(note.sourceDir, note.nativeLibraryDir)
                        .also { stickerEngine = it }
                    val trails = snapshots.map { source ->
                        engine.convertElement(engine.copyElement(source), machine, rotation, Size(pageWidth, pageHeight),
                            source.maxX, source.maxY, source.layerNum)
                    }
                    engine.write(trails, machine, rotation, path)
                    promise.resolve(Arguments.createMap().apply {
                        putBoolean("success", true)
                        putBoolean("result", true)
                    })
                } catch (error: Throwable) {
                    Log.e(TAG, "[CLIP-LOCAL] save failed path=$path", error)
                    promise.reject("CLIP_LOCAL_SAVE", error.message, error)
                }
            }
        } catch (error: Throwable) {
            promise.reject("CLIP_LOCAL_PREPARE", error.message, error)
        }
    }

    fun exportSidecar(
        path: String, uuids: ReadableArray,
        pageWidth: Int, pageHeight: Int, sourceRect: ReadableMap?, targetRect: ReadableMap?,
        promise: Promise,
    ) {
        val started = SystemClock.elapsedRealtime()
                                                                              
                                                                               
        try {
            val plugin = App.pluginApp()
            val getTrail = plugin.javaClass.getMethod("getTrail", String::class.java)
            val elements = (0 until uuids.size()).map { index ->
                getTrail.invoke(plugin, uuids.getString(index)) as? Element
                    ?: error("clipboard element cache missing at $index")
            }
            worker.execute {
                try {
                    var left = Int.MAX_VALUE; var top = Int.MAX_VALUE
                    var right = Int.MIN_VALUE; var bottom = Int.MIN_VALUE
                    var count = 0; var pointCount = 0
                                                             
                    var empty = 0
                    val skipped = linkedMapOf<String, Int>()
                    val skippedNums = ArrayList<Int>()
                    fun skip(reason: String) {
                        skipped[reason] = (skipped[reason] ?: 0) + 1
                    }
                    val penCounts = linkedMapOf<Int, Int>()
                    val rawPenCounts = linkedMapOf<Int, Int>()
                    val markerColors = linkedMapOf<Int, Int>()
                    var minThickness = Int.MAX_VALUE
                    var maxThickness = Int.MIN_VALUE
                    var minWidth = Double.POSITIVE_INFINITY
                    var maxWidth = Double.NEGATIVE_INFINITY
                    val file = File("$path.mosaic.json")
                    file.parentFile?.mkdirs()
                    JsonWriter(file.bufferedWriter()).use { out ->
                        out.beginObject().name("v").value(3L)
                        out.name("coordinateSpace").value("note-page-px")
                        out.name("pageSize").beginObject()
                        out.name("width").value(pageWidth.toLong())
                        out.name("height").value(pageHeight.toLong()).endObject()
                        out.name("strokes").beginArray()
                        for (el in elements) {
                            val skipReason = writeStroke(
                                out, el,
                                { transformCoordinate(it, sourceRect, targetRect, "left", pageWidth) },
                                { transformCoordinate(it, sourceRect, targetRect, "top", pageHeight) },
                            ) { x, y ->
                                left = minOf(left, x); top = minOf(top, y)
                                right = maxOf(right, x); bottom = maxOf(bottom, y)
                                pointCount++
                            }
                            if (skipReason != null) {
                                skip(skipReason)
                                if (skipReason == EMPTY_STROKE) empty++
                                Log.i(TAG, "[CLIP-COORD] export-skip path=$path " +
                                    "trailNum=${el.trailNumInPage} type=${el.type} reason=$skipReason")
                                if ((skipReason.startsWith("shortPoints") || skipReason.startsWith("penType")) &&
                                    el.trailNumInPage > 0) {
                                    skippedNums.add(el.trailNumInPage)
                                }
                                continue
                            }
                            val stroke = el.stroke
                            rawPenCounts[stroke.penType] = (rawPenCounts[stroke.penType] ?: 0) + 1
                            val sdkPenType = clipboardPenType(stroke.penType)
                            val rawThickness = el.thickness.coerceAtLeast(1)
                            minThickness = minOf(minThickness, rawThickness)
                            maxThickness = maxOf(maxThickness, rawThickness)
                            minWidth = minOf(minWidth, rawThickness / 100.0)
                            maxWidth = maxOf(maxWidth, rawThickness / 100.0)
                            penCounts[sdkPenType] = (penCounts[sdkPenType] ?: 0) + 1
                            if (sdkPenType == 11) {
                                                          
                                markerColors[stroke.penColor] = (markerColors[stroke.penColor] ?: 0) + 1
                            }
                            count++
                        }
                        out.endArray().endObject()
                    }
                    check(count > 0) { "clipboard has no stroke points skipped=$skipped skippedNums=${skippedNums.take(100)}" }
                    val rect = rectMap((left - 32).coerceAtLeast(0), (top - 32).coerceAtLeast(0),
                        (right + 32).coerceAtMost(pageWidth), (bottom + 32).coerceAtMost(pageHeight))
                                                                                    
                    val metadata = JSONObject().put("v", 1)
                        .put("sourcePageSize", JSONObject().put("width", pageWidth).put("height", pageHeight))
                        .put("sourceRect", JSONObject(rect.toHashMap()))
                    File("$path.meta.json").writeText(metadata.toString())
                    val elapsed = SystemClock.elapsedRealtime() - started
                    Log.i(TAG, "[CLIP-DBG/NATIVE] export strokes=$count points=$pointCount " +
                        "bytes=${file.length()} elapsedMs=$elapsed thickness=$minThickness..$maxThickness " +
                        "width=${"%.2f".format(java.util.Locale.US, minWidth)}..${"%.2f".format(java.util.Locale.US, maxWidth)} " +
                        "rawPenTypes=$rawPenCounts penTypes=$penCounts markerColors=$markerColors " +
                        "input=${elements.size} empty=$empty skipped=$skipped skippedNums=${skippedNums.take(100)}")
                    promise.resolve(Arguments.createMap().apply {
                        putBoolean("success", true); putInt("count", count); putInt("empty", empty)
                        putDouble("elapsedMs", elapsed.toDouble()); putMap("rect", rect)
                    })
                } catch (error: Throwable) {
                    promise.reject("CLIP_EXPORT", error.message, error)
                }
            }
        } catch (error: Throwable) {
            promise.reject("CLIP_EXPORT", error.message, error)
        }
    }

       
                                                          
                                                         
       
    internal fun writeStroke(
        out: JsonWriter,
        el: Element,
        mapX: (Int) -> Int = { it },
        mapY: (Int) -> Int = { it },
        includeContours: Boolean = false,
        noteCoordinates: NotePageCoordinates? = null,
        onPoint: (Int, Int) -> Unit = { _, _ -> },
    ): String? {
        return visitStroke(el, includeContours) { points, outlines, sourcePenType, rawThickness, penColor ->
            val pressures = el.stroke?.pressures
            val hasOutline = outlines.isNotEmpty()
                                                            
            val sdkPenType = if (includeContours) sourcePenType else clipboardPenType(sourcePenType)
                                                               
            val style = when (sdkPenType) {
                PenSizeSpec.NEEDLE, PenSizeSpec.BALL -> 15
                PenSizeSpec.MARKER -> 11
                else -> 16
            }
            out.beginObject().name("penStyle").value(style.toLong())
            out.name("sourcePenType").value(sourcePenType.toLong())
            out.name("sdkPenType").value(sdkPenType.toLong())
            out.name("layerNum").value(el.layerNum.toLong())
            out.name("sdkThickness").value(rawThickness.toLong())
                                                                 
                                                                  
                                                   
            out.name("drawPathWidth").value(rawThickness.toLong())
            out.name("sdkFactorResize").value(el.factorResize)
            out.name("width").value((rawThickness / 100.0).coerceAtLeast(1.0))
            out.name("penColor").value(penColor.toLong())
                                                                                        
                                                                                   
            el.angles?.takeIf { it.isNotEmpty() }?.let { angles ->
                out.name("angles").beginArray()
                for (angle in angles) out.value(angle.toLong())
                out.endArray()
                if (angles.size >= 2) {
                    out.name("tilt").beginArray().value(angles[0].toLong()).value(angles[1].toLong()).endArray()
                }
            }
            if (hasOutline) {
                out.name("geometry").value("contours")
                out.name("contours").beginArray()
                for (ring in outlines) {
                    out.beginArray()
                    for (i in ring.indices) out.value((noteCoordinates?.contour(ring[i], i) ?: ring[i]).toDouble())
                    out.endArray()
                }
                out.endArray()
            }
            out.name("pts").beginArray()
            for (i in 0 until points.size / 2) {
                val x = mapX(points[i * 2]); val y = mapY(points[i * 2 + 1])
                val pressure = pressures?.getOrNull(i)?.toInt()?.div(NOTE_PRESSURE_MAX.toDouble())
                    ?.coerceIn(0.0, 1.0) ?: 1.0
                out.value(x.toLong()).value(y.toLong()).value(pressure)
                onPoint(x, y)
            }
            out.endArray().endObject()
        }
    }

       
                                                                                                                  
                                                                                                           
                                                                                                          
       
    internal fun copyNoteStroke(el: Element, noteCoordinates: NotePageCoordinates, penColor: Int? = null,
                                accept: (Map<String, Any>) -> Unit): String? {
        val reason = copyContourStroke(el, noteCoordinates, penColor, accept)
        return if (reason != null && el.type == Element.TRAIL_TYPE_GEO) copyGeometryPath(el, penColor, accept) else reason
    }

    private fun copyContourStroke(el: Element, noteCoordinates: NotePageCoordinates, penColor: Int?,
                                  accept: (Map<String, Any>) -> Unit): String? =
        visitStroke(el, true) { source, outlines, pen, thickness, color ->
            val samples = source.size / 2
            val count = samples + outlines.sumOf { it.size / 2 }
            val points = FloatArray(count * 2)
            val pressures = FloatArray(count) { 1f }
            for (i in 0 until samples) {
                points[i * 2] = source[i * 2].toFloat()
                points[i * 2 + 1] = source[i * 2 + 1].toFloat()
                pressures[i] = (el.stroke?.pressures?.getOrNull(i)?.toInt()?.div(NOTE_PRESSURE_MAX.toDouble())
                    ?.coerceIn(0.0, 1.0) ?: 1.0).toFloat()
            }
            val ends = if (outlines.isEmpty()) IntArray(0) else IntArray(outlines.size + 1)
            var at = samples
            if (ends.isNotEmpty()) ends[0] = samples
            outlines.forEachIndexed { index, ring ->
                for (i in ring.indices) points[at * 2 + i] = noteCoordinates.contour(ring[i], i)
                at += ring.size / 2; ends[index + 1] = at
            }
            accept(mapOf("sdkPenType" to pen, "drawPathWidth" to thickness,
                "width" to (thickness / 100.0).coerceAtLeast(1.0), "penColor" to (penColor ?: color),
                "points" to points, "pressures" to pressures,
                "angles" to (el.angles?.let { values -> IntArray(values.size) { values[it].toInt() } } ?: IntArray(0)),
                "contourOffsets" to ends))
        }

       
                                                                                      
                                                       
                      
       
    private fun copyGeometryPath(el: Element, penColor: Int?, accept: (Map<String, Any>) -> Unit): String? {
        val geometry = el.geometry ?: return "missingGeometry"
        val points = geometryPath(geometry) ?: return "geometry:${geometry.type}"
        val thickness = geometry.penWidth.coerceAtLeast(1)
        accept(mapOf("sdkPenType" to (if (geometry.penType == PenSizeSpec.MARKER) PenSizeSpec.MARKER else PenSizeSpec.NEEDLE),
            "drawPathWidth" to thickness, "width" to (thickness / 100.0).coerceAtLeast(1.0),
            "penColor" to (penColor ?: geometry.penColor), "points" to points,
            "pressures" to FloatArray(points.size / 2) { GEOMETRY_PRESSURE },
            "angles" to IntArray(0), "contourOffsets" to IntArray(0)))
        return null
    }

    private fun geometryPath(geometry: Geometry): FloatArray? {
        if (geometry.type == "GEO_circle" || geometry.type == "GEO_ellipse") {
            val center = geometry.ellipseCenterPoint ?: return null
            val rx = geometry.ellipseMajorAxisRadius.toDouble()
            val ry = geometry.ellipseMinorAxisRadius.toDouble()
            if (rx <= 0.0 && ry <= 0.0) return null
                                                          
            val angle = Math.toRadians(geometry.ellipseAngle)
            val ca = cos(angle)
            val sa = sin(angle)
            val out = FloatArray((GEOMETRY_ELLIPSE_SEGMENTS + 1) * 2)
            for (k in 0 until GEOMETRY_ELLIPSE_SEGMENTS) {
                val t = 2.0 * PI * k / GEOMETRY_ELLIPSE_SEGMENTS
                val dx = rx * cos(t)
                val dy = ry * sin(t)
                out[k * 2] = (center.x + dx * ca - dy * sa).toFloat()
                out[k * 2 + 1] = (center.y + dx * sa + dy * ca).toFloat()
            }
            out[out.size - 2] = out[0]; out[out.size - 1] = out[1]
            return out
        }
        val vertices = geometry.points?.filterNotNull()?.takeIf { it.size >= 2 } ?: return null
        val close = (geometry.type == "GEO_polygon" || geometry.type == "curvePolygon") && vertices.first() != vertices.last()
        val out = FloatArray((vertices.size + if (close) 1 else 0) * 2)
        vertices.forEachIndexed { i, p -> out[i * 2] = p.x.toFloat(); out[i * 2 + 1] = p.y.toFloat() }
        if (close) { out[out.size - 2] = out[0]; out[out.size - 1] = out[1] }
        return out
    }

    private inline fun visitStroke(el: Element, includeContours: Boolean,
        accept: (IntArray, List<FloatArray>, Int, Int, Int) -> Unit): String? {
        val geometry = if (includeContours && el.type == 700) el.geometry else null
        if (el.type != Element.TRAIL_TYPE_STROKE && geometry == null) return "type:${el.type}"
        val stroke = el.stroke
        if (stroke == null && geometry == null) return "missingStroke"
        val points = if (geometry != null) IntArray(0) else stroke?.points ?: IntArray(0)
        val outlines = if (includeContours) el.contoursSrc?.filter { it.isNotEmpty() } else null
        val hasOutline = !outlines.isNullOrEmpty()
                                                                                           
        if (includeContours && geometry == null && points.isEmpty() && !hasOutline) return "emptyStroke"
        if (!hasOutline && points.size < (if (includeContours) 2 else 4)) return "shortPoints:${points.size / 2}"
        if (hasOutline) require(outlines!!.all { ring -> ring.size % 2 == 0 && ring.all { it.isFinite() } }) { "Invalid note contour" }
        val sdkPenType = geometry?.penType ?: stroke!!.penType
                                             
        val contourPen = includeContours && hasOutline && sdkPenType in CONTOUR_PEN_TYPES
                                                                      
        if (!includeContours && sdkPenType == PRESSURE_PEN && stroke?.penColor == ERASE_COLOR) {
            return "penType:$sdkPenType:color$ERASE_COLOR"
        }
        val pressurePen = !includeContours && sdkPenType == PRESSURE_PEN
        if (sdkPenType !in SUPPORTED_PEN_TYPES && !contourPen && !pressurePen) return "penType:$sdkPenType"
                                                                 
                                                               
                                                                    
                                               
        val rawThickness = (geometry?.penWidth ?: el.thickness).coerceAtLeast(1)
        accept(points, outlines.orEmpty(), sdkPenType, rawThickness, geometry?.penColor ?: stroke!!.penColor)
        return null
    }

       
                                                                                 
                                                         
       
    private const val PRESSURE_PEN = 1

                                             
    private const val EMPTY_STROKE = "shortPoints:0"

                                                          
    private const val ERASE_COLOR = 255

                                                                   
    private fun clipboardPenType(penType: Int): Int =
        if (penType == PRESSURE_PEN) PenSizeSpec.CALLIGRAPHY else penType

                                                                                   
    private val SUPPORTED_PEN_TYPES = setOf(
        PenSizeSpec.NEEDLE, PenSizeSpec.BALL, PenSizeSpec.CALLIGRAPHY, PenSizeSpec.MARKER,
    )
    private val CONTOUR_PEN_TYPES = setOf(1, 12, 14)
                                                                                 
                                 
    private const val GEOMETRY_PRESSURE = 0.6f
    private const val GEOMETRY_ELLIPSE_SEGMENTS = 64

    private fun transformCoordinate(
        value: Int, sourceRect: ReadableMap?, targetRect: ReadableMap?, axis: String, pageSize: Int,
    ): Int {
        if (sourceRect == null || targetRect == null) return value
        val sourceStart = sourceRect.getInt(axis)
        val sourceEnd = sourceRect.getInt(if (axis == "left") "right" else "bottom")
        val targetStart = targetRect.getInt(axis)
        val targetEnd = targetRect.getInt(if (axis == "left") "right" else "bottom")
        val sourceSpan = sourceEnd - sourceStart
        if (sourceSpan <= 1 || targetEnd <= targetStart) return value
        return (targetStart + (value - sourceStart).toDouble() *
            (targetEnd - targetStart).toDouble() / sourceSpan).roundToInt().coerceIn(0, pageSize)
    }
}
