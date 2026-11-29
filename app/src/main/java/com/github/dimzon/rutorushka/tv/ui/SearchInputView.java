package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;

/** Search field that forwards hardware ESC through the app Back command while the IME is active. */
public final class SearchInputView extends AppCompatAutoCompleteTextView {
    public interface OnEscapeListener {
        void onEscape();
    }

    @Nullable
    private OnEscapeListener escapeListener;

    public SearchInputView(Context context) {
        super(context);
    }

    public SearchInputView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public SearchInputView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setOnEscapeListener(@Nullable OnEscapeListener listener) {
        escapeListener = listener;
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo attrs) {
        InputConnection delegate = super.onCreateInputConnection(attrs);
        if (delegate == null) {
            return null;
        }
        return new InputConnectionWrapper(delegate, false) {
            @Override
            public boolean sendKeyEvent(KeyEvent event) {
                if (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ESCAPE) {
                    if (event.getAction() == KeyEvent.ACTION_UP && escapeListener != null) {
                        escapeListener.onEscape();
                    }
                    return true;
                }
                return super.sendKeyEvent(event);
            }
        };
    }
}
