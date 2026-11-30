package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.R
import com.example.model.BrandCustomization
import com.example.model.PosterTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PosterExporter {

    private const val DEFAULT_WIDTH = 1080
    private const val DEFAULT_HEIGHT = 1440

    fun dimensionsForSize(posterSize: String): Pair<Int, Int> = when {
        posterSize.contains("Square", ignoreCase = true) || posterSize.contains("1:1") -> 1080 to 1080
        posterSize.contains("Story", ignoreCase = true) || posterSize.contains("9:16") -> 1080 to 1920
        posterSize.contains("Facebook", ignoreCase = true) || posterSize.contains("16:9") -> 1280 to 720
        else -> DEFAULT_WIDTH to DEFAULT_HEIGHT
    }

    private fun accentColorHexForTheme(colorThemeId: String): String = when (colorThemeId) {
        "warm_caramel" -> "#E5A93C"
        "velvet_crimson" -> "#C0392B"
        "royal_coffee" -> "#E6C280"
        else -> "#D4AF37"
    }

    private fun lightAccentColorHexForTheme(colorThemeId: String): String = when (colorThemeId) {
        "warm_caramel" -> "#F7CA6B"
        "velvet_crimson" -> "#E76F61"
        "royal_coffee" -> "#F5DFB0"
        else -> "#F3D37A"
    }

    suspend fun loadProductBitmap(context: Context, imageUrl: String): Bitmap? =
        withContext(Dispatchers.IO) {
            if (!imageUrl.startsWith("https://", ignoreCase = true) &&
                !imageUrl.startsWith("content://", ignoreCase = true)
            ) return@withContext null
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val drawable = result.drawable
                    if (drawable is android.graphics.drawable.BitmapDrawable) {
                        drawable.bitmap
                    } else {
                        val w = drawable.intrinsicWidth.coerceAtLeast(1)
                        val h = drawable.intrinsicHeight.coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val c = Canvas(bmp)
                        drawable.setBounds(0, 0, w, h)
                        drawable.draw(c)
                        bmp
                    }
                } else {
                    null
                }
            }.getOrNull()
        }

    suspend fun renderPosterBitmapAsync(
        context: Context,
        template: PosterTemplate,
        categoryLabel: String,
        productName: String,
        price: String,
        offerBadge: String,
        headline: String,
        subheadline: String,
        footerCta: String,
        productImage: Bitmap? = null,
        brandCustomization: BrandCustomization = BrandCustomization(),
        posterSize: String = "3:4"
    ): Bitmap = withContext(Dispatchers.Default) {
        renderPosterBitmap(
            context = context,
            template = template,
            categoryLabel = categoryLabel,
            productName = productName,
            price = price,
            offerBadge = offerBadge,
            headline = headline,
            subheadline = subheadline,
            footerCta = footerCta,
            productImage = productImage,
            brandCustomization = brandCustomization,
            posterSize = posterSize
        )
    }

    fun renderPosterBitmap(
        context: Context,
        template: PosterTemplate,
        categoryLabel: String,
        productName: String,
        price: String,
        offerBadge: String,
        headline: String,
        subheadline: String,
        footerCta: String,
        productImage: Bitmap? = null,
        brandCustomization: BrandCustomization = BrandCustomization(),
        posterSize: String = "3:4"
    ): Bitmap {
        val (width, height) = dimensionsForSize(posterSize)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val playfairTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.playfair_display)
        }.getOrNull() ?: Typeface.SERIF

        val jakartaTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.SANS_SERIF

        val accentHex = accentColorHexForTheme(brandCustomization.colorThemeId)
        val lightAccentHex = lightAccentColorHexForTheme(brandCustomization.colorThemeId)
        val accentColor = Color.parseColor(accentHex)
        val lightAccentColor = Color.parseColor(lightAccentHex)
        val isLandscape = width > height
        val scaleY = height.toFloat() / DEFAULT_HEIGHT.toFloat()

        // 1. Background image or gradient
        when (template) {
            PosterTemplate.VELVET_GOLD -> {
                drawCenterCroppedDrawable(context, canvas, R.drawable.img_poster_velvet, width, height)
                val scrim = Paint().apply {
                    color = Color.argb(145, 18, 9, 5)
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrim)
            }
            PosterTemplate.WARM_CARAMEL -> {
                drawCenterCroppedDrawable(context, canvas, R.drawable.img_poster_warm_gold, width, height)
                val scrim = Paint().apply {
                    color = Color.argb(165, 24, 12, 7)
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrim)
            }
            PosterTemplate.ESPRESSO_ROYAL -> {
                val bgPaint = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        intArrayOf(
                            Color.parseColor("#140B07"),
                            Color.parseColor("#2B1A12"),
                            Color.parseColor("#1A0E08")
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            }
        }

        // 2. Luxury double border
        val marginOuter = if (isLandscape) 26f else 42f
        val marginInner = if (isLandscape) 40f else 62f
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = accentColor
        }
        canvas.drawRoundRect(
            RectF(marginOuter, marginOuter, width - marginOuter, height - marginOuter),
            36f,
            36f,
            outerBorder
        )

        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(145, Color.red(lightAccentColor), Color.green(lightAccentColor), Color.blue(lightAccentColor))
        }
        canvas.drawRoundRect(
            RectF(marginInner, marginInner, width - marginInner, height - marginInner),
            28f,
            28f,
            innerBorder
        )

        // Optional logo emblem
        var headerStartY = (135f * scaleY).coerceIn(88f, 175f)
        if (brandCustomization.showLogoOnPosters) {
            val logoBmp = runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.ic_magic_brew_logo)
            }.getOrNull()
            if (logoBmp != null && !isLandscape) {
                val logoSize = (78f * scaleY).coerceIn(58f, 88f)
                val logoTop = (74f * scaleY).coerceIn(54f, 96f)
                val logoRect = RectF(
                    (width - logoSize) / 2f,
                    logoTop,
                    (width + logoSize) / 2f,
                    logoTop + logoSize
                )
                drawCircularBitmap(canvas, logoBmp, logoRect)
                logoBmp.recycle()
                headerStartY = logoTop + logoSize + 40f
            } else {
                logoBmp?.recycle()
            }
        }

        // 3. Brand Header
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lightAccentColor
            textSize = if (isLandscape) 26f else 34f
            letterSpacing = 0.14f
            typeface = Typeface.create(jakartaTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            brandCustomization.cafeName.ifBlank { "Magic Brew Cafe & More" }.uppercase(),
            width / 2f,
            headerStartY,
            brandPaint
        )

        val taglinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D7C2AD")
            textSize = if (isLandscape) 20f else 26f
            typeface = Typeface.create(playfairTypeface, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        val taglineY = headerStartY + if (isLandscape) 28f else 44f
        canvas.drawText(
            "• ${brandCustomization.tagline.ifBlank { "Brewed with magic" }} •",
            width / 2f,
            taglineY,
            taglinePaint
        )

        // 4. Category + Offer Pill
        val badgeText = offerBadge.ifBlank { categoryLabel.ifBlank { brandCustomization.defaultOfferText.ifBlank { "CAFE SPECIAL" } } }.uppercase()
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#140B07")
            textSize = if (isLandscape) 22f else 28f
            typeface = Typeface.create(jakartaTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val measuredBadgeW = badgeTextPaint.measureText(badgeText).coerceAtMost(width - 220f)
        val pillWidth = (measuredBadgeW + 90f).coerceAtLeast(260f)
        val pillTop = taglineY + (if (isLandscape) 22f else 42f * scaleY).coerceIn(20f, 64f)
        val pillHeight = if (isLandscape) 46f else 68f
        val pillRect = RectF(
            (width - pillWidth) / 2f,
            pillTop,
            (width + pillWidth) / 2f,
            pillTop + pillHeight
        )
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
                lightAccentColor,
                accentColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, pillPaint)
        canvas.drawText(badgeText, width / 2f, pillRect.centerY() + (badgeTextPaint.textSize * 0.34f), badgeTextPaint)

        // 5. Main Headline (multi-line StaticLayout)
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF6E8")
            textSize = when {
                isLandscape -> 42f
                productImage != null -> (58f * scaleY).coerceIn(48f, 68f)
                else -> (68f * scaleY).coerceIn(54f, 78f)
            }
            typeface = Typeface.create(playfairTypeface, Typeface.BOLD)
        }
        val safeHeadline = headline.ifBlank { productName.ifBlank { "Crafted Fresh Daily" } }
        val headlineLayout = StaticLayout.Builder
            .obtain(safeHeadline, 0, safeHeadline.length, headlinePaint, width - 190)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.05f)
            .setMaxLines(2)
            .build()

        val headlineY = pillRect.bottom + if (isLandscape) 18f else 36f * scaleY.coerceAtLeast(0.75f)
        canvas.save()
        canvas.translate(95f, headlineY)
        headlineLayout.draw(canvas)
        canvas.restore()

        var cursorY = headlineY + headlineLayout.height + if (isLandscape) 14f else 24f

        val footerHeight = if (isLandscape) 64f else 90f
        val footerTop = height - (if (isLandscape) 54f else 105f) - footerHeight
        val maxContentBottom = footerTop - 24f

        // Optional synced/reference product photo inside a gold-framed rounded showcase
        if (productImage != null && !isLandscape) {
            val photoSize = (220f * scaleY).coerceIn(145f, 250f)
            if (cursorY + photoSize + 190f < maxContentBottom) {
                val photoLeft = (width - photoSize) / 2f
                val photoRect = RectF(photoLeft, cursorY, photoLeft + photoSize, cursorY + photoSize)
                drawRoundedProductBitmap(canvas, productImage, photoRect, 28f)
                val photoStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = accentColor
                }
                canvas.drawRoundRect(photoRect, 28f, 28f, photoStroke)
                cursorY += photoSize + 22f
            }
        }

        // 6. Product + Price Showcase Card
        val showCard = productName.isNotBlank() && !productName.equals(safeHeadline, ignoreCase = true) || price.isNotBlank()
        if (showCard && cursorY + 120f < maxContentBottom) {
            val cardHeight = when {
                isLandscape && price.isNotBlank() -> 118f
                isLandscape -> 82f
                price.isNotBlank() -> 210f
                else -> 150f
            }.coerceAtMost((maxContentBottom - cursorY).coerceAtLeast(80f))

            val cardRect = RectF(110f, cursorY, width - 110f, cursorY + cardHeight)
            val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(220, 35, 20, 13)
            }
            canvas.drawRoundRect(cardRect, 28f, 28f, cardBg)
            val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = accentColor
            }
            canvas.drawRoundRect(cardRect, 28f, 28f, cardStroke)

            if (categoryLabel.isNotBlank() && !isLandscape) {
                val catLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E08E45")
                    textSize = 24f
                    typeface = Typeface.create(jakartaTypeface, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(categoryLabel.uppercase(), width / 2f, cursorY + 46f, catLabelPaint)
            }

            val prodPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFF6E8")
                textSize = if (isLandscape) 30f else 38f
                typeface = Typeface.create(jakartaTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val prodY = if (isLandscape) cursorY + 46f else cursorY + 102f
            canvas.drawText(productName.ifBlank { brandCustomization.cafeName }, width / 2f, prodY, prodPaint)

            if (price.isNotBlank()) {
                val pricePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = lightAccentColor
                    textSize = if (isLandscape) 38f else 56f
                    typeface = Typeface.create(playfairTypeface, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val priceY = if (isLandscape) cursorY + 96f else cursorY + 178f
                canvas.drawText(price, width / 2f, priceY, pricePaint)
            }
            cursorY = cardRect.bottom + 24f
        }

        // 7. Subheadline
        if (subheadline.isNotBlank() && cursorY + 50f < maxContentBottom) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E8D6C3")
                textSize = if (isLandscape) 24f else 30f
                typeface = Typeface.create(jakartaTypeface, Typeface.NORMAL)
            }
            val subLayout = StaticLayout.Builder
                .obtain(subheadline, 0, subheadline.length, subPaint, width - 200)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(5f, 1.15f)
                .setMaxLines(if (isLandscape) 1 else 2)
                .build()
            canvas.save()
            canvas.translate(100f, cursorY.coerceAtMost(maxContentBottom - subLayout.height))
            subLayout.draw(canvas)
            canvas.restore()
        }

        // 8. Footer CTA Bar
        val footerRect = RectF(130f, footerTop, width - 130f, footerTop + footerHeight)
        val footerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }
        canvas.drawRoundRect(footerRect, 24f, 24f, footerBg)
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#140B07")
            textSize = if (isLandscape) 24f else 28f
            typeface = Typeface.create(jakartaTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val safeCta = footerCta.ifBlank { brandCustomization.defaultFooterCta.ifBlank { "Visit Magic Brew Cafe & More Today!" } }
        canvas.drawText(safeCta, width / 2f, footerRect.centerY() + (footerPaint.textSize * 0.34f), footerPaint)

        return bitmap
    }

    private fun drawCircularBitmap(canvas: Canvas, src: Bitmap, dest: RectF) {
        val saveCount = canvas.save()
        val path = Path().apply {
            addOval(dest, Path.Direction.CW)
        }
        canvas.clipPath(path)
        canvas.drawBitmap(src, Rect(0, 0, src.width, src.height), dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restoreToCount(saveCount)
    }

    private fun drawRoundedProductBitmap(canvas: Canvas, src: Bitmap, dest: RectF, radius: Float) {
        val saveCount = canvas.save()
        val path = Path().apply {
            addRoundRect(dest, radius, radius, Path.Direction.CW)
        }
        canvas.clipPath(path)
        val scale = maxOf(
            dest.width() / src.width.toFloat(),
            dest.height() / src.height.toFloat()
        )
        val scaledW = src.width * scale
        val scaledH = src.height * scale
        val left = dest.left + (dest.width() - scaledW) / 2f
        val top = dest.top + (dest.height() - scaledH) / 2f
        val target = RectF(left, top, left + scaledW, top + scaledH)
        canvas.drawBitmap(src, Rect(0, 0, src.width, src.height), target, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restoreToCount(saveCount)
    }

    private fun drawCenterCroppedDrawable(canvasWidth: Int, canvasHeight: Int, canvas: Canvas, raw: Bitmap) {
        val scale = maxOf(
            canvasWidth.toFloat() / raw.width.toFloat(),
            canvasHeight.toFloat() / raw.height.toFloat()
        )
        val scaledW = raw.width * scale
        val scaledH = raw.height * scale
        val left = (canvasWidth - scaledW) / 2f
        val top = (canvasHeight - scaledH) / 2f
        val dest = RectF(left, top, left + scaledW, top + scaledH)
        canvas.drawBitmap(raw, Rect(0, 0, raw.width, raw.height), dest, null)
    }

    private fun drawCenterCroppedDrawable(context: Context, canvas: Canvas, resId: Int, canvasWidth: Int, canvasHeight: Int) {
        val raw = BitmapFactory.decodeResource(context.resources, resId) ?: return
        drawCenterCroppedDrawable(canvasWidth, canvasHeight, canvas, raw)
        raw.recycle()
    }

    suspend fun savePosterToGallery(context: Context, bitmap: Bitmap): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val filename = "MagicBrew_Poster_${System.currentTimeMillis()}.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MagicBrew")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Unable to create MediaStore entry")
                    try {
                        resolver.openOutputStream(uri)?.use { stream ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                        } ?: error("Unable to open output stream")
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        uri
                    } catch (e: Throwable) {
                        runCatching { resolver.delete(uri, null, null) }
                        throw e
                    }
                } else {
                    val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "MagicBrew")
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, filename)
                    FileOutputStream(file).use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    }
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            }
        }

    suspend fun getShareablePosterUri(context: Context, bitmap: Bitmap): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.cacheDir, "posters")
                if (!cacheDir.exists()) cacheDir.mkdirs()
                val file = File(cacheDir, "magic_brew_share_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }
}
