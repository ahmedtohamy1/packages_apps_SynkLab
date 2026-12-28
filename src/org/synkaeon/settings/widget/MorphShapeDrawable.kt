/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.widget

import android.content.res.ColorStateList
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.android.settings.R
import org.xmlpull.v1.XmlPullParser

/** The Material shapes Synk Lab uses, in the order of the `morphShape` attribute. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun materialShape(index: Int): RoundedPolygon = when (index) {
    1 -> MaterialShapes.Cookie4Sided
    2 -> MaterialShapes.Cookie6Sided
    3 -> MaterialShapes.Cookie7Sided
    4 -> MaterialShapes.Cookie9Sided
    5 -> MaterialShapes.Cookie12Sided
    6 -> MaterialShapes.Clover4Leaf
    7 -> MaterialShapes.Sunny
    8 -> MaterialShapes.Pentagon
    else -> MaterialShapes.Circle
}

/**
 * The badge behind a category icon: a Material shape that morphs into a circle and turns while
 * its row is pressed. Made for drawable XML, as a layer below the icon.
 */
class MorphShapeDrawable() : Drawable() {

    /** A badge that takes the size of its view. */
    constructor(color: Int, shape: Int) : this() {
        paint.color = color
        morph = Morph(materialShape(shape), materialShape(0))
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val matrix = Matrix()
    private var morph = Morph(materialShape(0), materialShape(0))
    private var width = -1
    private var height = -1
    private val press = SpringValue(0f) { invalidateSelf() }

    override fun inflate(
        r: Resources, parser: XmlPullParser, attrs: AttributeSet, theme: Resources.Theme?,
    ) {
        super.inflate(r, parser, attrs, theme)
        val a = theme?.obtainStyledAttributes(attrs, R.styleable.MorphShapeDrawable, 0, 0)
            ?: r.obtainAttributes(attrs, R.styleable.MorphShapeDrawable)
        try {
            paint.color = a.getColor(R.styleable.MorphShapeDrawable_android_color, 0)
            width = a.getDimensionPixelSize(R.styleable.MorphShapeDrawable_android_width, -1)
            height = a.getDimensionPixelSize(R.styleable.MorphShapeDrawable_android_height, -1)
            morph = Morph(
                materialShape(a.getInt(R.styleable.MorphShapeDrawable_morphShape, 0)),
                materialShape(0),
            )
        } finally {
            a.recycle()
        }
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        // The spring overshoots, the morph only takes 0 to 1.
        morph.toPath(press.value.coerceIn(0f, 1f), path)
        matrix.setScale(b.width().toFloat(), b.height().toFloat())
        matrix.postTranslate(b.left.toFloat(), b.top.toFloat())
        matrix.postRotate(press.value * PRESS_ROTATION, b.exactCenterX(), b.exactCenterY())
        path.transform(matrix)
        canvas.drawPath(path, paint)
    }

    override fun isStateful() = true

    override fun onStateChange(state: IntArray): Boolean {
        press.animateTo(if (android.R.attr.state_pressed in state) 1f else 0f)
        return false
    }

    override fun getIntrinsicWidth() = width

    override fun getIntrinsicHeight() = height

    override fun setTintList(tint: ColorStateList?) = Unit

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    private companion object {
        const val PRESS_ROTATION = 45f
    }
}
