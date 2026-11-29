package com.github.dimzon.rutorushka.tv.ui;

import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.data.TorrentItem;
import com.github.dimzon.rutorushka.tv.data.TorrentJsonCodec;
import com.github.dimzon.rutorushka.tv.databinding.ItemTorrentRowBinding;

import java.util.Objects;

public final class TorrentListAdapter extends ListAdapter<TorrentItem, TorrentListAdapter.ViewHolder> {
    public interface OnItemClickListener {
        void onItemClick(TorrentItem item);
    }

    public interface OnLastItemDownListener {
        boolean onLastItemDown();
    }

    public interface FavoriteLookup {
        boolean isFavorite(long torrentId);
    }

    private final OnItemClickListener clickListener;
    private final OnItemClickListener rightActionListener;
    private final OnLastItemDownListener lastItemDownListener;
    private FavoriteLookup favoriteLookup = torrentId -> false;

    public TorrentListAdapter(OnItemClickListener clickListener,
                              OnItemClickListener rightActionListener,
                              OnLastItemDownListener lastItemDownListener) {
        super(new DiffCallback());
        this.clickListener = clickListener;
        this.rightActionListener = rightActionListener;
        this.lastItemDownListener = lastItemDownListener;
    }

    public void setFavoriteLookup(FavoriteLookup lookup) {
        favoriteLookup = lookup == null ? torrentId -> false : lookup;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTorrentRowBinding binding = ItemTorrentRowBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTorrentRowBinding binding;

        ViewHolder(ItemTorrentRowBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(TorrentItem item) {
            binding.torrentTitle.setText(item.getTitle());
            binding.torrentSize.setText(item.getSize());
            binding.torrentSeeds.setText(itemView.getContext().getString(
                    R.string.seed_count, capCount(item.getSeeds())));
            binding.torrentLeechers.setText(itemView.getContext().getString(
                    R.string.leech_count, capCount(item.getLeechers())));
            bindFavorite(item);
            itemView.setOnClickListener(v -> clickListener.onItemClick(item));
            itemView.setOnKeyListener((v, keyCode, event) -> onRowKey(item, keyCode, event));
            UiApplier.INSTANCE.bind(itemView);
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

        void bindFavorite(TorrentItem item) {
            binding.torrentFavorite.setVisibility(
                    favoriteLookup.isFavorite(torrentIdOf(item)) ? View.VISIBLE : View.GONE);
        }
    }

    static String capCount(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        try {
            return String.valueOf(Math.max(0L, Math.min(999L, Long.parseLong(value))));
        } catch (NumberFormatException ignored) {
            return value;
        }
    }

    private static long torrentIdOf(TorrentItem item) {
        try {
            return TorrentJsonCodec.extractTorrentId(item.getDetailUrl());
        } catch (IllegalArgumentException exception) {
            return Long.MIN_VALUE;
        }
    }

    private static final class DiffCallback extends DiffUtil.ItemCallback<TorrentItem> {
        @Override
        public boolean areItemsTheSame(@NonNull TorrentItem oldItem,
                                       @NonNull TorrentItem newItem) {
            return torrentIdOf(oldItem) == torrentIdOf(newItem);
        }

        @Override
        public boolean areContentsTheSame(@NonNull TorrentItem oldItem,
                                          @NonNull TorrentItem newItem) {
            return Objects.equals(oldItem, newItem);
        }
    }
}
