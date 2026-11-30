package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.os.Build;
import android.util.AttributeSet;
import android.view.FocusFinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Filterable;
import android.widget.ListAdapter;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;
import androidx.fragment.app.FragmentActivity;

import com.github.dimzon.rutorushka.tv.R;

/**
 * Reusable Android TV text input with an explicit, testable interaction state machine.
 *
 * <p>This is the initial implementation of {@link TvInputControl}: an autocomplete-capable
 * {@code EditText} descendant. Consumers must still follow {@link TvInputControl}: text and
 * selection go through {@link #getEditor()}, while focus, navigation and positioning use View
 * methods on this object. Inherited {@code EditText} methods and externally attached handlers are
 * implementation details, not consumer API.</p>
 *
 * <h3>Settings mode ({@code tvEditOnFocus=false})</h3>
 * <ul>
 *   <li>The unfocused/display state looks like a button and never opens the IME on focus.</li>
 *   <li>Enter always opens the IME, including after Back has hidden it.</li>
 *   <li>While the IME is visible it is a separate focused window: D-pad keys belong to the
 *       keyboard and are not intercepted or forwarded by this control.</li>
 *   <li>Back #1 hides the IME and keeps editing active. Back #2 leaves editing, keeps the text
 *       and restores the button-like display. Back #3 is not consumed and reaches the parent,
 *       which may close the settings dialog.</li>
 *   <li>ESC is exactly a Back alias for scrcpy testing.</li>
 *   <li>IME window-focus transitions are observed so a Back handled by the system cannot leave a
 *       stale keyboard request that would consume the next Back.</li>
 *   <li>With the IME hidden, Up/Down keep the text and move focus to the previous/next field. In
 *       display mode they are not consumed at all.</li>
 *   <li>Left/Right remain caret movement for a physical keyboard.</li>
 * </ul>
 *
 * <h3>Search mode ({@code tvEditOnFocus=true})</h3>
 * <ul>
 *   <li>Focus immediately enters editing and requests the IME.</li>
 *   <li>D-pad Up/Down navigate the suggestion popup while it is open.</li>
 *   <li>Submit and suggestion selection are delivered through {@link TvInputControl} callbacks.</li>
 *   <li>Back is not consumed here; the existing IME → dropdown → clear-focus sequence remains the
 *       responsibility of the search screen.</li>
 * </ul>
 *
 * <p>All key, focus, editor-action, suggestion and IME handlers are installed internally. Do not
 * move this behavior into consumers: doing so would break the interchangeable
 * {@link TvInputControl} contract.</p>
 */
public final class TvEditText extends AppCompatAutoCompleteTextView implements TvInputControl {
    private final boolean editOnFocus;
    private final OnBackPressedCallback backCallback = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            handleSettingsBackFromDispatcher();
        }
    };
    private final ViewTreeObserver.OnGlobalLayoutListener imeLayoutListener = this::handleImeLayout;

    @Nullable
    private OnSubmitListener submitListener;
    @Nullable
    private OnEscapeListener escapeListener;
    @Nullable
    private OnSuggestionSelectedListener suggestionListener;

    private boolean editing;
    private boolean backCallbackAdded;
    private boolean imeListenerAdded;
    private boolean imeWasVisible;
    private boolean keyboardRequested;
    private boolean imeWindowFocusLost;
    private boolean settingsBackDown;
    private boolean settingsEnterDown;
    private boolean settingsVerticalDown;
    private boolean searchEscapeDown;

    public TvEditText(Context context) {
        this(context, null);
    }

    public TvEditText(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, android.R.attr.editTextStyle);
    }

    public TvEditText(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        TypedArray attributes = context.obtainStyledAttributes(attrs, R.styleable.TvEditText);
        editOnFocus = attributes.getBoolean(R.styleable.TvEditText_tvEditOnFocus, false);
        attributes.recycle();
        initializeMode();
    }

    TvEditText(Context context, boolean editOnFocus) {
        super(context);
        this.editOnFocus = editOnFocus;
        initializeMode();
    }

    private void initializeMode() {
        if (!editOnFocus) {
            prepareSettingsAppearance();
        }
        installInternalHandlers();
    }

    @Override
    public EditText getEditor() {
        return this;
    }

    @Override
    public void setOnSubmitListener(@Nullable OnSubmitListener listener) {
        submitListener = listener;
    }

    @Override
    public void setOnEscapeListener(@Nullable OnEscapeListener listener) {
        escapeListener = listener;
    }

    @Override
    public void setOnSuggestionSelectedListener(@Nullable OnSuggestionSelectedListener listener) {
        suggestionListener = listener;
    }

    @Override
    public <T extends ListAdapter & Filterable> void setSuggestionsAdapter(@Nullable T adapter) {
        setAdapter(adapter);
    }

    @Override
    public boolean isSuggestionPopupShowing() {
        return isPopupShowing();
    }

    @Override
    public void dismissSuggestions() {
        dismissDropDown();
    }

    @Override
    public void showKeyboard() {
        startEditing();
    }

    @Override
    public boolean isImeVisible() {
        View root = getRootView();
        int threshold = Math.max(Math.round(48.0f * getResources().getDisplayMetrics().density),
                root.getHeight() / 8);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsets insets = root.getRootWindowInsets();
            return insets != null
                    && insets.getInsets(WindowInsets.Type.ime()).bottom > threshold;
        }
        Rect visibleFrame = new Rect();
        root.getWindowVisibleDisplayFrame(visibleFrame);
        return root.getHeight() - visibleFrame.bottom > threshold;
    }

    @Override
    public boolean hideKeyboard() {
        boolean visible = keyboardRequested || isImeVisible();
        keyboardRequested = false;
        InputMethodManager imm = inputMethodManager();
        if (imm != null) {
            imm.hideSoftInputFromWindow(getWindowToken(), 0);
        }
        return visible;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event == null) {
            return super.dispatchKeyEvent(null);
        }
        int keyCode = event.getKeyCode();
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (editOnFocus) {
                return dispatchSearchBackOrEscape(event);
            }
            return dispatchSettingsBack(event);
        }
        if (editOnFocus) {
            return super.dispatchKeyEvent(event);
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP
                || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            return dispatchSettingsVertical(event,
                    keyCode == KeyEvent.KEYCODE_DPAD_UP
                            ? View.FOCUS_UP : View.FOCUS_DOWN);
        }
        if (keyCode == KeyEvent.KEYCODE_ENTER
                || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                || keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
            if (event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getRepeatCount() == 0) {
                settingsEnterDown = true;
                showKeyboard();
                return true;
            }
            if (event.getAction() == KeyEvent.ACTION_UP) {
                boolean handled = settingsEnterDown;
                settingsEnterDown = false;
                return handled;
            }
        }
        return super.dispatchKeyEvent(event);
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
                    if (editOnFocus) {
                        if (event.getAction() == KeyEvent.ACTION_UP && escapeListener != null) {
                            escapeListener.onEscape();
                        }
                    } else {
                        dispatchSettingsBack(event);
                    }
                    return true;
                }
                return super.sendKeyEvent(event);
            }
        };
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        if (gainFocus && editOnFocus) {
            startEditing();
            post(this::showDropDown);
        } else if (!gainFocus && !editOnFocus && editing) {
            finishEditing();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (!hasWindowFocus && editing && (keyboardRequested || isImeVisible())) {
            imeWindowFocusLost = true;
        } else if (hasWindowFocus && imeWindowFocusLost) {
            imeWindowFocusLost = false;
            if (editing && !isImeVisible()) {
                keyboardRequested = false;
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        removeBackCallback();
        removeImeLayoutListener();
        super.onDetachedFromWindow();
    }

    private void prepareSettingsAppearance() {
        setCursorVisible(false);
        setFocusableInTouchMode(true);
        setShowSoftInputOnFocus(false);
        setIncludeFontPadding(false);
        setGravity(Gravity.CENTER_VERTICAL);
        int minimumHeight = Math.round(48.0f * getResources().getDisplayMetrics().density);
        if (getMinimumHeight() < minimumHeight) {
            setMinimumHeight(minimumHeight);
        }
        int verticalPadding = Math.round(6.0f * getResources().getDisplayMetrics().density);
        if (getPaddingTop() == 0 && getPaddingBottom() == 0) {
            setPadding(getPaddingLeft(), verticalPadding, getPaddingRight(), verticalPadding);
        }
    }

    private void installInternalHandlers() {
        setOnItemClickListener((parent, view, position, id) -> {
            if (suggestionListener != null) {
                suggestionListener.onSuggestionSelected(position);
            }
        });
        setOnEditorActionListener((textView, actionId, event) -> {
            boolean enter = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (editOnFocus) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH || enter) {
                    if (submitListener != null) {
                        submitListener.onSubmit();
                    }
                    return true;
                }
            } else if (actionId == EditorInfo.IME_ACTION_DONE || enter) {
                finishEditing();
                return true;
            }
            return false;
        });
    }

    private boolean dispatchSettingsBack(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() != 0) {
                return settingsBackDown;
            }
            if (hideKeyboard()) {
                settingsBackDown = true;
            } else if (editing) {
                finishEditing();
                settingsBackDown = true;
            } else {
                settingsBackDown = false;
            }
            return settingsBackDown;
        }
        if (event.getAction() == KeyEvent.ACTION_UP) {
            boolean handled = settingsBackDown;
            settingsBackDown = false;
            return handled;
        }
        return false;
    }

    private boolean dispatchSettingsVertical(KeyEvent event, int direction) {
        if (event.getAction() == KeyEvent.ACTION_UP) {
            boolean handled = settingsVerticalDown;
            settingsVerticalDown = false;
            return handled;
        }
        if (!editing) {
            return false;
        }
        if (isImeVisible()) {
            return super.dispatchKeyEvent(event);
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() == 0) {
                finishEditing();
                View next = focusSearch(direction);
                if (next == null && getParent() instanceof ViewGroup) {
                    next = FocusFinder.getInstance().findNextFocus(
                            (ViewGroup) getParent(), this, direction);
                }
                if (next != null) {
                    next.requestFocus();
                }
            }
            settingsVerticalDown = true;
            return true;
        }
        return false;
    }

    private boolean dispatchSearchBackOrEscape(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            searchEscapeDown = true;
            return true;
        }
        if (event.getAction() == KeyEvent.ACTION_UP) {
            if (searchEscapeDown && escapeListener != null) {
                escapeListener.onEscape();
            }
            searchEscapeDown = false;
            return true;
        }
        return false;
    }

    private void handleSettingsBackFromDispatcher() {
        if (!editing) {
            return;
        }
        if (!hideKeyboard()) {
            finishEditing();
        }
    }

    private void startEditing() {
        keyboardRequested = true;
        if (!editing) {
            editing = true;
            setCursorVisible(true);
            if (!editOnFocus) {
                addBackCallback();
                addImeLayoutListener();
            }
        }
        if (!editOnFocus) {
            setShowSoftInputOnFocus(false);
        }
        requestFocus();
        setSelection(getText().length());
        post(() -> {
            if (!editing || !hasFocus()) {
                return;
            }
            InputMethodManager imm = inputMethodManager();
            if (imm != null) {
                imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT);
            }
            requestEditorOnScreen();
        });
    }

    private void finishEditing() {
        editing = false;
        setCursorVisible(false);
        hideKeyboard();
        removeBackCallback();
        removeImeLayoutListener();
        imeWasVisible = false;
    }

    private void handleImeLayout() {
        boolean visible = isImeVisible();
        if (visible && !imeWasVisible && editing && hasFocus()) {
            requestEditorOnScreen();
        } else if (!visible && imeWasVisible) {
            // The system hid the IME (usually after Back); do not let a stale request consume
            // the next Back that should leave editing mode.
            keyboardRequested = false;
        }
        imeWasVisible = visible;
    }

    private void requestEditorOnScreen() {
        requestRectangleOnScreen(new Rect(0, 0, getWidth(), getHeight()));
    }

    private void addBackCallback() {
        if (backCallbackAdded) {
            backCallback.setEnabled(true);
            return;
        }
        FragmentActivity activity = findActivity();
        if (activity == null) {
            return;
        }
        activity.getOnBackPressedDispatcher().addCallback(activity, backCallback);
        backCallbackAdded = true;
        backCallback.setEnabled(true);
    }

    private void removeBackCallback() {
        // This AndroidX version has no removeCallback(); the lifecycle-owned callback is removed
        // automatically on Activity destroy, and disabling it immediately restores parent Back.
        backCallback.setEnabled(false);
    }

    private void addImeLayoutListener() {
        if (imeListenerAdded) {
            return;
        }
        getViewTreeObserver().addOnGlobalLayoutListener(imeLayoutListener);
        imeListenerAdded = true;
    }

    private void removeImeLayoutListener() {
        if (!imeListenerAdded) {
            return;
        }
        getViewTreeObserver().removeOnGlobalLayoutListener(imeLayoutListener);
        imeListenerAdded = false;
    }

    @Nullable
    private InputMethodManager inputMethodManager() {
        return (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
    }

    @Nullable
    private FragmentActivity findActivity() {
        Context context = getContext();
        while (context instanceof ContextWrapper) {
            if (context instanceof FragmentActivity) {
                return (FragmentActivity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }
}
