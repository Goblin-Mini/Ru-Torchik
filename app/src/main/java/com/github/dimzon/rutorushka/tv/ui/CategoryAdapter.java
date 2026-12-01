package com.github.dimzon.rutorushka.tv.ui;

import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.databinding.ItemCategoryBinding;
import com.github.dimzon.rutorushka.tv.databinding.ItemCategorySettingsBinding;

import java.util.List;

public final class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {
    private static final int VIEW_TYPE_CATEGORY = 0;
    private static final int VIEW_TYPE_SETTINGS = 1;
    private static final Object PAYLOAD_SELECTION = new Object();

    public interface OnSectionClickListener {
        void onSectionClick(RutorSection section);
    }

    public interface OnSectionFocusedListener {
        void onSectionFocused(RutorSection section);
    }

    public interface OnSectionLongClickListener {
        void onSectionLongClick(RutorSection section);
    }

    /** Handles rail keys before the row turns them into clicks (used by the reorder mode). */
    public interface OnSectionKeyListener {
        boolean onSectionKey(RutorSection section, int keyCode, KeyEvent event);
    }

    private final List<RutorSection> sections;
    private final OnSectionClickListener clickListener;
    @Nullable
    private OnSectionFocusedListener focusedListener;
    @Nullable
    private OnSectionLongClickListener longClickListener;
    @Nullable
    private OnSectionKeyListener keyListener;
    private boolean focusSelectionEnabled = true;
    private int selectedPosition = RecyclerView.NO_POSITION;

    public CategoryAdapter(List<RutorSection> sections, OnSectionClickListener clickListener) {
        this.sections = sections;
        this.clickListener = clickListener;
    }

    public void setOnSectionFocusedListener(@Nullable OnSectionFocusedListener listener) {
        focusedListener = listener;
    }

    public void setOnSectionLongClickListener(@Nullable OnSectionLongClickListener listener) {
        longClickListener = listener;
    }

    public void setOnSectionKeyListener(@Nullable OnSectionKeyListener listener) {
        keyListener = listener;
    }

    public void setFocusSelectionEnabled(boolean enabled) {
        focusSelectionEnabled = enabled;
    }

    public void replaceSections(@NonNull List<RutorSection> ordered, RutorSection selected) {
        sections.clear();
        sections.addAll(ordered);
        selectedPosition = sections.indexOf(selected);
        notifyDataSetChanged();
    }

    /** Moves an already visible item and keeps its view (and focus) instead of rebinding. */
    public void moveSection(RutorSection section, int to) {
        int from = sections.indexOf(section);
        if (from < 0 || to < 0 || to >= sections.size() || from == to) {
            return;
        }
        sections.remove(from);
        sections.add(to, section);
        if (selectedPosition == from) {
            selectedPosition = to;
        } else if (from < selectedPosition && to >= selectedPosition) {
            selectedPosition--;
        } else if (from > selectedPosition && to <= selectedPosition) {
            selectedPosition++;
        }
        notifyItemMoved(from, to);
    }

    public void select(RutorSection section) {
        int position = sections.indexOf(section);
        if (position < 0 || position == selectedPosition) {
            return;
        }
        int previous = selectedPosition;
        selectedPosition = position;
        if (previous != RecyclerView.NO_POSITION) {
            notifyItemChanged(previous, PAYLOAD_SELECTION);
        }
        notifyItemChanged(position, PAYLOAD_SELECTION);
    }

    @Override
    public int getItemViewType(int position) {
        return sections.get(position) == RutorSection.SETTINGS
                ? VIEW_TYPE_SETTINGS : VIEW_TYPE_CATEGORY;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_SETTINGS) {
            ItemCategorySettingsBinding binding = ItemCategorySettingsBinding.inflate(
                    inflater, parent, false);
            return new ViewHolder(binding.getRoot(), binding.categoryName);
        }
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(inflater, parent, false);
        return new ViewHolder(binding.getRoot(), binding.categoryName);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(sections.get(position), position == selectedPosition);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_SELECTION)) {
            holder.applySelection(position == selectedPosition);
            return;
        }
        super.onBindViewHolder(holder, position, payloads);
    }

    @Override
    public int getItemCount() {
        return sections.size();
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView categoryName;

        ViewHolder(View itemView, TextView categoryName) {
            super(itemView);
            this.categoryName = categoryName;
        }

        void bind(RutorSection section, boolean selected) {
            categoryName.setText(section.getLabelRes());
            categoryName.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    iconFor(section), 0, 0, 0);
            applySelection(selected);
            categoryName.setEnabled(true);
            categoryName.setOnClickListener(v -> clickListener.onSectionClick(section));
            categoryName.setOnFocusChangeListener((view, hasFocus) -> {
                if (!hasFocus || !focusSelectionEnabled) {
                    return;
                }
                if (focusedListener != null) {
                    focusedListener.onSectionFocused(section);
                }
            });
            if (section == RutorSection.SETTINGS) {
                categoryName.setOnLongClickListener(null);
            } else {
                categoryName.setOnLongClickListener(view -> {
                    if (longClickListener == null) {
                        return false;
                    }
                    longClickListener.onSectionLongClick(section);
                    return true;
                });
            }
            categoryName.setOnKeyListener((view, keyCode, event) -> {
                if (keyListener != null && keyListener.onSectionKey(section, keyCode, event)) {
                    return true;
                }
                // The settings panel appears next to the rail as soon as this item is focused,
                // so a geometric Down search would otherwise move focus into it. Enter and
                // Right are the explicit ways to enter the panel.
                return section == RutorSection.SETTINGS
                        && keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                        && event.getAction() == KeyEvent.ACTION_DOWN;
            });
            UiApplier.INSTANCE.bind(itemView);
        }

        void applySelection(boolean selected) {
            categoryName.setActivated(selected);
            categoryName.setSelected(selected);
        }

        private int iconFor(RutorSection section) {
            if (section.isSearch()) {
                return R.drawable.ic_section_search;
            }
            if (section.isFavorites()) {
                return R.drawable.ic_section_favorites;
            }
            if (section.isHistory()) {
                return R.drawable.ic_section_history;
            }
            if (section == RutorSection.SETTINGS) {
                return R.drawable.ic_section_settings;
            }
            return 0;
        }
    }
}
