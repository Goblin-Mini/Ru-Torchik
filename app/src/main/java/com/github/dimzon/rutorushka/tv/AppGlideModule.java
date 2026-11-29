package com.github.dimzon.rutorushka.tv;

import android.content.Context;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.bumptech.glide.Registry;
import com.bumptech.glide.annotation.GlideModule;
import com.bumptech.glide.integration.okhttp3.OkHttpUrlLoader;
import com.bumptech.glide.load.model.GlideUrl;

import com.github.dimzon.rutorushka.tv.data.NetworkClient;

import java.io.InputStream;

/** Routes all Glide HTTP requests through the reloadable application network client. */
@GlideModule
public final class AppGlideModule extends com.bumptech.glide.module.AppGlideModule {
    @Override
    public void registerComponents(@NonNull Context context, @NonNull Glide glide,
                                   @NonNull Registry registry) {
        registry.replace(GlideUrl.class, InputStream.class,
                new OkHttpUrlLoader.Factory(NetworkClient.getInstance(context).getCallFactory()));
    }
}
