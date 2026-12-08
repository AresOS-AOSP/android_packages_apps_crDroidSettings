/*
 * Copyright (C) 2021 Project Radiant
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.crdroid.settings.utils;

import android.app.WallpaperInfo;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WallpaperView extends ImageView {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final int DIM_OVERLAY_ALPHA = 51;

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private int mLastWidth;
    private int mLastHeight;
    private int mLoadGeneration;

    public WallpaperView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public WallpaperView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public WallpaperView(Context context) {
        super(context);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) {
            return;
        }
        if (w == mLastWidth && h == mLastHeight && getDrawable() != null) {
            return;
        }
        mLastWidth = w;
        mLastHeight = h;
        loadWallpaperAsync(w, h);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        int w = getWidth();
        int h = getHeight();
        if (w > 0 && h > 0 && getDrawable() == null) {
            loadWallpaperAsync(w, h);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        mLoadGeneration++;
        mMainHandler.removeCallbacksAndMessages(null);
        super.onDetachedFromWindow();
    }

    private void loadWallpaperAsync(int targetWidth, int targetHeight) {
        final int generation = ++mLoadGeneration;
        final Context rawContext = getContext();
        final Context appContext = rawContext.getApplicationContext() != null
                ? rawContext.getApplicationContext()
                : rawContext;

        EXECUTOR.execute(() -> {
            Drawable resolved = resolveWallpaperDrawable(appContext, targetWidth, targetHeight);
            Drawable finalDrawable = applyDimOverlay(resolved);
            mMainHandler.post(() -> {
                if (generation != mLoadGeneration || !isAttachedToWindow()) {
                    return;
                }
                setImageDrawable(finalDrawable);
            });
        });
    }

    private static Drawable resolveWallpaperDrawable(
            Context context, int targetWidth, int targetHeight) {
        WallpaperManager wallpaperManager = WallpaperManager.getInstance(context);
        Drawable drawable = null;

        try {
            WallpaperInfo liveInfo = wallpaperManager.getWallpaperInfo();
            if (liveInfo != null) {
                drawable = liveInfo.loadThumbnail(context.getPackageManager());
            }
            if (drawable == null) {
                drawable = wallpaperManager.getDrawable();
            }
            if (drawable == null) {
                drawable = wallpaperManager.peekDrawable();
            }
        } catch (RuntimeException ignored) {
            // Fall back to null so the container background remains visible.
            return null;
        }

        if (drawable instanceof BitmapDrawable) {
            Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
            if (bitmap != null && !bitmap.isRecycled()) {
                Bitmap scaled = scaleDownIfNeeded(bitmap, targetWidth, targetHeight);
                if (scaled != bitmap) {
                    return new BitmapDrawable(context.getResources(), scaled);
                }
            }
        }
        return drawable;
    }

    private static Bitmap scaleDownIfNeeded(Bitmap source, int targetWidth, int targetHeight) {
        int srcWidth = source.getWidth();
        int srcHeight = source.getHeight();
        if (srcWidth <= 0 || srcHeight <= 0) {
            return source;
        }
        // Keep enough resolution for centerCrop without holding multi-megapixel bitmaps.
        float scale = Math.max(
                (float) targetWidth / srcWidth,
                (float) targetHeight / srcHeight);
        if (scale >= 1.0f) {
            return source;
        }
        int dstWidth = Math.max(1, Math.round(srcWidth * scale));
        int dstHeight = Math.max(1, Math.round(srcHeight * scale));
        try {
            return Bitmap.createScaledBitmap(source, dstWidth, dstHeight, true);
        } catch (RuntimeException | OutOfMemoryError ignored) {
            return source;
        }
    }

    private static Drawable applyDimOverlay(Drawable base) {
        if (base == null) {
            return null;
        }
        ColorDrawable dimOverlay = new ColorDrawable(Color.argb(DIM_OVERLAY_ALPHA, 0, 0, 0));
        return new LayerDrawable(new Drawable[] { base, dimOverlay });
    }
}
