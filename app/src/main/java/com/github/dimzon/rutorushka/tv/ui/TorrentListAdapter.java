package com.github.dimzon.rutorushka.tv.ui;

import android.view.KeyEvent;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.data.TorrentItem;
import com.github.dimzon.rutorushka.tv.data.TorrentJsonCodec;

import java.util.Objects;

public final class TorrentListAdapter extends ListAdapter<TorrentItem, TorrentListAdapter.ViewHolder> {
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

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TorrentRowView row = new TorrentRowView(parent.getContext());
        row.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return new ViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final TorrentRowView row;

        ViewHolder(TorrentRowView row) {
            super(row);
            this.row = row;
        }

        void bind(TorrentItem item) {
            row.bind(item, TorrentItem::isFavorite,
                    v -> clickListener.onItemClick(item),
                    (v, keyCode, event) -> onRowKey(item, keyCode, event));
        }

        private boolean onRowKey(TorrentItem item, int keyCode, KeyEvent event) {
            boolean initialDown = event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getRepeatCount() == 0;
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (initialDown) {
                    rightActionListener.onItemClick(item);
                }
                return true;
            }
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

    private static final class DiffCallback extends DiffUtil.ItemCallback<TorrentItem> {
        @Override
        public boolean areItemsTheSame(@NonNull TorrentItem oldItem,
                                       @NonNull TorrentItem newItem) {
            return oldItem.getTorrentId() == newItem.getTorrentId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull TorrentItem oldItem,
                                          @NonNull TorrentItem newItem) {
            return Objects.equals(oldItem, newItem);
        }
    }
}
