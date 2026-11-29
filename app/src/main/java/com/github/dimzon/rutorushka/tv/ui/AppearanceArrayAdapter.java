package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/** Dropdown adapter that applies current appearance metrics to every measured suggestion row. */
final class AppearanceArrayAdapter extends ArrayAdapter<String> {
    AppearanceArrayAdapter(Context context, List<String> items) {
        super(context, android.R.layout.simple_dropdown_item_1line, items);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        TextView view = (TextView) super.getView(position, convertView, parent);
        UiApplier.INSTANCE.bind(view);
        return view;
    }
}
