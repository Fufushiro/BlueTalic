package ia.ankherth.bluetalic

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.os.PersistableBundle
import android.text.Editable
import android.text.TextWatcher
import android.view.MotionEvent
import android.view.View
import android.animation.ValueAnimator
import android.view.accessibility.AccessibilityManager
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup

class MainActivity : AppCompatActivity() {

    private lateinit var editTextInput: EditText
    private lateinit var textViewOutput: TextView
    private lateinit var outputPlaceholder: TextView
    private lateinit var buttonCopy: MaterialButton
    private lateinit var clipboardManager: ClipboardManager
    private lateinit var themeToggleGroup: MaterialButtonToggleGroup
    private val animationInterpolator = FastOutSlowInInterpolator()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var copyFeedbackReset: Runnable? = null
    private var announcementRunnable: Runnable? = null
    private var hasOutput = false

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedTheme()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        editTextInput = findViewById(R.id.editTextInput)
        textViewOutput = findViewById(R.id.textViewOutput)
        outputPlaceholder = findViewById(R.id.outputPlaceholder)
        buttonCopy = findViewById(R.id.buttonCopy)
        themeToggleGroup = findViewById(R.id.themeToggleGroup)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        setupSystemBars()
        setupThemeSelector()
        setupFocusOrder()
        setupPressFeedback()
        setupCopyButton()

        editTextInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val output = ItalicConverter.toItalic(s?.toString() ?: "")
                textViewOutput.text = output
                updateOutputState(output.isNotEmpty())
                scheduleOutputAnnouncement()
            }
        })

        updateOutputState(textViewOutput.text.isNotEmpty(), animate = false)
        if (savedInstanceState == null) {
            animateEntrance()
        }
    }

    override fun onDestroy() {
        copyFeedbackReset?.let(buttonCopy::removeCallbacks)
        announcementRunnable?.let(mainHandler::removeCallbacks)
        buttonCopy.animate().cancel()
        textViewOutput.animate().cancel()
        outputPlaceholder.animate().cancel()
        super.onDestroy()
    }

    private fun setupCopyButton() {
        buttonCopy.setOnClickListener {
            copyFeedbackReset?.let(buttonCopy::removeCallbacks)
            val italicText = textViewOutput.text.toString()
            if (italicText.isNotEmpty()) {
                val clip = ClipData.newPlainText(getString(R.string.copy_clip_label), italicText)
                clip.description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
                clipboardManager.setPrimaryClip(clip)
                buttonCopy.setText(R.string.copied)
                buttonCopy.setIconResource(R.drawable.ic_check)
                buttonCopy.contentDescription = getString(R.string.copied_accessibility)
                buttonCopy.animate().cancel()
                buttonCopy.alpha = 0.72f
                buttonCopy.animate()
                    .alpha(1f)
                    .setDuration(CONTENT_TRANSITION_MS)
                    .setInterpolator(animationInterpolator)
                    .start()
                copyFeedbackReset = Runnable {
                    buttonCopy.setText(R.string.copy)
                    buttonCopy.setIconResource(R.drawable.ic_copy)
                    buttonCopy.contentDescription = getString(R.string.copy)
                    copyFeedbackReset = null
                }.also { buttonCopy.postDelayed(it, 1_500L) }
            }
        }
    }

    private fun updateOutputState(isNotEmpty: Boolean, animate: Boolean = true) {
        editTextInput.nextFocusForwardId =
            if (isNotEmpty) R.id.textViewOutput else R.id.buttonCopy
        if (isNotEmpty == hasOutput) {
            buttonCopy.isEnabled = isNotEmpty
            if (!animate) {
                outputPlaceholder.visibility = if (isNotEmpty) View.GONE else View.VISIBLE
                textViewOutput.visibility = if (isNotEmpty) View.VISIBLE else View.INVISIBLE
            }
            return
        }

        hasOutput = isNotEmpty
        buttonCopy.isEnabled = isNotEmpty
        if (animate && ValueAnimator.areAnimatorsEnabled()) {
            buttonCopy.animate().cancel()
            buttonCopy.scaleX = PRESSED_SCALE
            buttonCopy.scaleY = PRESSED_SCALE
            buttonCopy.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(CONTENT_TRANSITION_MS)
                .setInterpolator(animationInterpolator)
                .start()
        }
        if (!animate || !ValueAnimator.areAnimatorsEnabled()) {
            outputPlaceholder.visibility = if (isNotEmpty) View.GONE else View.VISIBLE
            outputPlaceholder.alpha = 1f
            textViewOutput.alpha = 1f
            textViewOutput.visibility = if (isNotEmpty) View.VISIBLE else View.INVISIBLE
            return
        }

        outputPlaceholder.animate().cancel()
        textViewOutput.animate().cancel()
        if (isNotEmpty) {
            textViewOutput.alpha = 0f
            textViewOutput.visibility = View.VISIBLE
            textViewOutput.animate().alpha(1f)
                .setDuration(CONTENT_TRANSITION_MS)
                .setInterpolator(animationInterpolator)
                .start()
            outputPlaceholder.animate().alpha(0f)
                .setDuration(CONTENT_TRANSITION_MS)
                .setInterpolator(animationInterpolator)
                .withEndAction {
                    if (hasOutput) {
                        outputPlaceholder.visibility = View.GONE
                        outputPlaceholder.alpha = 1f
                    }
                }
                .start()
        } else {
            outputPlaceholder.alpha = 0f
            outputPlaceholder.visibility = View.VISIBLE
            outputPlaceholder.animate().alpha(1f)
                .setDuration(CONTENT_TRANSITION_MS)
                .setInterpolator(animationInterpolator)
                .start()
            textViewOutput.animate().alpha(0f)
                .setDuration(CONTENT_TRANSITION_MS)
                .setInterpolator(animationInterpolator)
                .withEndAction {
                    if (!hasOutput) {
                        textViewOutput.visibility = View.INVISIBLE
                        textViewOutput.alpha = 1f
                    }
                }
                .start()
        }
    }

    private fun scheduleOutputAnnouncement() {
        announcementRunnable?.let(mainHandler::removeCallbacks)
        if (textViewOutput.text.isEmpty()) return

        announcementRunnable = Runnable {
            val accessibilityManager =
                getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
            if (accessibilityManager.isEnabled && !isFinishing && !isDestroyed) {
                textViewOutput.announceForAccessibility(
                    getString(R.string.output_accessibility, textViewOutput.text)
                )
            }
            announcementRunnable = null
        }.also { mainHandler.postDelayed(it, ACCESSIBILITY_ANNOUNCEMENT_DELAY_MS) }
    }

    private fun setupFocusOrder() {
        textViewOutput.nextFocusForwardId = R.id.buttonCopy
        buttonCopy.nextFocusForwardId = R.id.themeLight
        findViewById<View>(R.id.themeLight).nextFocusForwardId = R.id.themeDark
        findViewById<View>(R.id.themeDark).nextFocusForwardId = R.id.themeSystem
    }

    private fun setupPressFeedback() {
        listOf(
            buttonCopy,
            findViewById(R.id.themeLight),
            findViewById(R.id.themeDark),
            findViewById(R.id.themeSystem)
        ).forEach { view ->
            view.setOnTouchListener { touchedView, event ->
                if (!ValueAnimator.areAnimatorsEnabled()) return@setOnTouchListener false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> touchedView.animate()
                        .scaleX(PRESSED_SCALE)
                        .scaleY(PRESSED_SCALE)
                        .setDuration(PRESS_ANIMATION_MS)
                        .setInterpolator(animationInterpolator)
                        .start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> touchedView.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(PRESS_ANIMATION_MS)
                        .setInterpolator(animationInterpolator)
                        .start()
                }
                false
            }
        }
    }

    private fun animateEntrance() {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val entranceViews = listOf(
            findViewById<View>(R.id.appTitle),
            findViewById<View>(R.id.inputCard),
            findViewById<View>(R.id.outputCard),
            buttonCopy,
            findViewById<View>(R.id.themeLabel),
            themeToggleGroup
        )
        entranceViews.forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationY = ENTRANCE_TRANSLATION_DP * resources.displayMetrics.density
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(index * ENTRANCE_STAGGER_MS)
                .setDuration(ENTRANCE_ANIMATION_MS)
                .setInterpolator(animationInterpolator)
                .start()
        }
    }

    private fun setupThemeSelector() {
        val preferences = getSharedPreferences(THEME_PREFERENCES, Context.MODE_PRIVATE)
        val theme = preferences.getString(THEME_PREFERENCE_KEY, THEME_SYSTEM) ?: THEME_SYSTEM
        themeToggleGroup.check(
            when (theme) {
                THEME_LIGHT -> R.id.themeLight
                THEME_DARK -> R.id.themeDark
                else -> R.id.themeSystem
            }
        )
        themeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener

            val selectedTheme = when (checkedId) {
                R.id.themeLight -> THEME_LIGHT
                R.id.themeDark -> THEME_DARK
                R.id.themeSystem -> THEME_SYSTEM
                else -> return@addOnButtonCheckedListener
            }
            if (selectedTheme != theme) {
                preferences.edit {
                    putString(THEME_PREFERENCE_KEY, selectedTheme)
                }
                setNightMode(selectedTheme)
            }
        }
    }

    private fun setupSystemBars() {
        val isNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNightMode
            isAppearanceLightNavigationBars = !isNightMode
        }

        val root = findViewById<ScrollView>(R.id.rootLayout)
        val initialLeft = root.paddingLeft
        val initialTop = root.paddingTop
        val initialRight = root.paddingRight
        val initialBottom = root.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val visibleBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            view.setPadding(
                initialLeft + visibleBars.left,
                initialTop + visibleBars.top,
                initialRight + visibleBars.right,
                initialBottom + visibleBars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun applySavedTheme() {
        val theme = getSharedPreferences(THEME_PREFERENCES, Context.MODE_PRIVATE)
            .getString(THEME_PREFERENCE_KEY, THEME_SYSTEM) ?: THEME_SYSTEM
        setNightMode(theme)
    }

    private fun setNightMode(theme: String) {
        AppCompatDelegate.setDefaultNightMode(
            when (theme) {
                THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }

    private companion object {
        const val CONTENT_TRANSITION_MS = 220L
        const val PRESS_ANIMATION_MS = 180L
        const val ENTRANCE_ANIMATION_MS = 220L
        const val ENTRANCE_STAGGER_MS = 55L
        const val ENTRANCE_TRANSLATION_DP = 12f
        const val ACCESSIBILITY_ANNOUNCEMENT_DELAY_MS = 600L
        const val PRESSED_SCALE = 0.97f
        const val THEME_PREFERENCES = "appearance_preferences"
        const val THEME_PREFERENCE_KEY = "theme"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        const val THEME_SYSTEM = "system"
    }
}
