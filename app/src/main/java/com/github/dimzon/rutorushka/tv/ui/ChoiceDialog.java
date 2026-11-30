package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDialog;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.databinding.DialogChoiceBinding;
import com.github.dimzon.rutorushka.tv.databinding.ItemChoiceBinding;

import java.util.ArrayList;
import java.util.List;

/** Single-choice dialog that eagerly creates every row and returns its selected index. */
public final class ChoiceDialog extends AppCompatDialog {
    public interface OnChoiceSelectedListener {
        void onChoiceSelected(int index);
    }

    public ChoiceDialog(@NonNull Context context, @NonNull CharSequence title,
                        @NonNull List<Object> values, int selectedIndex,
                        @NonNull OnChoiceSelectedListener listener) {
        super(context, R.style.Theme_Rutorushka_ChoiceDialog);
        List<Object> choices = new ArrayList<>(values);

        DialogChoiceBinding binding = DialogChoiceBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.choiceTitle.setText(title);

        LayoutInflater inflater = LayoutInflater.from(context);
        LinearLayout container = binding.choiceContainer;
        View selectedView = null;
        for (int index = 0; index < choices.size(); index++) {
            final int choiceIndex = index;
            ItemChoiceBinding rowBinding = ItemChoiceBinding.inflate(inflater, container, false);
            CheckedTextView row = rowBinding.getRoot();
            boolean selected = index == selectedIndex;
            row.setText(String.valueOf(choices.get(index)));
            row.setChecked(selected);
            row.setActivated(selected);
            row.setOnClickListener(ignored -> {
                listener.onChoiceSelected(choiceIndex);
                dismiss();
            });
            container.addView(row);
            if (selected) {
                selectedView = row;
            }
        }
        binding.choiceCancel.setOnClickListener(ignored -> dismiss());

        View focusTarget = selectedView;
        setOnShowListener(ignored -> {
            Window window = getWindow();
            if (window != null) {
                WindowManager.LayoutParams params = window.getAttributes();
                params.width = Math.min(
                        context.getResources().getDimensionPixelSize(R.dimen.choice_dialog_width),
                        Math.round(context.getResources().getDisplayMetrics().widthPixels * 0.94f));
                params.height = Math.round(
                        context.getResources().getDisplayMetrics().heightPixels * 0.92f);
                params.gravity = Gravity.CENTER;
                window.setAttributes(params);
            }
            if (focusTarget != null) {
                focusTarget.requestFocus();
                focusTarget.post(() -> binding.choiceScroll.smoothScrollTo(0,
                        Math.max(0, focusTarget.getTop()
                                - binding.choiceScroll.getHeight() / 2
                                + focusTarget.getHeight() / 2)));
            } else {
                binding.choiceCancel.requestFocus();
            }
        });
    }

    public static void show(@NonNull MainFragment fragment, int titleRes,
                            @NonNull List<Object> values, int selectedIndex,
                            @NonNull OnChoiceSelectedListener listener) {
        ChoiceDialog dialog = new ChoiceDialog(fragment.requireContext(),
                fragment.getString(titleRes), values, selectedIndex, listener);
        fragment.showTrackedDialog(dialog, null);
        UiApplier.INSTANCE.trackDialog(dialog);
        FullscreenActivity.applyFullscreen(dialog.getWindow());
    }
}
