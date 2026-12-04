package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;

import io.nayuki.qrcodegen.QrCode;

/** Generates QR bitmaps at runtime so settings never ship pre-rendered codes. */
final class QrCodeHelper {
    private static final int QUIET_ZONE = 4;
    private static final int TARGET_SIZE_PIXELS = 640;

    private QrCodeHelper() {
    }

    static BitmapDrawable create(Context context, String content) {
        return create(context, content, TARGET_SIZE_PIXELS);
    }

    static BitmapDrawable create(Context context, String content, int targetPixels) {
        QrCode code = QrCode.encodeText(content, QrCode.Ecc.MEDIUM);
        int moduleCount = code.size + QUIET_ZONE * 2;
        int modulePixels = Math.max(2, targetPixels / moduleCount);
        int sizePixels = moduleCount * modulePixels;

        Bitmap bitmap = Bitmap.createBitmap(sizePixels, sizePixels, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        Paint paint = new Paint();
        paint.setColor(Color.BLACK);
        paint.setStyle(Paint.Style.FILL);
        for (int y = 0; y < code.size; y++) {
            for (int x = 0; x < code.size; x++) {
                if (code.getModule(x, y)) {
                    float left = (x + QUIET_ZONE) * (float) modulePixels;
                    float top = (y + QUIET_ZONE) * (float) modulePixels;
                    canvas.drawRect(left, top, left + modulePixels, top + modulePixels, paint);
                }
            }
        }
        return new BitmapDrawable(context.getResources(), bitmap);
    }

    /** The URL labels in resources omit the scheme for compactness; QR codes need it. */
    static String withHttpsScheme(String value) {
        if (value == null || value.contains("://")) {
            return value == null ? "" : value;
        }
        return "https://" + value;
    }
}
