package com.github.dimzon.rutorushka.tv.ui;

import android.app.Dialog;
import android.content.Context;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import com.github.dimzon.rutorushka.tv.databinding.DialogQrFullscreenBinding;

/** Full-screen QR viewer. Deliberately not tracked by UiApplier: its size is fixed
 *  in screen pixels and must not depend on the interface scale setting. */
final class QrFullscreenDialog {
    private QrFullscreenDialog() {
    }

    static void show(Context context, String title, String content) {
        DialogQrFullscreenBinding binding =
                DialogQrFullscreenBinding.inflate(LayoutInflater.from(context));

        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager manager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (manager != null) {
            manager.getDefaultDisplay().getMetrics(metrics);
        }
        int available = Math.min(metrics.heightPixels - 300, metrics.widthPixels - 48);
        int size = Math.max(480, available);

        ViewGroup.LayoutParams params = binding.qrFullscreenImage.getLayoutParams();
        params.width = size;
        params.height = size;
        binding.qrFullscreenImage.setLayoutParams(params);
        binding.qrFullscreenImage.setImageDrawable(
                QrCodeHelper.create(context, content, size));
        binding.qrFullscreenLabel.setText(title);

        Dialog dialog = new Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(binding.getRoot());
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
        }
        dialog.setCanceledOnTouchOutside(true);
        binding.qrFullscreenClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
        binding.qrFullscreenClose.requestFocus();
    }
}
