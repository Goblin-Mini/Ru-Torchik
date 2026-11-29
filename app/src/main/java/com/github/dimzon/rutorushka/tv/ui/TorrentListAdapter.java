package com.github.dimzon.rutorushka.tv.ui;

import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.data.TorrentItem;
import com.github.dimzon.rutorushka.tv.databinding.ItemTorrentRowBinding;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;

public final class TorrentListAdapter extends ListAdapter<TorrentItem, TorrentListAdapter.ViewHolder> {
    public interface OnItemClickListener {
        void onItemClick(TorrentItem item);
    }

    public interface OnLastItemDownListener {
        boolean onLastItemDown();
    }

    private static final String FAVORITE_PAYLOAD = "favorite";

    private final OnItemClickListener clickListener;
    private final OnItemClickListener rightActionListener;
    private final OnLastItemDownListener lastItemDownListener;
    private Set<String> favoriteUrls = Collections.emptySet();
    private UiScale uiScale = UiScale.LEVEL_1;

    public TorrentListAdapter(OnItemClickListener clickListener,
                              OnItemClickListener rightActionListener,
                              OnLastItemDownListener lastItemDownListener) {
        super(new DiffCallback());
        this.clickListener = clickListener;
        this.rightActionListener = rightActionListener;
        this.lastItemDownListener = lastItemDownListener;
    }

    public void setFavoriteUrls(Set<String> urls) {
        Set<String> previous = favoriteUrls;
        favoriteUrls = urls;
        for (int position = 0; position < getItemCount(); position++) {
            TorrentItem item = getItem(position);
            if (previous.contains(item.getDetailUrl()) != urls.contains(item.getDetailUrl())) {
                notifyItemChanged(position, FAVORITE_PAYLOAD);
            }
        }
    }

    public void setUiScale(UiScale value) {
        if (uiScale == value) {
            return;
        }
        uiScale = value;
        notifyItemRangeChanged(0, getItemCount(), SCALE_PAYLOAD);
    }

    private static final Object SCALE_PAYLOAD = new Object();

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

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position,
                                 @NonNull java.util.List<Object> payloads) {
        TorrentItem item = getItem(position);
        if (payloads.contains(FAVORITE_PAYLOAD)) {
            holder.bindFavorite(item);
        } else if (payloads.contains(SCALE_PAYLOAD)) {
            holder.bindScale();
            holder.bindFavorite(item);
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    public static void applyTorrentRowScale(View view, UiScale scale) {
        float density = view.getResources().getDisplayMetrics().density;
        TextView title = view.findViewById(R.id.torrent_title);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, scale.getTorrentTitleSp());
        int[] metaIds = {R.id.torrent_size, R.id.torrent_seeds, R.id.torrent_leechers};
        for (int id : metaIds) {
            ((TextView) view.findViewById(id)).setTextSize(
                    TypedValue.COMPLEX_UNIT_SP, scale.getTorrentMetaSp());
        }
        int padding = Math.round(scale.getTorrentPaddingDp() * density);
        view.setPadding(padding, padding, padding, padding);
        view.setMinimumHeight(Math.round(scale.getTorrentMinHeightDp() * density));
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams marginParams = (ViewGroup.MarginLayoutParams) params;
            marginParams.bottomMargin = Math.round(scale.getTorrentMarginDp() * density);
            view.setLayoutParams(marginParams);
        }
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTorrentRowBinding binding;

        ViewHolder(ItemTorrentRowBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bindScale() {
            applyTorrentRowScale(itemView, uiScale);
        }

        void bind(TorrentItem item) {
            bindScale();
            binding.torrentTitle.setText(item.getTitle());
            binding.torrentSize.setText(item.getSize());
            binding.torrentSeeds.setText(itemView.getContext().getString(
                    R.string.seed_count, item.getSeeds()));
            binding.torrentLeechers.setText(itemView.getContext().getString(
                    R.string.leech_count, item.getLeechers()));
            bindFavorite(item);
            itemView.setOnClickListener(v -> clickListener.onItemClick(item));
            itemView.setOnKeyListener((v, keyCode, event) -> onRowKey(item, keyCode, event));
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
                    lastItemDownListener.onLastItemDown();
                }
                return true;
            }
            return false;
        }

        void bindFavorite(TorrentItem item) {
            binding.torrentFavorite.setVisibility(
                    favoriteUrls.contains(item.getDetailUrl()) ? View.VISIBLE : View.GONE);
        }
    }

    private static final class DiffCallback extends DiffUtil.ItemCallback<TorrentItem> {
        @Override
        public boolean areItemsTheSame(@NonNull TorrentItem oldItem,
                                       @NonNull TorrentItem newItem) {
            return Objects.equals(oldItem.getDetailUrl(), newItem.getDetailUrl());
        }

        @Override
        public boolean areContentsTheSame(@NonNull TorrentItem oldItem,
                                          @NonNull TorrentItem newItem) {
            return Objects.equals(oldItem, newItem);
        }
    }
}
