package com.example.pulsesense.debug

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pulsesense.R
import com.google.android.material.chip.Chip
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputLayout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * DEBUG ONLY (src/debug): dumps the live view tree of one XML layout so `design/export_layouts.py`
 * can rebuild it in Figma layer by layer (one layer per View, named after its android:id).
 *
 *   adb shell am broadcast -a com.example.pulsesense.EXPORT_LAYOUT -p com.example.pulsesense \
 *       --es name fragment_home --es target fragment
 *
 * target: fragment | dialog | activity | child:<parentId>:<index>
 * Output: files/layout_export/<name>/tree.json + PNGs for Canvas-drawn widgets.
 */
class LayoutExporter : ContentProvider() {

    private var current: Activity? = null

    override fun onCreate(): Boolean {
        val app = context!!.applicationContext as Application
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(a: Activity) { current = a }
            override fun onActivityPaused(a: Activity) { if (current === a) current = null }
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val a = current ?: run { Log.w(TAG, "no resumed activity"); return }
                val name = i.getStringExtra("name") ?: "layout"
                val target = i.getStringExtra("target") ?: "fragment"
                runCatching { Export(a, name, target).run() }
                    .onSuccess { Log.i(TAG, "exported $name -> $it") }
                    .onFailure { Log.e(TAG, "export $name failed", it) }
            }
        }
        val filter = IntentFilter(ACTION)
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        else @Suppress("UnspecifiedRegisterReceiverFlag") app.registerReceiver(receiver, filter)
        return true
    }

    private class Export(val activity: Activity, val name: String, val target: String) {
        val d = activity.resources.displayMetrics.density
        val dir = File(activity.filesDir, "layout_export/$name").apply { deleteRecursively(); mkdirs() }
        var imageCount = 0
        val icons: List<Pair<String, Int>> = R.drawable::class.java.fields
            .filter { it.name.startsWith("ic_") && !it.name.startsWith("ic_launcher") || it.name == "bg_dot" }
            .map { it.name to it.getInt(null) }
        val sigCache = HashMap<String, FloatArray>()

        fun run(): String {
            val fm = (activity as FragmentActivity).supportFragmentManager
            var stopAt: View? = null
            val root: View = when {
                target == "activity" -> {
                    stopAt = activity.findViewById(R.id.nav_host)
                    activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
                }
                target == "dialog" -> allFragments(fm).first { it is DialogFragment && it.dialog?.isShowing == true }.requireView()
                target.startsWith("child:") -> {
                    val (_, parentId, index) = target.split(":")
                    val id = activity.resources.getIdentifier(parentId, "id", activity.packageName)
                    activity.findViewById<ViewGroup>(id).getChildAt(index.toInt())
                }
                else -> allFragments(fm).last { it.view != null && it !is DialogFragment && it.view!!.isShown && it.childFragmentManager.fragments.none { c -> c.view?.isShown == true && c !is DialogFragment } }.requireView()
            }
            val json = node(root, 0f, 0f, stopAt)
            json.put("rootW", root.width / d).put("rootH", root.height / d)
            File(dir, "tree.json").writeText(JSONObject().put("name", name).put("density", d).put("root", json).toString())
            return dir.absolutePath
        }

        fun allFragments(fm: FragmentManager): List<Fragment> =
            fm.fragments.flatMap { listOf(it) + allFragments(it.childFragmentManager) }

        /** x/y = position in dp relative to the export root; scroll offsets are ignored so scrolled content is unrolled. */
        fun node(v: View, px: Float, py: Float, stopAt: View?): JSONObject {
            val x = px + (v.left + v.translationX) / d
            val y = py + (v.top + v.translationY) / d
            val o = JSONObject()
                .put("cls", v.javaClass.simpleName)
                .put("id", idName(v))
                .put("x", x).put("y", y).put("w", v.width / d).put("h", v.height / d)
                .put("alpha", v.alpha.toDouble())
            if (v === stopAt) return o.put("placeholder", "NavHostFragment: fragments render here")

            val renderWhole = v.javaClass.name.startsWith("com.example.pulsesense.ui.widget") ||
                v is Slider || v is ProgressBar ||
                (v is CompoundButton && v !is Chip && v.javaClass.simpleName.let { "Switch" in it || it.endsWith("CheckBox") })
            if (renderWhole) return o.put("image", bitmapOf(v) { v.draw(it) })

            v.background?.let { bg ->
                val j = background(v, bg)
                v.backgroundTintList?.let { j.put("tint", hex(it.getColorForState(v.drawableState, it.defaultColor))) }
                o.put("bg", j)
            }
            if (v is TextInputLayout) { // box + floating label are drawn by the layout itself
                val kids = (0 until v.childCount).map { v.getChildAt(it) }
                val vis = kids.map { it.visibility }
                kids.forEach { it.visibility = View.INVISIBLE }
                o.put("image", bitmapOf(v) { v.draw(it) })
                kids.forEachIndexed { i, k -> k.visibility = vis[i] }
                o.remove("bg")
            }
            if (v is ImageView && v.drawable != null) o.put("icon", icon(v.drawable, 0f, 0f, v.width.toFloat(), v.height.toFloat(), v))
            if (v is TextView) text(v, o)
            if (v is HorizontalScrollView || (v is RecyclerView && v.layoutManager?.canScrollHorizontally() == true)) o.put("clip", true)
            if (v is ViewGroup) {
                val kids = JSONArray()
                for (i in 0 until v.childCount) {
                    val c = v.getChildAt(i)
                    if (c.visibility != View.VISIBLE || c.width == 0 || c.height == 0 || c.alpha == 0f) continue
                    kids.put(node(c, x, y, stopAt))
                }
                o.put("children", kids)
            }
            return o
        }

        fun idName(v: View): String =
            if (v.id == View.NO_ID || v.id < 0x01000000) "" else runCatching { v.resources.getResourceEntryName(v.id) }.getOrDefault("")

        fun hex(c: Int) = String.format("#%08X", c)

        fun unwrap(dr: Drawable): Drawable = when (dr) {
            is RippleDrawable -> (0 until dr.numberOfLayers).map { dr.getId(it) to dr.getDrawable(it) }
                .firstOrNull { it.first != android.R.id.mask }?.second?.let(::unwrap) ?: dr
            is InsetDrawable -> dr.drawable?.let(::unwrap) ?: dr
            is LayerDrawable -> if (dr.numberOfLayers > 0) unwrap(dr.getDrawable(0)) else dr
            else -> dr
        }

        fun background(v: View, raw: Drawable): JSONObject {
            val dr = unwrap(raw)
            val b = RectF(0f, 0f, v.width.toFloat(), v.height.toFloat())
            return when (dr) {
                is ColorDrawable -> JSONObject().put("type", "color").put("fill", hex(dr.color))
                is MaterialShapeDrawable -> JSONObject().put("type", "shape")
                    .put("fill", hex(dr.fillColor?.getColorForState(v.drawableState, dr.fillColor!!.defaultColor) ?: 0))
                    .put("stroke", hex(dr.strokeColor?.getColorForState(v.drawableState, dr.strokeColor!!.defaultColor) ?: 0))
                    .put("strokeWidth", dr.strokeWidth / d)
                    .put("radius", dr.shapeAppearanceModel.topLeftCornerSize.getCornerSize(b) / d)
                    .put("inset", insetOf(raw, v))
                is GradientDrawable -> JSONObject().put("type", "gradient")
                    .put("colors", JSONArray(dr.colors?.map { hex(it) } ?: listOfNotNull(dr.color?.getColorForState(v.drawableState, dr.color!!.defaultColor)?.let(::hex))))
                    .put("radius", runCatching { dr.cornerRadius / d }.getOrDefault(0f))
                    .put("oval", dr.shape == GradientDrawable.OVAL)
                    .put("gradientType", dr.gradientType)
                    .put("image", bitmapOf(v) { raw.setBounds(0, 0, v.width, v.height); raw.draw(it) })
                else -> JSONObject().put("type", "image").put("image", bitmapOf(v) { raw.setBounds(0, 0, v.width, v.height); raw.draw(it) })
            }
        }

        /** MaterialButton draws its shape inside an InsetDrawable (vertical touch-target inset). */
        fun insetOf(raw: Drawable, v: View): Float {
            var dr: Drawable? = raw
            while (dr != null) {
                if (dr is InsetDrawable) {
                    val p = android.graphics.Rect(); dr.getPadding(p); return p.top / d
                }
                dr = (dr as? RippleDrawable)?.let { r -> (0 until r.numberOfLayers).firstOrNull { r.getId(it) != android.R.id.mask }?.let { r.getDrawable(it) } }
            }
            return 0f
        }

        fun text(t: TextView, o: JSONObject) {
            val p = t.paint
            val weight = if (Build.VERSION.SDK_INT >= 28) (t.typeface?.weight ?: 400) else if (t.typeface?.isBold == true) 700 else 400
            val style = JSONObject().put("size", t.textSize / d).put("weight", weight)
                .put("letterSpacing", t.letterSpacing.toDouble())
            val lines = JSONArray()
            if (t is Chip) {
                val s = t.text.toString(); val w = p.measureText(s)
                val base = t.height / 2f - (p.descent() + p.ascent()) / 2f
                lines.put(JSONObject().put("t", s).put("x", (t.width - w) / 2f / d).put("b", base / d))
                style.put("color", hex(t.currentTextColor))
            } else if (t.text.isNullOrEmpty() && !t.hint.isNullOrEmpty()) {
                lines.put(JSONObject().put("t", t.hint.toString()).put("x", t.totalPaddingLeft / d).put("b", (t.totalPaddingTop - p.ascent()) / d))
                style.put("color", hex(t.currentHintTextColor))
            } else {
                val l = t.layout ?: return
                for (i in 0 until l.lineCount) {
                    val s = l.text.subSequence(l.getLineStart(i), l.getLineVisibleEnd(i)).toString()
                    if (s.isBlank()) continue
                    // A layout measured wider than the view (e.g. a button inside a sheet that is still animating)
                    // reports a huge line-left offset; fall back to centring the line in the view.
                    var x = t.totalPaddingLeft + l.getLineLeft(i)
                    val lw = l.getLineWidth(i)
                    if (x + lw > t.width) x = (t.width - lw) / 2f
                    lines.put(JSONObject().put("t", s).put("x", x / d)
                        .put("b", (t.totalPaddingTop + l.getLineBaseline(i)) / d))
                }
                style.put("color", hex(t.currentTextColor))
            }
            o.put("text", JSONObject().put("lines", lines).put("style", style))
            // compound drawable on the start side (icons in chips/buttons/labels)
            val cd = t.compoundDrawablesRelative[0] ?: (t as? com.google.android.material.button.MaterialButton)?.icon
            if (cd != null && cd.bounds.width() > 0) {
                val vspace = t.height - t.compoundPaddingTop - t.compoundPaddingBottom
                val dx = t.paddingLeft + cd.bounds.left.toFloat()
                val dy = t.compoundPaddingTop + (vspace - cd.bounds.height()) / 2f
                o.put("icon", icon(cd, dx, dy, cd.bounds.width().toFloat(), cd.bounds.height().toFloat(), null))
            }
        }

        /** Identifies which ic_* vector this is by comparing alpha masks, and samples its rendered colour. */
        fun icon(dr: Drawable, dx: Float, dy: Float, w: Float, h: Float, iv: ImageView?): JSONObject {
            val iw: Int; val ih: Int; val ox: Float; val oy: Float
            if (iv != null) {
                val ib = dr.bounds; val m = FloatArray(9).also { iv.imageMatrix.getValues(it) }
                val sw = ib.width() * m[0]; val sh = ib.height() * m[4]
                iw = sw.toInt().coerceAtLeast(1); ih = sh.toInt().coerceAtLeast(1)
                ox = iv.paddingLeft + m[2]; oy = iv.paddingTop + m[5]
            } else { iw = w.toInt(); ih = h.toInt(); ox = dx; oy = dy }
            val bmp = Bitmap.createBitmap(iw, ih, Bitmap.Config.ARGB_8888)
            val save = dr.bounds.let { android.graphics.Rect(it) }
            dr.setBounds(0, 0, iw, ih); dr.draw(Canvas(bmp)); dr.bounds = save
            val sig = signature(bmp)
            var best = ""; var bestScore = Float.MAX_VALUE
            for ((n, id) in icons) {
                val ref = sigCache.getOrPut(n) {
                    val r = activity.getDrawable(id)!!; val b = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
                    r.setBounds(0, 0, 48, 48); r.draw(Canvas(b)); signature(b)
                }
                val s = sig.indices.sumOf { ((sig[it] - ref[it]) * (sig[it] - ref[it])).toDouble() }.toFloat()
                if (s < bestScore) { bestScore = s; best = n }
            }
            var r = 0L; var g = 0L; var bl = 0L; var n = 0
            val px = IntArray(iw * ih); bmp.getPixels(px, 0, iw, 0, 0, iw, ih)
            for (c in px) if (Color.alpha(c) > 200) { r += Color.red(c); g += Color.green(c); bl += Color.blue(c); n++ }
            val color = if (n == 0) "#FFFFFFFF" else String.format("#FF%02X%02X%02X", r / n, g / n, bl / n)
            val o = JSONObject().put("x", ox / d).put("y", oy / d).put("w", iw / d).put("h", ih / d).put("color", color)
            return if (bestScore < 20f) o.put("name", best).put("score", bestScore.toDouble())
            else o.put("image", save(bmp))
        }

        fun signature(b: Bitmap): FloatArray {
            val s = Bitmap.createScaledBitmap(b, 16, 16, true)
            return FloatArray(256) { Color.alpha(s.getPixel(it % 16, it / 16)) / 255f }
        }

        fun bitmapOf(v: View, draw: (Canvas) -> Unit): String {
            val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            draw(Canvas(b)); return save(b)
        }

        fun save(b: Bitmap): String {
            val f = "img_${imageCount++}.png"
            File(dir, f).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            return f
        }
    }

    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?) = null
    override fun getType(u: Uri): String? = null
    override fun insert(u: Uri, v: ContentValues?): Uri? = null
    override fun delete(u: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0

    companion object {
        const val TAG = "LayoutExporter"
        const val ACTION = "com.example.pulsesense.EXPORT_LAYOUT"
    }
}
