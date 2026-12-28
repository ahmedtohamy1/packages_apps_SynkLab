/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.widget

import android.animation.ValueAnimator
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

/**
 * A float that moves to its target on a spring of the Material 3 Expressive motion scheme, for
 * the parts of Synk Lab that are Views and can't use `MaterialTheme.motionScheme`. It jumps to
 * the target when animations are turned off.
 */
internal class SpringValue(
    initial: Float,
    stiffness: Float = STIFFNESS_FAST,
    dampingRatio: Float = DAMPING_FAST,
    private val onChanged: (Float) -> Unit,
) {
    var value = initial
        private set

    private val animation = SpringAnimation(FloatValueHolder(initial)).apply {
        spring = SpringForce(initial).setStiffness(stiffness).setDampingRatio(dampingRatio)
        minimumVisibleChange = MIN_CHANGE
        addUpdateListener { _, value, _ -> set(value) }
    }

    fun animateTo(target: Float) {
        if (ValueAnimator.areAnimatorsEnabled()) animation.animateToFinalPosition(target)
        else snapTo(target)
    }

    fun snapTo(target: Float) {
        animation.cancel()
        animation.setStartValue(target)
        animation.spring.finalPosition = target
        set(target)
    }

    private fun set(newValue: Float) {
        value = newValue
        onChanged(newValue)
    }

    companion object {
        // Fast spatial: small parts such as buttons, chips and badges. It overshoots.
        const val STIFFNESS_FAST = 800f
        const val DAMPING_FAST = .6f

        // Slow spatial: large parts.
        const val STIFFNESS_SLOW = 200f
        const val DAMPING_SLOW = .8f

        private const val MIN_CHANGE = .002f
    }
}
