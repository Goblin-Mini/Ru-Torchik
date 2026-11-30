package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatEditText;

/**
 * Read-only editor used as keyboard preview. It never takes real focus or opens an IME. The
 * preview text/selection are driven by TvKeyboardDialog. The framework still renders its regular
 * text cursor: during draw the view reports itself as pressed, and TextView/Editor use that flag
 * to build the cursor path and draw the theme's textCursorDrawable. The same path works on all
 * supported API levels, so no manual caret or cursor-drawable positioning is needed.
 */
public final class KeyboardPreviewEditText extends AppCompatEditText {
    private final Handler blinkHandler = new Handler(Looper.getMainLooper());
    private final Runnable blink = new Runnable() {
        @Override
        public void run() {
            if (!isAttachedToWindow()) {
                return;
            }
            invalidate();
            blinkHandler.postDelayed(this, 250);
        }
    };
    private boolean drawingCursor;

    public KeyboardPreviewEditText(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setClickable(false);
        setLongClickable(false);
        setCursorVisible(true);
        setShowSoftInputOnFocus(false);
        setIncludeFontPadding(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        blinkHandler.removeCallbacks(blink);
        blinkHandler.postDelayed(blink, 250);
    }

    @Override
    protected void onDetachedFromWindow() {
        blinkHandler.removeCallbacks(blink);
        super.onDetachedFromWindow();
    }

    public void setPreview(CharSequence value, @Nullable CharSequence hint, int selection) {
        setText(value);
        int position = Math.max(0, Math.min(selection, length()));
        setSelection(position);
        setHint(length() == 0 ? hint : null);
        scrollCaretIntoView();
    }

    public void scrollCaretIntoView() {
        post(() -> {
            Layout layout = getLayout();
            if (layout == null) {
                return;
            }
            int position = Math.max(0, Math.min(getSelectionStart(), length()));
            int x = (int) layout.getPrimaryHorizontal(position)
                    + getCompoundPaddingLeft();
            int scroll = Math.max(0, x - getWidth() + getPaddingRight() * 2);
            scrollTo(scroll, 0);
            invalidate();
        });
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawingCursor = true;
        try {
            super.onDraw(canvas);
        } finally {
            drawingCursor = false;
        }
    }

    /**
     * TextView only draws its cursor when the view is focused or pressed. The preview never takes
     * real focus because D-pad stays on the keyboard, so it reports pressed only while its own
     * draw pass is running. This keeps focus, accessibility and drawable state untouched.
     */
    @Override
    public boolean isPressed() {
        return drawingCursor || super.isPressed();
    }

    /**
     * Editor treats the view as editable only when this returns true. It never receives focus, so
     * claiming to be a text editor does not open an IME; it only enables cursor rendering.
     */
    @Override
    public boolean onCheckIsTextEditor() {
        return true;
    }
}
