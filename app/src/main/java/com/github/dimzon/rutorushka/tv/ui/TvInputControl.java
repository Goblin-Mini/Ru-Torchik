package com.github.dimzon.rutorushka.tv.ui;

import android.widget.EditText;
import android.widget.Filterable;
import android.widget.ListAdapter;

import androidx.annotation.Nullable;

/**
 * Consumer contract for a reusable TV text-input control.
 *
 * <p>The contract is deliberately smaller than {@link EditText}. A consumer treats the component
 * like a WinForms {@code Forms.Control}: it may call methods provided by {@link android.view.View}
 * (focus, layout, positioning, window token, posting) and the methods declared here. It must not
 * depend on the concrete implementation being an {@code EditText} or a {@code ViewGroup}.</p>
 *
 * <h3>Consumer rules — DO NOT</h3>
 * <ul>
 *   <li>Do not call inherited {@code TextView}/{@code EditText} methods on the component itself,
 *       even when the current implementation inherits them.</li>
 *   <li>Do not call {@code requestFocus()}, {@code clearFocus()}, {@code showSoftInput()}, key
 *       listeners, focus listeners, editor-action listeners or click listeners on
 *       {@link #getEditor()}.</li>
 *   <li>Do not attach {@code OnKeyListener}, {@code OnFocusChangeListener},
 *       {@code OnEditorActionListener}, {@code OnClickListener} or text watchers to the component
 *       or its editor. The component owns all internal handlers.</li>
 *   <li>Use {@link #getEditor()} only for text and selection operations.</li>
 *   <li>Use View methods on the component for focus, navigation and positioning.</li>
 *   <li>Use the callbacks and suggestion methods declared here for interaction.</li>
 *   <li>Do not use {@code instanceof} to select behavior by concrete implementation. A future
 *       {@code FrameLayout} container implementing this interface must remain a drop-in
 *       replacement.</li>
 * </ul>
 */
public interface TvInputControl {
    /** Returns the text editor. This is not the TV focus/navigation target. */
    EditText getEditor();

    /** Registers the component-level submit callback used by search-mode controls. */
    void setOnSubmitListener(@Nullable OnSubmitListener listener);

    /** Registers the component-level ESC callback. ESC is a Back alias for scrcpy testing. */
    void setOnEscapeListener(@Nullable OnEscapeListener listener);

    /** Registers the component-level suggestion-selection callback. */
    void setOnSuggestionSelectedListener(@Nullable OnSuggestionSelectedListener listener);

    /** Supplies the autocomplete adapter without exposing the editor's focus or key handling. */
    <T extends ListAdapter & Filterable> void setSuggestionsAdapter(@Nullable T adapter);

    /** Returns whether the component's suggestion popup is visible. */
    boolean isSuggestionPopupShowing();

    /** Dismisses the suggestion popup without touching editor focus. */
    void dismissSuggestions();

    /** Explicitly requests the IME. Safe to call repeatedly to reopen it after Back. */
    void showKeyboard();

    /** Returns whether the IME currently occupies visible window space. */
    boolean isImeVisible();

    /** Hides the IME and returns whether it was visible before the request. */
    boolean hideKeyboard();

    interface OnSubmitListener {
        void onSubmit();
    }

    interface OnEscapeListener {
        void onEscape();
    }

    interface OnSuggestionSelectedListener {
        void onSuggestionSelected(int position);
    }
}
