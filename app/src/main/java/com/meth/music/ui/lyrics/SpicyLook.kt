package com.meth.music.ui.lyrics

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import com.meth.music.ui.spicy.RenderConfig
import com.meth.music.ui.spicy.ScrollConfig

/**
 * The user's side of the ported renderer: the knobs the reference keeps in its own settings
 * (SpicyLook), persisted here. Everything else stays the reference's default, so the look is one
 * edit away and the maths is untouched.
 *
 * Kept as Compose state so a change redraws the lyrics at once, not on the next song.
 */
object SpicyLook {
    private const val PREF = "spicy_look"
    private const val K_SCALE = "font_scale"
    private const val K_GLOW = "glow"
    private const val K_BLUR = "blur"
    private const val K_SMOOTH = "smooth"
    private const val K_BLOOM = "bloom"
    private const val K_MOTION = "motion"
    private const val K_LETTERS = "letter_all"
    private const val K_BACKGROUND = "background"

    private var state = mutableStateOf(
        Look(
            // The reference's own defaults (its SpicyLook): every letter animates, the scroll
            // springs between lines, glow and blur on, extra word motion off.
            scale = 1f, glow = true, blur = true, smooth = true, bloom = false, motion = false, letters = true, background = true,
        ),
    )

    private data class Look(
        val scale: Float,
        val glow: Boolean,
        val blur: Boolean,
        val smooth: Boolean,
        val bloom: Boolean,
        val motion: Boolean,
        val letters: Boolean,
        /** The reference's Kawarp: the blurred cover drifting behind the lyrics. */
        val background: Boolean,
    )

    /** Font size, 0.85x to 1.3x. */
    val scale: Float get() = state.value.scale
    /** The halo on the sung words. */
    val glow: Boolean get() = state.value.glow
    /** Lines further from the sung one blur out. */
    val blur: Boolean get() = state.value.blur
    /** Spring scrolling instead of a cut to the next line. */
    val smooth: Boolean get() = state.value.smooth
    /** The Bloom look (the reference's other animation set) instead of Spring. */
    val bloom: Boolean get() = state.value.bloom
    /** Extra word motion: sung words grow and lift a little more than the base amount. */
    val motion: Boolean get() = state.value.motion
    /** Animate every letter (the reference's "letter_all"): each letter pops and tilts as the sweep reaches it. */
    val letters: Boolean get() = state.value.letters
    /** The blurred cover drifting behind the lyrics (the reference's Kawarp). */
    val background: Boolean get() = state.value.background

    /** Reads the stored values (once, at start). */
    fun init(context: Context) {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        // Set through the same state object (see SpicyLinePref): replacing it would leave every
        // reader of these knobs subscribed to the old instance, so the switches would not move.
        state.value = Look(
            scale = p.getFloat(K_SCALE, 1f),
            glow = p.getBoolean(K_GLOW, true),
            blur = p.getBoolean(K_BLUR, true),
            smooth = p.getBoolean(K_SMOOTH, true),
            bloom = p.getBoolean(K_BLOOM, false),
            motion = p.getBoolean(K_MOTION, false),
            letters = p.getBoolean(K_LETTERS, true),
            background = p.getBoolean(K_BACKGROUND, true),
        )
    }

    private fun save(context: Context, look: Look) {
        state.value = look
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putFloat(K_SCALE, look.scale)
            .putBoolean(K_GLOW, look.glow)
            .putBoolean(K_BLUR, look.blur)
            .putBoolean(K_SMOOTH, look.smooth)
            .putBoolean(K_BLOOM, look.bloom)
            .putBoolean(K_MOTION, look.motion)
            .putBoolean(K_LETTERS, look.letters)
            .putBoolean(K_BACKGROUND, look.background)
            .apply()
    }

    fun setScale(context: Context, value: Float) = save(context, state.value.copy(scale = value.coerceIn(0.85f, 1.3f)))
    fun setGlow(context: Context, on: Boolean) = save(context, state.value.copy(glow = on))
    fun setBlur(context: Context, on: Boolean) = save(context, state.value.copy(blur = on))
    fun setSmooth(context: Context, on: Boolean) = save(context, state.value.copy(smooth = on))
    fun setBloom(context: Context, on: Boolean) = save(context, state.value.copy(bloom = on))
    fun setMotion(context: Context, on: Boolean) = save(context, state.value.copy(motion = on))
    fun setLetters(context: Context, on: Boolean) = save(context, state.value.copy(letters = on))
    fun setBackground(context: Context, on: Boolean) = save(context, state.value.copy(background = on))

    /** The renderer's own config, built from these values. */
    fun config(): RenderConfig = RenderConfig(
        bloom = bloom,
        glowEnabled = glow,
        distanceBlurEnabled = blur,
        // Subtler word motion: a gentle lift on top of the base amount; the toggle adds a little more.
        wordMotionBoost = if (motion) 1.1f else 0.85f,
        // "Animate every letter": no duration gate, so even a quick word splits into letters.
        letterDurationThresholdMs = if (letters) 0L else 1000L,
        gradientAlphaBright = if (glow) 0.95f else 0.85f,
        scroll = ScrollConfig(smooth = smooth),
    )
}
