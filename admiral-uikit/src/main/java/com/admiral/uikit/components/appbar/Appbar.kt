package com.admiral.uikit.components.appbar

import android.content.Context
import android.content.res.TypedArray
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.Menu
import android.view.MenuInflater
import android.view.View
import android.widget.LinearLayout
import androidx.annotation.ColorRes
import androidx.annotation.MenuRes
import androidx.appcompat.view.ContextThemeWrapper
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.content.res.use
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.admiral.themes.ColorPaletteEnum
import com.admiral.themes.ColorPaletteEnum.Companion.colorResToToken
import com.admiral.themes.Theme
import com.admiral.themes.ThemeManager
import com.admiral.themes.ThemeObserver
import com.admiral.uikit.R
import com.admiral.uikit.components.button.Button
import com.admiral.uikit.components.cell.unit.IconCellUnit
import com.admiral.uikit.components.text.TextView
import com.admiral.uikit.components.textfield.TextFieldSearch
import com.admiral.uikit.core.components.appbar.AppbarSize
import com.admiral.uikit.core.components.appbar.AppbarType
import com.admiral.uikit.core.components.button.ButtonSize
import com.admiral.uikit.core.components.button.ButtonStyle
import com.admiral.uikit.core.ext.withAlpha
import com.admiral.uikit.core.foundation.ColorState
import com.admiral.uikit.ext.colorStateList
import com.admiral.uikit.ext.colored
import com.admiral.uikit.ext.dpToPx
import com.admiral.uikit.ext.drawable
import com.admiral.uikit.ext.getColorOrNull
import com.admiral.uikit.ext.getIntOrNull
import com.admiral.uikit.ext.parseAttrs
import com.admiral.uikit.ext.setMargins
import kotlinx.coroutines.flow.StateFlow

class Appbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : Toolbar(ContextThemeWrapper(context, R.style.Widget_AppCompat_Toolbar), attrs, defStyleAttr),
    ThemeObserver {

    /**
     * Color of background from the palette for the normal enabled state.
     */
    var backgroundColorNormalEnabledPalette: ColorPaletteEnum? = null
        set(value) {
            field = value
            invalidateBackground()
        }

    /**
     * Container fot the title text and menu text.
     */
    private val endContainer: LinearLayout = LinearLayout(context).apply {
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }

        setMargins(
            right = MARGIN_VIEWS_CONTAINER_RIGHT
        )

        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
        dividerDrawable =
            ContextCompat.getDrawable(context, R.drawable.admiral_devider_space_horizontal_8dp)
    }

    /**
     * Container fot the title text and menu text.
     */
    private val startContainer: LinearLayout = LinearLayout(context).apply {
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }

        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
        dividerDrawable =
            ContextCompat.getDrawable(context, R.drawable.admiral_devider_space_horizontal_8dp)
    }

    /**
     * Container fot the edit text and icons.
     */
    private val searchContainer: LinearLayout = LinearLayout(context).apply {
        layoutParams =
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        gravity = Gravity.CENTER
    }

    /**
     * TextView shown at the middle of the app bar.
     */
    private val textViewTitle = TextView(context).apply {
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        ellipsize = TextUtils.TruncateAt.END
        title = ""
    }

    /**
     * TextView shown at the right of the app bar.
     */
    val buttonMenu = Button(context).apply {
        buttonSize = ButtonSize.Small
        buttonStyle = ButtonStyle.Ghost
        layoutParams =
            LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        visibility = View.GONE
    }

    /**
     * Gravity of the Title text view.
     */
    var textViewTitleGravity = Gravity.CENTER_HORIZONTAL
        set(value) {
            field = value
            textViewTitle.layoutParams = textViewTitle.layoutParams.apply {
                (this as LayoutParams).gravity = value
            }
        }

    /**
     * Alignment of the Title text view.
     */
    var textViewTitleAlignment = TEXT_ALIGNMENT_CENTER
        set(value) {
            field = value
            textViewTitle.textAlignment = value
        }

    var appbarType: AppbarType = AppbarType.NORMAL
        set(value) {
            field = value
            invalidateType()
        }

    @ColorRes
    var titleTextColor: Int? = null
        set(value) {
            field = value
            invalidateTitleTextColor()
        }

    var titleText: String? = null
        set(value) {
            field = value
            textViewTitle.text = value
        }
        get() {
            return textViewTitle.text.toString()
        }

    var titleMaxLines: Int = Int.MAX_VALUE
        set(value) {
            field = value
            textViewTitle.maxLines = titleMaxLines
        }

    @ColorRes
    var menuTextColor: Int? = null
        set(value) {
            field = value
            invalidateMenuTextColor()
        }

    var menuText: String? = null
        set(value) {
            field = value
            val hasText = value?.isEmpty() == false
            if (hasText) {
                buttonMenu.text = value
                if (buttonMenu.parent == null) {
                    addViewEnd(buttonMenu)
                }
                buttonMenu.isVisible = true
            } else {
                if (buttonMenu.parent != null) {
                    endContainer.removeView(buttonMenu)
                }
            }
        }
        get() {
            return if (buttonMenu.parent != null) {
                buttonMenu.text.toString()
            } else {
                ""
            }
        }

    /**
     * Handle is [buttonMenu] enabled or not.
     * Can be set via xml attribute.
     */
    var isMenuEnabled: Boolean = true
        set(value) {
            field = value
            buttonMenu.isEnabled = value
        }

    /**
     * Handle is [buttonMenu] visibility.
     * Can be set via xml attribute.
     */
    var isMenuVisible: Boolean = true
        set(value) {
            field = value
            buttonMenu.isVisible = value
        }

    /**
     * Listener to detect menu click.
     */
    var onMenuClickListener: OnClickListener? = null
        set(value) {
            field = value
            buttonMenu.setOnClickListener {
                value?.onClick(it)
            }
        }

    var size = AppbarSize.SMALL
        set(value) {
            field = value
            invalidateSize()
        }

    /**
     * Colors for back button tint.
     * In case state is null, the selected color theme will be used.
     */
    @ColorRes
    var backButtonColor: Int? = null
        set(value) {
            field = value
            invalidateBackButtonTintColors()
        }

    /**
     * Colors for back button tint from [ColorPaletteEnum].
     * In case state is null, the selected color theme will be used.
     */
    var iconTintColorNormalEnabledPalette: ColorPaletteEnum? = null
        set(value) {
            field = value
            invalidateBackButtonTintColors()
        }

    /**
     * Drawable for back button icon.
     * In case state is null, default drawable will be used.
     */
    var backButtonIcon: Drawable? = null
        set(value) {
            field = value
            invalidateBackButtonIcon()
        }

    /**
     * Drawable for back button icon.
     * In case state is null, default drawable will be used.
     */
    var isBackButtonEnabled: Boolean = true
        set(value) {
            field = value
            invalidateBackButtonIcon()
        }

    /**
     * Edit text shown at the middle of the app bar.
     */
    private val textFieldSearch = TextFieldSearch(context).apply {
        layoutParams = LinearLayout.LayoutParams(0, EDIT_TEXT_HEIGHT.dpToPx(context), 1f)
        setMargins(0, EDIT_TEXT_MARGIN, 0, 0)
    }

    /**
     * Icon shown at the beginning of the app bar.
     */
    val iconStart = IconCellUnit(context).apply {
        layoutParams = LayoutParams(ICONS_SIZE.dpToPx(context), ICONS_SIZE.dpToPx(context))
        setMargins(0, EDIT_TEXT_MARGIN, 0, 0)
    }

    /**
     * Trailing action shared by NORMAL and SEARCH. Set iconEnd.icon to null to hide it.
     * Configure iconTintColors, isEnabled and the click listener directly on this view.
     */
    val iconEnd = IconCellUnit(context).apply {
        val size = ICONS_SIZE.dpToPx(context)
        layoutParams = LinearLayout.LayoutParams(size, size).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    var editTextDrawableStart: Drawable? = null
        set(value) {
            field = value
            textFieldSearch.drawableStart = value
        }

    @ColorRes
    var editTextTextColor: Int? = null
        set(value) {
            field = value
            invalidateEditTextColors()
        }

    @ColorRes
    var hintTextColor: Int? = null
        set(value) {
            field = value
            invalidateEditTextColors()
        }

    var editTextText: String? = null
        set(value) {
            field = value
            textFieldSearch.editText?.setText(value)
        }
        get() {
            return textFieldSearch.editText?.editableText.toString()
        }

    var hintText: String? = null
        set(value) {
            field = value
            textFieldSearch.hint = value
        }
        get() {
            return textFieldSearch.hint.toString()
        }

    /**
     * Listener to detect text changing.
     */
    var onTextChangeListener: OnTextChangeListener? = null
        set(value) {
            field = value
            textFieldSearch.onTextChangeListener = object : TextFieldSearch.OnTextChangeListener {
                override fun onTextChanged(
                    text: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    value?.onTextChanged(
                        text = text,
                        start = start,
                        before = before,
                        count = count
                    )
                }
            }
        }

    /**
     * StateFlow for text input changes
     */
    val textFlow: StateFlow<String?>
        get() = textFieldSearch.textFlow

    /**
     * Color state for icons.
     * States: normal, disabled, pressed.
     * In case state is null, the selected color theme will be used.
     */
    var iconsTintColor: ColorState? = null
        set(value) {
            field = value
            invalidateIconsColors()
        }

    init {
        searchContainer.addView(iconStart)
        searchContainer.addView(textFieldSearch)

        parseAttrs(attrs, R.styleable.Appbar).use {
            appbarType = AppbarType.from(it.getInt(R.styleable.Appbar_admiralAppbarType, 0))

            titleTextColor = it.getColorOrNull(R.styleable.Appbar_admiralTitleColorNormalEnabled)
            menuTextColor = it.getColorOrNull(R.styleable.Appbar_admiralMenuTextColorNormalEnabled)

            val styleIndex = it.getInt(R.styleable.Appbar_admiralAppbarSize, 1)

            size = when (styleIndex) {
                0 -> AppbarSize.BIG
                1 -> AppbarSize.SMALL
                else -> AppbarSize.SMALL
            }

            titleText = it.getString(R.styleable.Appbar_admiralTitleText) ?: " "
            menuText = it.getString(R.styleable.Appbar_admiralMenuText) ?: ""
            isMenuEnabled = it.getBoolean(R.styleable.Appbar_admiralIsMenuEnabled, true)
            isMenuVisible = it.getBoolean(R.styleable.Appbar_admiralIsMenuVisible, true)

            isBackButtonEnabled = it.getBoolean(R.styleable.Appbar_admiralIsBackButtonEnabled, true)
            backButtonIcon = it.getDrawable(R.styleable.Appbar_admiralBackButtonIcon)
            backButtonColor = it.getColorOrNull(R.styleable.Appbar_admiralBackButtonColor)
            iconTintColorNormalEnabledPalette =
                ColorPaletteEnum.from(it.getIntOrNull(R.styleable.Appbar_admiralBackButtonColorPalette))

            textViewTitleGravity =
                it.getInt(R.styleable.Appbar_admiralTitleTextGravity, Gravity.START)

            textViewTitleAlignment =
                it.getInt(R.styleable.Appbar_admiralTitleTextAlignment, TEXT_ALIGNMENT_CENTER)

            editTextDrawableStart = it.getDrawable(R.styleable.Appbar_android_drawableStart)
                ?: drawable(R.drawable.admiral_ic_search_outline)

            editTextTextColor = it.getColorOrNull(R.styleable.Appbar_admiralTextColorNormalEnabled)
            hintTextColor = it.getColorOrNull(R.styleable.Appbar_admiralHintTextColorNormalEnabled)

            editTextText = it.getString(R.styleable.Appbar_admiralText)
            hintText = it.getString(R.styleable.Appbar_admiralHintText)

            iconStart.icon = it.getDrawable(R.styleable.Appbar_admiralIconStart)
            iconEnd.icon = it.getDrawable(R.styleable.Appbar_admiralIconEnd)
            parseIconsColors(it)

            titleMaxLines = it.getInt(R.styleable.Appbar_admiralTitleMaxLines, Int.MAX_VALUE)

            backgroundColorNormalEnabledPalette = ColorPaletteEnum.from(
                it.getIntOrNull(
                    R.styleable.Appbar_admiralBackgroundColorNormalEnabledPalette
                )
            )

            textViewTitle.updatePadding(
                bottom = PADDING_TITLE_VERTICAL.dpToPx(context),
                top = PADDING_TITLE_VERTICAL.dpToPx(context)
            )
        }

        addView(endContainer)
        addView(startContainer)
        addView(searchContainer)

        addView(textViewTitle)
    }

    /**
     * Subscribe for theme change.
     */
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ThemeManager.subscribe(this)
    }

    /**
     * Unsubscribe for theme change.
     */
    override fun onDetachedFromWindow() {
        ThemeManager.unsubscribe(this)
        super.onDetachedFromWindow()
    }

    fun addViewStart(view: View) {
        startContainer.addView(view, 0)
    }

    fun addViewEnd(view: View) {
        endContainer.addView(view, endContainer.indexOfChild(iconEnd))
    }

    fun inflateMenu(@MenuRes menuRes: Int, menu: Menu, inflater: MenuInflater) {
        inflater.inflate(menuRes, menu)
        for (i in 0 until menu.size()) {
            val drawable = menu.getItem(i).icon
            if (drawable != null) {
                drawable.mutate()
                drawable.setTint(ThemeManager.theme.palette.elementAccent)
            }
        }
    }

    override fun onThemeChanged(theme: Theme) {
        invalidateMenuTextColor()
        invalidateTitleTextColor()
        invalidateBackButtonTintColors()

        // The icon ImageViews observe the theme and retain their individual tints.
        invalidateEditTextColors()

        invalidateMenuIcons()
        invalidateBackground()
    }

    private fun parseIconsColors(a: TypedArray) {
        iconsTintColor = ColorState(
            normalEnabled = a.getColorOrNull(
                R.styleable.Appbar_admiralIconTintColorNormalEnabled,
            ),
            pressed = a.getColorOrNull(
                R.styleable.Appbar_admiralIconTintColorPressed,
            ),
            normalDisabled = a.getColorOrNull(
                R.styleable.Appbar_admiralIconTintColorNormalDisabled,
            )
        )
    }

    private fun invalidateBackButtonIcon() {
        navigationIcon = if (isBackButtonEnabled) {
            backButtonIcon ?: ContextCompat.getDrawable(
                context,
                R.drawable.admiral_ic_arrow_left_outline
            )
        } else {
            null
        }
    }

    private fun invalidateBackButtonTintColors() {
        navigationIcon?.colored(
            iconTintColorNormalEnabledPalette.colorResToToken()
                ?: backButtonColor
                ?: ThemeManager.theme.palette.elementAccent
        )
    }

    private fun invalidateTitleTextColor() {
        textViewTitle.textColor = ColorState(
            normalEnabled = titleTextColor ?: ThemeManager.theme.palette.textPrimary,
            normalDisabled = titleTextColor?.withAlpha()
                ?: ThemeManager.theme.palette.textPrimary.withAlpha(),
            pressed = titleTextColor ?: ThemeManager.theme.palette.textPrimary
        )
    }

    private fun invalidateMenuTextColor() {
        if (buttonMenu.parent != null) {
            buttonMenu.textColor = ColorState(
                normalEnabled = menuTextColor ?: ThemeManager.theme.palette.textAccent,
                normalDisabled = menuTextColor?.withAlpha()
                    ?: ThemeManager.theme.palette.textAccent.withAlpha(),
                pressed = menuTextColor ?: ThemeManager.theme.palette.textAccent
            )
        }
    }

    private fun invalidateEditTextColors() {
        textFieldSearch.inputTextColors = ColorState(
            normalEnabled = editTextTextColor ?: ThemeManager.theme.palette.textPrimary,
            normalDisabled = editTextTextColor?.withAlpha()
                ?: ThemeManager.theme.palette.textPrimary.withAlpha(),
            pressed = editTextTextColor ?: ThemeManager.theme.palette.textPrimary
        )

        textFieldSearch.hintTextColors = ColorState(
            normalEnabled = hintTextColor ?: ThemeManager.theme.palette.textSecondary,
            normalDisabled = hintTextColor?.withAlpha()
                ?: ThemeManager.theme.palette.textSecondary.withAlpha(),
            pressed = hintTextColor ?: ThemeManager.theme.palette.textSecondary
        )
    }

    private fun invalidateIconsColors() {
        iconStart.iconTintColors = iconsTintColor
        iconEnd.iconTintColors = iconsTintColor
    }

    private fun invalidateType() {
        val target = if (appbarType == AppbarType.SEARCH) searchContainer else endContainer
        if (iconEnd.parent !== target) {
            (iconEnd.parent as? LinearLayout)?.removeView(iconEnd)
            iconEnd.setMargins(0, if (target === searchContainer) EDIT_TEXT_MARGIN else 0, 0, 0)
            target.addView(iconEnd)
        }

        when (appbarType) {
            AppbarType.NORMAL -> {
                startContainer.isVisible = true
                endContainer.isVisible = true
                searchContainer.isVisible = false
            }

            AppbarType.SEARCH -> {
                startContainer.isVisible = false
                endContainer.isVisible = false
                searchContainer.isVisible = true
            }
        }
    }

    private fun invalidateSize() {
        if (size == AppbarSize.BIG) {
            textViewTitle.setMargins(BIG_MARGIN)
            textViewTitle.textStyle = ThemeManager.theme.typography.largetitle1
        } else {
            textViewTitle.setMargins(0)
            textViewTitle.textStyle = ThemeManager.theme.typography.subtitle2
        }
    }

    private fun invalidateMenuIcons() {
        val colorState = colorStateList(
            enabled = ThemeManager.theme.palette.elementAccent,
            pressed = ThemeManager.theme.palette.elementAccentPressed,
            disabled = ThemeManager.theme.palette.elementAccent.withAlpha()
        )
        menu.children.iterator().forEach { menuItem ->
            menuItem.icon?.setTintList(colorState)
        }
    }

    private fun invalidateBackground() {
        setBackgroundColor(
            backgroundColorNormalEnabledPalette.colorResToToken()
                ?: ThemeManager.theme.palette.backgroundBasic
        )
    }

    interface OnTextChangeListener {
        fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int)
    }

    private companion object {
        const val BIG_MARGIN = 32
        const val MARGIN_VIEWS_CONTAINER_RIGHT = 16
        const val PADDING_TITLE_VERTICAL = 12

        const val EDIT_TEXT_MARGIN = 16
        const val ICONS_SIZE = 32
        const val EDIT_TEXT_HEIGHT = 36
    }
}