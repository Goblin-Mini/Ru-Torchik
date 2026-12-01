package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.data.TorrentItem;
import com.github.dimzon.rutorushka.tv.databinding.ItemTorrentRowBinding;

/** Single torrent row used by the main list and related-torrent cards. */
public final class TorrentRowView extends FrameLayout {
    private static final long MAX_COUNT = 999L;

    public interface FavoriteProvider {
        boolean isFavorite(TorrentItem item);
    }

    private final ItemTorrentRowBinding binding;

    public TorrentRowView(Context context) {
        super(context);
        binding = ItemTorrentRowBinding.inflate(LayoutInflater.from(context), this, true);
    }

    public void bind(TorrentItem item,
                     @Nullable FavoriteProvider favoriteProvider,
                     @Nullable OnClickListener clickListener,
                     @Nullable OnKeyListener keyListener) {
        binding.torrentTitle.setText(item.getTitle());
        binding.torrentSize.setText(item.getSize());
        binding.torrentSeeds.setText(getContext().getString(
                R.string.seed_count, capCount(item.getSeeds())));
        binding.torrentLeechers.setText(getContext().getString(
                R.string.leech_count, capCount(item.getLeechers())));
        // Keep the star line reserved so the size stays on the same line as the seeds
        // whether or not this torrent is a favorite.
        binding.torrentFavorite.setVisibility(
                favoriteProvider != null && favoriteProvider.isFavorite(item)
                        ? View.VISIBLE : View.INVISIBLE);
        binding.getRoot().setOnClickListener(clickListener);
        binding.getRoot().setOnKeyListener(keyListener);
        UiApplier.INSTANCE.bind(this);
    }

    private static String capCount(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        try {
            return String.valueOf(Math.max(0L, Math.min(MAX_COUNT, Long.parseLong(value))));
        } catch (NumberFormatException ignored) {
            return value;
        }
    }
}
