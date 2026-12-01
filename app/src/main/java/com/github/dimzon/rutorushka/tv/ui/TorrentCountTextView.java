package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.graphics.Paint;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;

/**
 * A seed/leech count label whose width mirrors the CSS {@code ch} unit: three advances of
 * the current font's {@code 0}, plus the arrow glyph. The fixed width keeps the numeric
 * column aligned across rows.
 */
public final class TorrentCountTextView extends AppCompatTextView {
    private static final int ZERO_UNITS = 3;
    private static final String ZERO = "0";
    private static final String UP_ARROW = "\u25B2";
    private static final String DOWN_ARROW = "\u25BC";

    public TorrentCountTextView(Context context) {
        this(context, null);
    }

    public TorrentCountTextView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TorrentCountTextView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        Paint paint = getPaint();
        float zeroWidth = paint.measureText(ZERO);
        float arrowWidth = Math.max(paint.measureText(UP_ARROW),
                paint.measureText(DOWN_ARROW));
        int desiredWidth = Math.round(zeroWidth * ZERO_UNITS + arrowWidth)
                + getPaddingLeft() + getPaddingRight();
        super.onMeasure(MeasureSpec.makeMeasureSpec(desiredWidth, MeasureSpec.EXACTLY),
                heightMeasureSpec);
    }
}
