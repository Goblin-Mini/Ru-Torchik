package com.github.dimzon.rutorushka.tv.ui;

import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.data.TorrentItem;

import java.util.Objects;

public final class TorrentListAdapter extends ListAdapter<TorrentItem, RecyclerView.ViewHolder> {
    private static final int TYPE_TORRENT = 0;
    private static final int TYPE_SECTION = 1;

    public interface OnItemClickListener {
        void onItemClick(TorrentItem item);
    }

    public interface OnLastItemDownListener {
        boolean onLastItemDown();
    }

    private final OnItemClickListener clickListener;
    private final OnItemClickListener rightActionListener;
    private final OnLastItemDownListener lastItemDownListener;

    public TorrentListAdapter(OnItemClickListener clickListener,
                              OnItemClickListener rightActionListener,
                              OnLastItemDownListener lastItemDownListener) {
        super(new DiffCallback());
        this.clickListener = clickListener;
        this.rightActionListener = rightActionListener;
        this.lastItemDownListener = lastItemDownListener;
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).isSectionHeader() ? TYPE_SECTION : TYPE_TORRENT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_SECTION) {
            TextView heading = new TextView(parent.getContext());
            int horizontal = Math.round(12 * parent.getResources().getDisplayMetrics().density);
            int vertical = Math.round(14 * parent.getResources().getDisplayMetrics().density);
            heading.setPadding(horizontal, vertical, horizontal, vertical);
            heading.setTextSize(18);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            TypedValue accent = new TypedValue();
            if (parent.getContext().getTheme().resolveAttribute(
                    androidx.appcompat.R.attr.colorAccent, accent, true)) {
                heading.setTextColor(accent.data);
            }
            heading.setFocusable(false);
            heading.setFocusableInTouchMode(false);
            heading.setLayoutParams(new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new SectionViewHolder(heading);
        }
        TorrentRowView row = new TorrentRowView(parent.getContext());
        row.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return new TorrentViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        TorrentItem item = getItem(position);
        if (holder instanceof SectionViewHolder) {
            ((SectionViewHolder) holder).heading.setText(item.getTitle());
        } else {
            ((TorrentViewHolder) holder).bind(item);
        }
    }

    final class TorrentViewHolder extends RecyclerView.ViewHolder {
        private final TorrentRowView row;

        TorrentViewHolder(TorrentRowView row) {
            super(row);
            this.row = row;
        }

        void bind(TorrentItem item) {
            row.bind(item, TorrentItem::isFavorite,
                    v -> clickListener.onItemClick(item),
                    (v, keyCode, event) -> onRowKey(keyCode, event));
            // Keep DPAD_LEFT/RIGHT available for focus navigation in every section.
            // Favorite toggling is consistently performed by long-pressing OK.
            row.setOnLongClickListener(v -> {
                rightActionListener.onItemClick(item);
                return true;
            });
        }

        private boolean onRowKey(int keyCode, KeyEvent event) {
            boolean initialDown = event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getRepeatCount() == 0;
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                    && getBindingAdapterPosition() == getItemCount() - 1) {
                if (initialDown) {
                    return lastItemDownListener.onLastItemDown();
                }
                return true;
            }
            return false;
        }
    }

    static final class SectionViewHolder extends RecyclerView.ViewHolder {
        final TextView heading;

        SectionViewHolder(TextView heading) {
            super(heading);
            this.heading = heading;
        }
    }

    private static final class DiffCallback extends DiffUtil.ItemCallback<TorrentItem> {
        @Override
        public boolean areItemsTheSame(@NonNull TorrentItem oldItem,
                                       @NonNull TorrentItem newItem) {
            return oldItem.getTorrentId() == newItem.getTorrentId()
                    && oldItem.isSectionHeader() == newItem.isSectionHeader();
        }

        @Override
        public boolean areContentsTheSame(@NonNull TorrentItem oldItem,
                                          @NonNull TorrentItem newItem) {
            return Objects.equals(oldItem, newItem);
        }
    }
}