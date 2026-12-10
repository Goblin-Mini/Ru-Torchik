package com.github.dimzon.rutorushka.tv.ui;

import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.data.TorrentItem;

import java.util.ArrayList;
import java.util.List;

/** Two-column Top layout: each cell owns one complete category and its torrent rows. */
public final class TopCategoryAdapter extends RecyclerView.Adapter<TopCategoryAdapter.CategoryHolder> {
    public interface ItemListener {
        void onItem(TorrentItem item);
    }

    private final ItemListener clickListener;
    private final ItemListener rightActionListener;
    private final List<Category> categories = new ArrayList<>();
    private final List<TorrentItem> flatItems = new ArrayList<>();

    public TopCategoryAdapter(ItemListener clickListener, ItemListener rightActionListener) {
        this.clickListener = clickListener;
        this.rightActionListener = rightActionListener;
        setHasStableIds(false);
    }

    public void submitList(@Nullable List<TorrentItem> items) {
        categories.clear();
        flatItems.clear();
        Category current = null;
        if (items != null) {
            for (TorrentItem item : items) {
                if (item == null) continue;
                flatItems.add(item);
                if (item.isSectionHeader()) {
                    current = new Category(item.getTitle());
                    categories.add(current);
                } else if (current != null) {
                    current.items.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    @NonNull
    @Override
    public CategoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LinearLayout column = new LinearLayout(parent.getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        column.setFocusable(false);
        int horizontal = Math.round(5 * parent.getResources().getDisplayMetrics().density);
        column.setPadding(horizontal, 0, horizontal, Math.round(12
                * parent.getResources().getDisplayMetrics().density));
        column.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return new CategoryHolder(column);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryHolder holder, int position) {
        holder.bind(categories.get(position));
    }

    public void focusTorrentAt(@NonNull RecyclerView recyclerView, int flatPosition) {
        if (categories.isEmpty()) return;
        int safe = Math.max(0, Math.min(flatPosition, flatItems.size() - 1));
        int categoryIndex = 0;
        int itemIndex = 0;
        int cursor = -1;
        for (int i = 0; i < categories.size(); i++) {
            Category category = categories.get(i);
            int headerPosition = findHeaderPosition(category);
            int start = headerPosition + 1;
            int end = start + category.items.size();
            if (safe >= start && safe < end) {
                categoryIndex = i;
                itemIndex = safe - start;
                cursor = safe;
                break;
            }
            if (cursor < 0 && safe <= headerPosition) {
                categoryIndex = i;
                itemIndex = 0;
                cursor = safe;
                break;
            }
        }
        final int targetCategory = categoryIndex;
        final int targetItem = itemIndex;
        recyclerView.scrollToPosition(targetCategory);
        recyclerView.post(() -> {
            RecyclerView.ViewHolder holder = recyclerView.findViewHolderForAdapterPosition(targetCategory);
            if (holder instanceof CategoryHolder) {
                ((CategoryHolder) holder).requestTorrentFocus(targetItem);
            }
        });
    }

    public int getFlatPositionForView(int categoryPosition, View focusedView) {
        if (categoryPosition < 0 || categoryPosition >= categories.size()) return 0;
        int offset = 0;
        for (int i = 0; i < categoryPosition; i++) {
            offset += 1 + categories.get(i).items.size();
        }
        Category category = categories.get(categoryPosition);
        View current = focusedView;
        while (current != null && current.getParent() instanceof View
                && !(current.getParent() instanceof LinearLayout
                && ((LinearLayout) current.getParent()).getParent() instanceof CategoryHolder)) {
            current = (View) current.getParent();
        }
        for (int i = 0; i < category.items.size(); i++) {
            if (category.rows.get(i) == current || category.rows.get(i).hasFocus()) {
                return offset + 1 + i;
            }
        }
        return offset + 1;
    }

    private int findHeaderPosition(Category target) {
        int offset = 0;
        for (Category category : categories) {
            if (category == target) return offset;
            offset += 1 + category.items.size();
        }
        return 0;
    }

    final class CategoryHolder extends RecyclerView.ViewHolder {
        private final LinearLayout column;
        private final TextView heading;
        private final LinearLayout rows = new LinearLayout(itemView.getContext());
        private final List<TorrentRowView> rowViews = new ArrayList<>();

        CategoryHolder(LinearLayout column) {
            super(column);
            this.column = column;
            heading = new TextView(column.getContext());
            int horizontal = Math.round(8 * column.getResources().getDisplayMetrics().density);
            int vertical = Math.round(10 * column.getResources().getDisplayMetrics().density);
            heading.setPadding(horizontal, vertical, horizontal, vertical);
            heading.setTextSize(18);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            TypedValue accent = new TypedValue();
            if (column.getContext().getTheme().resolveAttribute(
                    androidx.appcompat.R.attr.colorAccent, accent, true)) {
                heading.setTextColor(accent.data);
            }
            heading.setFocusable(false);
            rows.setOrientation(LinearLayout.VERTICAL);
            column.addView(heading, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            column.addView(rows, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        void bind(Category category) {
            heading.setText(category.title);
            rows.removeAllViews();
            rowViews.clear();
            category.rows.clear();
            for (TorrentItem item : category.items) {
                TorrentRowView row = new TorrentRowView(column.getContext());
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                row.bind(item, TorrentItem::isFavorite,
                        v -> clickListener.onItem(item),
                        (v, keyCode, event) -> {
                            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                                if (event.getAction() == KeyEvent.ACTION_DOWN
                                        && event.getRepeatCount() == 0) {
                                    rightActionListener.onItem(item);
                                }
                                return true;
                            }
                            return false;
                        });
                rows.addView(row);
                rowViews.add(row);
                category.rows.add(row);
            }
        }

        void requestTorrentFocus(int itemIndex) {
            if (rowViews.isEmpty()) return;
            rowViews.get(Math.max(0, Math.min(itemIndex, rowViews.size() - 1))).requestFocus();
        }
    }

    private static final class Category {
        final String title;
        final List<TorrentItem> items = new ArrayList<>();
        final List<TorrentRowView> rows = new ArrayList<>();
        Category(String title) { this.title = title; }
    }
}
