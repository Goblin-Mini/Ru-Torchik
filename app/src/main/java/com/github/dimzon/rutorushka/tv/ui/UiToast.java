package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;

/** Compact toast that does not inflate platform/AppCompat layouts on old TV devices. */
public final class UiToast {
    private UiToast() {
    }

    public static void show(Context context, CharSequence message, int duration) {
        if (context == null || message == null || message.length() == 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        TextView view = new TextView(appContext);
        view.setText(message);
        view.setTextColor(Color.WHITE);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        int padding = Math.round(20 * appContext.getResources().getDisplayMetrics().density);
        view.setPadding(padding, padding / 2, padding, padding / 2);
        view.setGravity(Gravity.CENTER);
        view.setMaxWidth(Math.round(appContext.getResources().getDisplayMetrics().widthPixels * 0.82f));
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xF02E7D32);
        background.setCornerRadius(8 * appContext.getResources().getDisplayMetrics().density);
        background.setStroke(Math.round(2 * appContext.getResources().getDisplayMetrics().density), 0xFFA5D6A7);
        view.setBackground(background);

        Toast toast = new Toast(appContext);
        toast.setView(view);
        toast.setDuration(duration);
        toast.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0,
                Math.round(48 * appContext.getResources().getDisplayMetrics().density));
        toast.show();
    }
}
