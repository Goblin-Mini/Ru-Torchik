package com.github.dimzon.rutorushka.tv.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Applies the current appearance once from per-view XML/programmatic baselines.
 * Baselines are weakly held so recycled and dismissed views are not retained.
 */
public final class UiApplier {
    public static final UiApplier INSTANCE = new UiApplier();

    private static final String REGULAR_FONT = "fonts/Play-Regular.ttf";
    private static final String BOLD_FONT = "fonts/Play-Bold.ttf";
    private static final String NARROW_REGULAR_FONT = "fonts/PT_Sans-Narrow-Web-Regular.ttf";
    private static final String NARROW_BOLD_FONT = "fonts/PT_Sans-Narrow-Web-Bold.ttf";
    private static final Map<AppearanceState.FontType, Typeface[]> FONT_CACHE =
            new EnumMap<>(AppearanceState.FontType.class);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private final Map<View, Baseline> baselines = new WeakHashMap<>();
    private final Map<View, Boolean> pendingBinds = new WeakHashMap<>();

    private UiApplier() {
    }

    public void bind(@Nullable View view) {
        if (view == null) {
            return;
        }
        if (Looper.myLooper() != Looper.getMainLooper()) {
            view.post(() -> bind(view));
            return;
        }
        bindOnMainThread(view);
    }

    public void refreshAll() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN_HANDLER.post(this::refreshAll);
            return;
        }
        List<View> views = new ArrayList<>(baselines.keySet());
        for (View view : views) {
            bind(view);
        }
    }

    /** Tracks a dialog decor after it is attached, without replacing its existing listeners. */
    public void trackDialog(@Nullable Dialog dialog) {
        if (dialog == null) {
            return;
        }
        Window window = dialog.getWindow();
        if (window == null) {
            return;
        }
        View decor = window.getDecorView();
        decor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
                view.post(() -> bind(view));
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                pendingBinds.remove(view);
            }
        });
        decor.post(() -> {
            if (decor.isAttachedToWindow()) {
                bind(decor);
            }
        });
    }

    @Nullable
    public Typeface getCurrentTypeface(Context context, boolean boldStyle) {
        return getTypeface(context, AppearanceState.INSTANCE.getFontType(), boldStyle);
    }

    /** Fixed Play typeface for controls that must not depend on the interface font setting. */
    @Nullable
    public Typeface getPlayTypeface(Context context, boolean boldStyle) {
        return getTypeface(context, AppearanceState.FontType.PLAY, boldStyle);
    }

    private void bindOnMainThread(View view) {
        Baseline baseline = baselines.get(view);
        if (baseline == null) {
            if (view.getLayoutParams() == null) {
                if (pendingBinds.put(view, Boolean.TRUE) == null) {
                    view.post(() -> {
                        pendingBinds.remove(view);
                        bind(view);
                    });
                }
                return;
            }
            baseline = new Baseline(view);
            baselines.put(view, baseline);
        }
        baseline.apply(view, AppearanceState.INSTANCE.getScale());
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                bindOnMainThread(group.getChildAt(index));
            }
        }
    }

    private static final class Baseline {
        private final float textSizePx;
        private final int paddingLeft;
        private final int paddingTop;
        private final int paddingRight;
        private final int paddingBottom;
        private final int minimumWidth;
        private final int minimumHeight;
        private final int width;
        private final int height;
        private final int leftMargin;
        private final int topMargin;
        private final int rightMargin;
        private final int bottomMargin;
        private final int drawablePadding;
        private final Typeface originalTypeface;
        private final int originalStyle;
        private final Map<Drawable, DrawableSize> compoundDrawableSizes = new WeakHashMap<>();

        private Baseline(View view) {
            if (view instanceof TextView) {
                TextView textView = (TextView) view;
                textSizePx = textView.getTextSize();
                drawablePadding = textView.getCompoundDrawablePadding();
                originalTypeface = textView.getTypeface();
                originalStyle = originalTypeface == null
                        ? Typeface.NORMAL : originalTypeface.getStyle();
                captureCompoundDrawables(textView.getCompoundDrawablesRelative());
            } else {
                textSizePx = 0.0f;
                drawablePadding = 0;
                originalTypeface = null;
                originalStyle = Typeface.NORMAL;
            }
            paddingLeft = view.getPaddingLeft();
            paddingTop = view.getPaddingTop();
            paddingRight = view.getPaddingRight();
            paddingBottom = view.getPaddingBottom();
            minimumWidth = view.getMinimumWidth();
            minimumHeight = view.getMinimumHeight();
            ViewGroup.LayoutParams params = view.getLayoutParams();
            width = params == null ? 0 : params.width;
            height = params == null ? 0 : params.height;
            if (params instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
                leftMargin = margins.leftMargin;
                topMargin = margins.topMargin;
                rightMargin = margins.rightMargin;
                bottomMargin = margins.bottomMargin;
            } else {
                leftMargin = 0;
                topMargin = 0;
                rightMargin = 0;
                bottomMargin = 0;
            }
        }

        private void apply(View view, UiScale scale) {
            float spatialFactor = scale.getSpatialFactor();
            if (view instanceof TextView) {
                applyText((TextView) view, scale.getFactor(), spatialFactor);
            }
            setPaddingIfChanged(view,
                    scale(paddingLeft, spatialFactor), scale(paddingTop, spatialFactor),
                    scale(paddingRight, spatialFactor), scale(paddingBottom, spatialFactor));
            setMinimumIfChanged(view,
                    scale(minimumWidth, spatialFactor), scale(minimumHeight, spatialFactor));

            ViewGroup.LayoutParams params = view.getLayoutParams();
            // The dialog decor's LayoutParams are the window attributes themselves. Scaling
            // width/height here changes the window size behind Window's back, without
            // Window.setAttributes() and without any callback/stack trace.
            if (params != null && !(params instanceof WindowManager.LayoutParams)) {
                int scaledWidth = scaleFixedDimension(width, spatialFactor);
                int scaledHeight = scaleFixedDimension(height, spatialFactor);
                boolean layoutParamsChanged = params.width != scaledWidth
                        || params.height != scaledHeight;
                params.width = scaledWidth;
                params.height = scaledHeight;
                if (params instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
                    int scaledLeft = scaleMargin(leftMargin, spatialFactor);
                    int scaledTop = scaleMargin(topMargin, spatialFactor);
                    int scaledRight = scaleMargin(rightMargin, spatialFactor);
                    int scaledBottom = scaleMargin(bottomMargin, spatialFactor);
                    layoutParamsChanged |= margins.leftMargin != scaledLeft
                            || margins.topMargin != scaledTop
                            || margins.rightMargin != scaledRight
                            || margins.bottomMargin != scaledBottom;
                    margins.leftMargin = scaledLeft;
                    margins.topMargin = scaledTop;
                    margins.rightMargin = scaledRight;
                    margins.bottomMargin = scaledBottom;
                }
                if (layoutParamsChanged) {
                    view.setLayoutParams(params);
                }
            }
        }

        private void applyText(TextView textView, float factor, float spatialFactor) {
            if (textSizePx > 0.0f) {
                float scaledTextSize = textSizePx * factor;
                if (Float.compare(textView.getTextSize(), scaledTextSize) != 0) {
                    textView.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaledTextSize);
                }
            }
            Typeface selected = getTypeface(textView.getContext(),
                    AppearanceState.INSTANCE.getFontType(),
                    (originalStyle & Typeface.BOLD) != 0);
            Typeface target = selected == null ? originalTypeface : selected;
            if (target == null) {
                target = Typeface.DEFAULT;
            }
            Typeface styledTarget = Typeface.create(target, originalStyle);
            if (!typefacesEqual(textView.getTypeface(), styledTarget)) {
                textView.setTypeface(styledTarget);
            }

            Drawable[] drawables = textView.getCompoundDrawablesRelative();
            for (Drawable drawable : drawables) {
                if (drawable != null && !compoundDrawableSizes.containsKey(drawable)) {
                    compoundDrawableSizes.put(drawable, sizeOf(drawable));
                }
            }
            Drawable[] scaled = new Drawable[drawables.length];
            for (int index = 0; index < drawables.length; index++) {
                Drawable drawable = drawables[index];
                if (drawable == null) {
                    continue;
                }
                Drawable ownedDrawable = drawable.mutate();
                DrawableSize size = compoundDrawableSizes.get(ownedDrawable);
                if (size == null) {
                    size = sizeOf(ownedDrawable);
                    compoundDrawableSizes.put(ownedDrawable, size);
                }
                ownedDrawable.setBounds(0, 0,
                        scale(size.width, spatialFactor), scale(size.height, spatialFactor));
                scaled[index] = ownedDrawable;
            }
            textView.setCompoundDrawablesRelative(scaled[0], scaled[1], scaled[2], scaled[3]);
            // Some framework versions reset compound bounds inside the setter.
            for (Drawable drawable : textView.getCompoundDrawablesRelative()) {
                if (drawable != null) {
                    DrawableSize size = compoundDrawableSizes.get(drawable);
                    if (size != null) {
                        drawable.setBounds(0, 0,
                                scale(size.width, spatialFactor), scale(size.height, spatialFactor));
                    }
                }
            }
            int scaledDrawablePadding = scale(drawablePadding, spatialFactor);
            if (textView.getCompoundDrawablePadding() != scaledDrawablePadding) {
                textView.setCompoundDrawablePadding(scaledDrawablePadding);
            }
        }

        private void captureCompoundDrawables(Drawable[] drawables) {
            for (Drawable drawable : drawables) {
                if (drawable != null) {
                    compoundDrawableSizes.put(drawable, sizeOf(drawable));
                }
            }
        }

        private static int scaleFixedDimension(int value, float factor) {
            return value > 0 ? scale(value, factor) : value;
        }

        private static int scaleMargin(int value, float factor) {
            return value >= 0 ? scale(value, factor) : value;
        }

        private static int scale(int value, float factor) {
            return Math.max(0, Math.round(value * factor));
        }

        private static void setPaddingIfChanged(View view, int left, int top, int right, int bottom) {
            if (view.getPaddingLeft() != left || view.getPaddingTop() != top
                    || view.getPaddingRight() != right || view.getPaddingBottom() != bottom) {
                view.setPadding(left, top, right, bottom);
            }
        }

        private static void setMinimumIfChanged(View view, int width, int height) {
            if (view.getMinimumWidth() != width || view.getMinimumHeight() != height) {
                view.setMinimumWidth(width);
                view.setMinimumHeight(height);
            }
        }

        private static boolean typefacesEqual(Typeface first, Typeface second) {
            return first == second || (first != null && first.equals(second));
        }
    }

    private static final class DrawableSize {
        private final int width;
        private final int height;

        private DrawableSize(int width, int height) {
            this.width = width;
            this.height = height;
        }
    }

    private static DrawableSize sizeOf(Drawable drawable) {
        int width = drawable.getBounds().width();
        int height = drawable.getBounds().height();
        if (width <= 0) {
            width = drawable.getIntrinsicWidth();
        }
        if (height <= 0) {
            height = drawable.getIntrinsicHeight();
        }
        return new DrawableSize(width, height);
    }

    @Nullable
    private static Typeface getTypeface(Context context, AppearanceState.FontType fontType,
                                        boolean boldStyle) {
        synchronized (FONT_CACHE) {
            Typeface[] fonts = FONT_CACHE.get(fontType);
            if (fonts == null) {
                fonts = new Typeface[2];
                if (fontType == AppearanceState.FontType.PLAY) {
                    fonts[0] = load(context, REGULAR_FONT);
                    fonts[1] = load(context, BOLD_FONT);
                } else if (fontType == AppearanceState.FontType.PT_SANS_NARROW) {
                    fonts[0] = load(context, NARROW_REGULAR_FONT);
                    fonts[1] = load(context, NARROW_BOLD_FONT);
                }
                FONT_CACHE.put(fontType, fonts);
            }
            return fonts[boldStyle ? 1 : 0];
        }
    }

    @Nullable
    private static Typeface load(Context context, String assetPath) {
        try {
            return Typeface.createFromAsset(context.getApplicationContext().getAssets(), assetPath);
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }
}
