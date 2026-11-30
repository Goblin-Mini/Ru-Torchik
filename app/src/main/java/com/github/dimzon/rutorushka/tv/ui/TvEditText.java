package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.FocusFinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.widget.EditText;
import android.widget.Filterable;
import android.widget.ListAdapter;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;
import androidx.fragment.app.FragmentActivity;

import com.github.dimzon.rutorushka.tv.R;

import java.util.Locale;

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
 *   <li>The unfocused/display state looks like a button and never opens the keyboard on focus.</li>
 *   <li>Enter always opens the built-in {@link TvKeyboardDialog}, including after Back hid it.</li>
 *   <li>While the built-in keyboard is visible it is a separate focused window: D-pad keys belong
 *       to the keyboard and are not intercepted or forwarded by this control.</li>
 *   <li>Back #1 hides the keyboard and keeps editing active. Back #2 leaves editing, keeps the text
 *       and restores the button-like display. Back #3 is not consumed and reaches the parent,
 *       which may close the settings dialog.</li>
 *   <li>ESC is exactly a Back alias for scrcpy testing.</li>
 *   <li>With the keyboard hidden, Up/Down keep the text and move focus to the previous/next field.
 *       In display mode they are not consumed at all.</li>
 *   <li>Left/Right remain caret movement for a physical keyboard.</li>
 * </ul>
 *
 * <h3>Search mode ({@code tvEditOnFocus=true})</h3>
 * <ul>
 *   <li>Focus immediately enters editing and opens the built-in keyboard.</li>
 *   <li>Filtered history suggestions are shown inside the built-in keyboard. With the keyboard
 *       hidden, Down moves focus to the sort row; an already open native popup still uses Up/Down
 *       to navigate.</li>
 *   <li>Up/Down navigate an open suggestion popup; hardware Enter and the app search button submit
 *       immediately. With the keyboard hidden, D-pad Center reopens it.</li>
 *   <li>With the keyboard and popup closed, Up/Down leave the field; Left/Right leave it only at
 *       the text edges, otherwise they move the caret.</li>
 *   <li>Submit and suggestion selection are delivered through {@link TvInputControl} callbacks.</li>
 *   <li>Back is not consumed here; the existing keyboard → dropdown → clear-focus sequence remains
 *       the responsibility of the search screen.</li>
 * </ul>
 *
 * <p>All key, focus, editor-action, suggestion and built-in keyboard handlers are installed
 * internally. Do not move this behavior into consumers: doing so would break the interchangeable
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

    @Nullable
    private OnSubmitListener submitListener;
    @Nullable
    private OnEscapeListener escapeListener;
    @Nullable
    private OnSuggestionSelectedListener suggestionListener;
    @Nullable
    private TvKeyboardDialog.SuggestionProvider keyboardSuggestionProvider;
    @Nullable
    private TvKeyboardDialog.OnSuggestionSelectedListener keyboardSuggestionListener;
    @Nullable
    private TvKeyboardDialog.OnDoneListener keyboardDoneListener;
    @Nullable
    private TvKeyboardDialog.OnVoiceRequestedListener keyboardVoiceListener;
    @Nullable
    private TvKeyboardDialog keyboardDialog;
    @Nullable
    private View suggestionAnchor;

    private boolean editing;
    private boolean backCallbackAdded;
    private boolean restoringFocus;
    private boolean settingsBackDown;
    private boolean settingsEnterDown;
    private boolean settingsVerticalDown;
    private boolean searchEscapeDown;
    private boolean searchNavigationDown;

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
        setShowSoftInputOnFocus(false);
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
    public void setKeyboardSuggestions(
            @Nullable TvKeyboardDialog.SuggestionProvider provider) {
        keyboardSuggestionProvider = provider;
    }

    @Override
    public void setOnKeyboardSuggestionSelectedListener(
            @Nullable TvKeyboardDialog.OnSuggestionSelectedListener listener) {
        keyboardSuggestionListener = listener;
    }

    @Override
    public void setOnKeyboardDoneListener(@Nullable TvKeyboardDialog.OnDoneListener listener) {
        keyboardDoneListener = listener;
    }

    @Override
    public void setOnKeyboardVoiceRequestedListener(
            @Nullable TvKeyboardDialog.OnVoiceRequestedListener listener) {
        keyboardVoiceListener = listener;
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
    public void setSuggestionAnchor(@Nullable View anchor) {
        suggestionAnchor = anchor;
    }

    @Override
    public void showDropDown() {
        positionSuggestionDropDown();
        super.showDropDown();
    }

    private void positionSuggestionDropDown() {
        if (suggestionAnchor == null) {
            setDropDownVerticalOffset(0);
            return;
        }
        int[] inputLocation = new int[2];
        int[] anchorLocation = new int[2];
        getLocationOnScreen(inputLocation);
        suggestionAnchor.getLocationOnScreen(anchorLocation);
        int offset = Math.max(0, anchorLocation[1] + suggestionAnchor.getHeight()
                - (inputLocation[1] + getHeight()));
        setDropDownVerticalOffset(offset);
    }

    @Override
    public void showKeyboard() {
        startEditing();
    }

    @Override
    public boolean isImeVisible() {
        return keyboardDialog != null && keyboardDialog.isShowing();
    }

    @Override
    public boolean hideKeyboard() {
        boolean visible = keyboardDialog != null && keyboardDialog.isShowing();
        if (keyboardDialog != null) {
            keyboardDialog.dismiss();
            keyboardDialog = null;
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
            return dispatchSearchKey(event);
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
        if (gainFocus && editOnFocus && !restoringFocus) {
            startEditing();
        } else if (!gainFocus && !editOnFocus && editing && keyboardDialog == null) {
            finishEditing();
        }
    }


    @Override
    protected void onDetachedFromWindow() {
        hideKeyboard();
        removeBackCallback();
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
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    hideKeyboard();
                    if (getAdapter() != null && getAdapter().getCount() > 0) {
                        showDropDown();
                    }
                    return true;
                }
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

    private boolean dispatchSearchKey(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER && !isPopupShowing()) {
            if (event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getRepeatCount() == 0) {
                startEditing();
            }
            return true;
        }
        if (isPopupShowing()) {
            ListAdapter adapter = getAdapter();
            int count = adapter == null ? 0 : adapter.getCount();
            if ((keyCode == KeyEvent.KEYCODE_DPAD_UP
                    || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) && count > 0) {
                if (event.getAction() == KeyEvent.ACTION_DOWN
                        && event.getRepeatCount() == 0) {
                    int current = getListSelection();
                    if (current < 0) {
                        current = keyCode == KeyEvent.KEYCODE_DPAD_DOWN ? 0 : count - 1;
                    } else {
                        current += keyCode == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1;
                    }
                    setListSelection(Math.max(0, Math.min(count - 1, current)));
                }
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                    || keyCode == KeyEvent.KEYCODE_ENTER
                    || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                if (event.getAction() == KeyEvent.ACTION_DOWN
                        && event.getRepeatCount() == 0 && count > 0) {
                    int selected = Math.max(0, Math.min(count - 1, getListSelection()));
                    String suggestion = suggestionTextAt(selected);
                    if (suggestion != null) {
                        getEditor().setText(suggestion);
                        getEditor().setSelection(getEditor().getText().length());
                        if (suggestionListener != null) {
                            suggestionListener.onSuggestionSelected(selected);
                        }
                    }
                    dismissSuggestions();
                }
                return true;
            }
            dismissSuggestions();
        }
        int direction = View.FOCUS_UP;
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            direction = View.FOCUS_DOWN;
        } else if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            if (getSelectionStart() > 0) {
                return super.dispatchKeyEvent(event);
            }
            direction = View.FOCUS_LEFT;
        } else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (getSelectionEnd() < getText().length()) {
                return super.dispatchKeyEvent(event);
            }
            direction = View.FOCUS_RIGHT;
        } else {
            return super.dispatchKeyEvent(event);
        }
        if (event.getAction() == KeyEvent.ACTION_UP) {
            boolean handled = searchNavigationDown;
            searchNavigationDown = false;
            return handled;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            View next = focusSearch(direction);
            if (next != null) {
                next.requestFocus();
                searchNavigationDown = true;
                return true;
            }
        }
        return false;
    }

    /** Resolves a selected popup item in the same prefix order used by the search filter. */
    @Nullable
    private String suggestionTextAt(int selection) {
        ListAdapter adapter = getAdapter();
        if (adapter == null || adapter.getCount() == 0) {
            return null;
        }
        String query = getEditor().getText().toString().trim().toLowerCase(Locale.getDefault());
        int match = 0;
        for (int index = 0; index < adapter.getCount(); index++) {
            Object item = adapter.getItem(index);
            if (item == null) {
                continue;
            }
            String text = item.toString();
            if (query.isEmpty() || text.toLowerCase(Locale.getDefault()).startsWith(query)) {
                if (match == selection) {
                    return text;
                }
                match++;
            }
        }
        int fallback = Math.max(0, Math.min(selection, adapter.getCount() - 1));
        Object item = adapter.getItem(fallback);
        return item == null ? null : item.toString();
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
        if (!editing) {
            editing = true;
            setCursorVisible(true);
            if (!editOnFocus) {
                addBackCallback();
            }
        }
        if (keyboardDialog == null) {
            openKeyboard();
        } else if (!keyboardDialog.isShowing()) {
            keyboardDialog.show();
        }
    }

    private void openKeyboard() {
        keyboardDialog = new TvKeyboardDialog(getContext(), this,
                keyboardSuggestionProvider,
                value -> {
                    if (keyboardSuggestionListener != null) {
                        keyboardSuggestionListener.onSuggestionSelected(value);
                    }
                },
                () -> {
                    if (keyboardDoneListener != null) {
                        keyboardDoneListener.onDone();
                    } else if (editOnFocus) {
                        if (submitListener != null) {
                            submitListener.onSubmit();
                        }
                    } else {
                        finishEditing();
                    }
                },
                keyboardVoiceListener);
        keyboardDialog.setOnDismissListener(dialog -> {
            if (keyboardDialog == dialog) {
                keyboardDialog = null;
            }
            if (editing) {
                int selection = Math.max(0, Math.min(getSelectionStart(), getText().length()));
                restoringFocus = true;
                requestFocus();
                setSelection(selection);
                restoringFocus = false;
            }
        });
        UiApplier.INSTANCE.trackDialog(keyboardDialog);
        FullscreenActivity.applyFullscreen(keyboardDialog.getWindow());
        keyboardDialog.show();
    }

    private void finishEditing() {
        editing = false;
        setCursorVisible(false);
        hideKeyboard();
        removeBackCallback();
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
