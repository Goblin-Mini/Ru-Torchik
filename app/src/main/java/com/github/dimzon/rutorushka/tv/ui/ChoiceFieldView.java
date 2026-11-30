package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.databinding.ViewChoiceFieldBinding;

/** Settings field that opens a choice dialog and displays its title and current value. */
public final class ChoiceFieldView extends FrameLayout {
    private final TextView valueText;

    public ChoiceFieldView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        ViewChoiceFieldBinding binding = ViewChoiceFieldBinding.inflate(
                LayoutInflater.from(context), this, true);
        valueText = binding.choiceFieldText;

        // The wrapper is the single focus/click/accessibility target. Consumers attach their
        // click listener here, and nextFocus* ids in layouts point at this same view.
        float density = getResources().getDisplayMetrics().density;
        setBackgroundResource(R.drawable.bg_settings_option);
        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setMinimumHeight(Math.round(36 * density));
        int horizontal = Math.round(9 * density);
        int vertical = Math.round(2 * density);
        setPadding(horizontal, vertical, horizontal, vertical);
    }

    public void setChoice(@StringRes int titleRes, @NonNull Object value) {
        valueText.setText(getContext().getString(R.string.choice_value_format,
                getContext().getString(titleRes), String.valueOf(value)));
    }

}
