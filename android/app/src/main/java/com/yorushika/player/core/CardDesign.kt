package com.yorushika.player.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import kotlin.math.max
import kotlin.math.min

data class CardDesign(
    val title: String,
    val artist: String,
    val text: String,
    val template: Int = 1,
    val aspect: Int = 0,
    val resolution: Int = 1080,
    val font: Int = 0,
    val palette: Int = 0,
    val coverColors: Boolean = false,
    val blur: Int = 0,
    val shift: Float = 0f,
    val emphasis: Int = -1,
    val showDate: Boolean = false,
    val progress: Float? = null,
    val neteaseId: String? = null,
    val showQr: Boolean = false,
    val showRuby: Boolean = true,
) {
    val ratio: Float get() = listOf(3f / 4, 1f, 9f / 16, 16f / 9)[aspect.coerceIn(0, 3)]
}

object CardDesignRenderer {
    fun render(design: CardDesign, cover: Bitmap?, width: Int = design.resolution): Bitmap {
        val height = (width / design.ratio).toInt()
        val canvasBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        val w = 1080f
        val h = height * w / width
        canvas.scale(width / w, width / w)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val sampled = cover?.let {
            val pixel = Bitmap.createScaledBitmap(it, 1, 1, true)
            pixel.getPixel(0, 0).also { _ -> if (pixel !== it) pixel.recycle() }
        } ?: Color.rgb(134, 86, 59)
        val dark = design.palette == 2 || design.template == 2
        val base = when {
            design.coverColors -> sampled
            dark -> Color.rgb(30, 40, 49)
            design.palette == 3 -> Color.rgb(145, 90, 113)
            else -> Color.rgb(241, 233, 220)
        }
        fun blend(a: Int, b: Int, factor: Float) = Color.rgb(
            (Color.red(a) * (1-factor) + Color.red(b)*factor).toInt(),
            (Color.green(a) * (1-factor) + Color.green(b)*factor).toInt(),
            (Color.blue(a) * (1-factor) + Color.blue(b)*factor).toInt())
        val background = blend(base, if (dark) Color.BLACK else Color.WHITE, if (dark) .7f else .8f)
        val container = blend(base, if (dark) Color.BLACK else Color.WHITE, if (dark) .45f else .62f)
        val ink = if (dark) Color.WHITE else Color.rgb(29, 35, 40)
        val accent = blend(base, ink, if (dark) .22f else .42f)
        fun withAlpha(color: Int, alpha: Float): Int =
            Color.argb((alpha.coerceIn(0f, 1f) * 255).toInt(), Color.red(color), Color.green(color), Color.blue(color))

        // 1. 丝绒双色微光背景 + 左上角径向柔光（对齐 PC templates.js compact）
        canvas.drawColor(background)
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w * 0.85f, h,
                intArrayOf(
                    withAlpha(container, if (dark) 0.55f else 0.7f),
                    withAlpha(background, 0f),
                    withAlpha(if (dark) Color.BLACK else container, if (dark) 0.24f else 0.42f),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h, washPaint)
        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                180f, 220f, 720f,
                intArrayOf(withAlpha(accent, if (dark) 0.16f else 0.11f), withAlpha(accent, 0f)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h, bloomPaint)

        if (cover != null && design.template in 2..3) {
            val source = if (design.blur == 0) cover else Bitmap.createScaledBitmap(cover, max(3, 36 / design.blur), max(3, 36 / design.blur), true)
            val side = max(w, h)
            val x = (w-side)*(.5f + .5f*design.shift.coerceIn(-1f,1f))
            canvas.drawBitmap(source, null, RectF(x, (h-side)/2, x+side, (h+side)/2), paint)
            if (source !== cover) source.recycle()
            paint.color = background
            paint.alpha = if (design.template == 2) 205 else 229
            canvas.drawRect(0f,0f,w,h,paint)
            paint.alpha = 255
        }
        val margin = when (design.template) { 0 -> 80f; 4 -> 125f; else -> 88f }
        val landscape = design.aspect == 3
        val coverSize = when (design.template) { 0 -> 152f; 4 -> 140f; 3 -> 280f; else -> 220f }.coerceAtMost(h*.36f)
        if (cover != null) {
            val rect = RectF(margin, margin, margin+coverSize, margin+coverSize)
            val corner = 28f
            // 柔和封面阴影
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(if (dark) 95 else 48, 0, 0, 0)
                setShadowLayer(36f, 0f, 14f, Color.argb(if (dark) 110 else 58, 0, 0, 0))
            }
            canvas.drawRoundRect(rect, corner, corner, shadowPaint)
            // 圆角裁剪中心正方形封面（对齐 PC drawCoverCard）
            val size = min(cover.width, cover.height)
            val src = android.graphics.Rect((cover.width-size)/2,(cover.height-size)/2,(cover.width+size)/2,(cover.height+size)/2)
            val clipPath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(cover, src, rect, paint)
            canvas.restore()
        }
        val typeface = when(design.font) { 1 -> Typeface.SANS_SERIF; 2 -> Typeface.MONOSPACE; 3 -> Typeface.create("cursive",Typeface.NORMAL); else -> Typeface.SERIF }
        fun layout(text: CharSequence, fontSize: Float, width: Float, color: Int, bold: Boolean = false): StaticLayout {
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = fontSize; this.color = color; this.typeface = Typeface.create(typeface, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            return StaticLayout.Builder.obtain(text,0,text.length,textPaint,width.toInt().coerceAtLeast(1))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).setLineSpacing(0f,1.22f).build()
        }
        fun draw(value: StaticLayout,x: Float,y: Float) {
            canvas.save(); canvas.translate(x,y); value.draw(canvas); canvas.restore()
        }
        val tx = if (cover != null) margin+coverSize+36 else margin
        val headerWidth = w-tx-margin
        val heading = layout(design.title, if(landscape) 36f else 46f, headerWidth, ink, true)
        val artistLayout = layout(design.artist, 30f, headerWidth, withAlpha(ink, 0.65f))
        val headHeight = heading.height + 10f + artistLayout.height
        val titleTop = if (cover != null) margin + (coverSize - headHeight) / 2f else margin
        draw(heading, tx, titleTop)
        draw(artistLayout, tx, titleTop + heading.height + 10f)

        val top = if (landscape) margin+coverSize+36 else margin+max(coverSize, headHeight)+64f
        val bottom = h-margin-if(design.showQr && design.neteaseId != null) 136 else 72
        val lines = design.text.lines().filter{it.isNotBlank()}.ifEmpty{listOf(" ")}
        val bodyWidth = w-2*margin
        val hasFocus = design.emphasis in lines.indices
        var fontSize = if (landscape) 38f else 54f
        fun blocks() = lines.mapIndexed { index,line ->
            val isFocus = index == design.emphasis
            val lineColor = when {
                !hasFocus -> ink
                isFocus -> accent
                else -> withAlpha(ink, 0.36f)
            }
            layout(CardRuby.styled(line, design.showRuby), fontSize, bodyWidth, lineColor, bold = true)
        }
        var values = blocks()
        val lineGap = fontSize * 0.44f
        while (fontSize > 12f && values.sumOf { it.height }.toFloat() + lineGap * (values.size - 1).coerceAtLeast(0) > bottom - top) {
            fontSize *= .88f; values = blocks()
        }
        canvas.save()
        canvas.clipRect(margin, top, w-margin, bottom)
        var y = top
        val actualGap = fontSize * 0.44f
        for (value in values) { draw(value, margin, y); y += value.height + actualGap }
        canvas.restore()

        if (design.progress != null) {
            val barY = h - margin - 46f
            val barH = 6f
            paint.color = withAlpha(accent, 0.24f)
            canvas.drawRoundRect(RectF(margin, barY, w - margin, barY + barH), barH / 2, barH / 2, paint)
            paint.color = accent
            canvas.drawRoundRect(RectF(margin, barY, margin + bodyWidth * design.progress.coerceIn(0f, 1f), barY + barH), barH / 2, barH / 2, paint)
        }
        val footer = if (design.showDate) java.time.LocalDate.now().toString() + " · Yorushika Player" else "Yorushika Player"
        draw(layout(footer, 24f, w - 2 * margin - 120, withAlpha(ink, 0.56f)), margin, h - margin - 24f)
        val id=design.neteaseId
        if(design.showQr && id?.matches(Regex("[0-9]+"))==true){
            val matrix=MultiFormatWriter().encode("https://music.163.com/song?id=$id",BarcodeFormat.QR_CODE,100,100)
            val l=w-margin-108; val t=h-margin-120
            paint.color=Color.WHITE;canvas.drawRect(l,t,l+108,t+108,paint)
            paint.color=Color.BLACK
            for(x in 0 until matrix.width) for(j in 0 until matrix.height) if(matrix[x,j]) canvas.drawRect(l+x+4,t+j+4,l+x+5,t+j+5,paint)
        }
        return canvasBitmap
    }
}

object CardRuby {
    private val pattern=Regex("""[｜|]《|[｜|]([^｜|《》\n]{1,20})《([^《》\n]{1,30})》|\{([^{}|\n]{1,20})\|([^{}|\n]{1,30})\}|([\p{IsHan}々〆ヵヶ]{1,20})《([\p{IsHiragana}\p{IsKatakana}ー]{1,30})》""")
    fun styled(value:String,visible:Boolean):CharSequence{
        val out=android.text.SpannableStringBuilder()
        var at=0
        pattern.findAll(value).forEach{match->
            out.append(value.substring(at,match.range.first))
            val pair=listOf(1,3,5).firstOrNull{match.groups[it]!=null}
            if(pair==null)out.append("《")
            else{
                out.append(match.groupValues[pair])
                val ruby=match.groupValues[pair+1].trim()
                if(visible&&ruby.isNotEmpty()){
                    val start=out.length;out.append(ruby)
                    out.setSpan(android.text.style.RelativeSizeSpan(.58f),start,out.length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    out.setSpan(android.text.style.SuperscriptSpan(),start,out.length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            at=match.range.last+1
        }
        out.append(value.substring(at));return out
    }
}
