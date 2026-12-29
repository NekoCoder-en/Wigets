package com.nekocoder.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Movie;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;

/** Convierte la imagen guardada en las vistas que dibuja el launcher. */
final class WidgetRenderer {

    /** Dibuja el widget. Lanza IOException si la imagen no se puede leer. */
    static void render(Context context, AppWidgetManager manager, int widgetId, File source)
            throws IOException {
        Bundle options = manager.getAppWidgetOptions(widgetId);
        float density = context.getResources().getDisplayMetrics().density;
        // En vertical, el ancho real es el mínimo y el alto real es el máximo.
        int w = Math.round(dp(options, AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) * density);
        int h = Math.round(dp(options, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) * density);

        RemoteViews views = null;
        if (isGif(source)) views = animated(context, source, w, h);
        if (views == null) views = photo(context, source, w, h);

        views.setOnClickPendingIntent(android.R.id.background, changeImage(context, widgetId));
        manager.updateAppWidget(widgetId, views);
    }

    /** Vista para un widget que todavía no tiene imagen. */
    static void renderEmpty(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_empty);
        views.setOnClickPendingIntent(android.R.id.background, changeImage(context, widgetId));
        manager.updateAppWidget(widgetId, views);
    }

    private static int dp(Bundle options, String key) {
        int value = options.getInt(key);
        return value > 0 ? value : 160;
    }

    private static PendingIntent changeImage(Context context, int widgetId) {
        Intent intent = new Intent(context, ConfigActivity.class)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        return PendingIntent.getActivity(context, widgetId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static boolean isGif(File file) throws IOException {
        byte[] header = new byte[4];
        try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
            in.readFully(header);
        }
        return header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8';
    }

    private static RemoteViews photo(Context context, File source, int w, int h)
            throws IOException {
        Bitmap decoded = ImageDecoder.decodeBitmap(ImageDecoder.createSource(source),
                (decoder, info, src) -> {
                    int imageW = info.getSize().getWidth();
                    int imageH = info.getSize().getHeight();
                    FramePlan plan = FramePlan.photo(w, h, 4);
                    // Se reduce hasta cubrir el widget, sin agrandar nunca.
                    float scale = Math.min(1f, Math.max(
                            (float) plan.width / imageW, (float) plan.height / imageH));
                    decoder.setTargetSize(Math.max(1, Math.round(imageW * scale)),
                            Math.max(1, Math.round(imageH * scale)));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });

        FramePlan plan = FramePlan.photo(w, h, decoded.hasAlpha() ? 4 : 2);
        float cover = Math.max((float) plan.width / decoded.getWidth(),
                (float) plan.height / decoded.getHeight());
        // Recorte al centro con la misma proporción del widget, sin agrandar.
        float shrink = Math.min(1f, 1f / cover);
        int outW = Math.max(1, Math.round(plan.width * shrink));
        int outH = Math.max(1, Math.round(plan.height * shrink));

        Bitmap out = Bitmap.createBitmap(outW, outH,
                decoded.hasAlpha() ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565);
        Canvas canvas = new Canvas(out);
        float scale = cover * shrink;
        canvas.translate((outW - decoded.getWidth() * scale) / 2,
                (outH - decoded.getHeight() * scale) / 2);
        canvas.scale(scale, scale);
        canvas.drawBitmap(decoded, 0, 0, null);
        decoded.recycle();

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_photo);
        views.setImageViewBitmap(R.id.image, out);
        return views;
    }

    /** Devuelve null si el GIF no tiene animación. */
    @SuppressWarnings("deprecation")
    private static RemoteViews animated(Context context, File source, int w, int h)
            throws IOException {
        byte[] data = Files.readAllBytes(source.toPath());
        Movie movie = Movie.decodeByteArray(data, 0, data.length);
        if (movie == null || movie.duration() <= 0 || movie.width() <= 0 || movie.height() <= 0) {
            return null;
        }
        boolean transparent = hasTransparency(movie);
        FramePlan plan = FramePlan.gif(w, h, transparent ? 4 : 2, movie.duration());
        float scale = Math.max((float) plan.width / movie.width(),
                (float) plan.height / movie.height());

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_gif);
        views.removeAllViews(R.id.flipper);
        for (int i = 0; i < plan.frames; i++) {
            Bitmap bitmap = Bitmap.createBitmap(plan.width, plan.height,
                    transparent ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565);
            Canvas canvas = new Canvas(bitmap);
            canvas.translate((plan.width - movie.width() * scale) / 2,
                    (plan.height - movie.height() * scale) / 2);
            canvas.scale(scale, scale);
            movie.setTime((int) ((long) movie.duration() * i / plan.frames));
            movie.draw(canvas, 0, 0);

            RemoteViews frame = new RemoteViews(context.getPackageName(), R.layout.widget_frame);
            frame.setImageViewBitmap(R.id.frame, bitmap);
            views.addView(R.id.flipper, frame);
        }
        views.setInt(R.id.flipper, "setFlipInterval", plan.intervalMs);
        return views;
    }

    @SuppressWarnings("deprecation")
    private static boolean hasTransparency(Movie movie) {
        Bitmap first = Bitmap.createBitmap(movie.width(), movie.height(), Bitmap.Config.ARGB_8888);
        movie.setTime(0);
        movie.draw(new Canvas(first), 0, 0);
        int[] row = new int[first.getWidth()];
        boolean transparent = false;
        for (int y = 0; y < first.getHeight() && !transparent; y++) {
            first.getPixels(row, 0, row.length, 0, y, row.length, 1);
            for (int pixel : row) {
                if ((pixel >>> 24) != 0xFF) {
                    transparent = true;
                    break;
                }
            }
        }
        first.recycle();
        return transparent;
    }
}
