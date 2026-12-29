package com.nekocoder.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;

import java.io.File;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Solo despierta al agregar, redimensionar, borrar o reiniciar. No hay servicios. */
public class PhotoWidget extends AppWidgetProvider {
    static final Executor WORKER = Executors.newSingleThreadExecutor();

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        redraw(context, manager, widgetIds);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
                                          int widgetId, Bundle options) {
        redraw(context, manager, new int[] {widgetId});
    }

    @Override
    public void onDeleted(Context context, int[] widgetIds) {
        for (int id : widgetIds) ImageStore.delete(context, id);
    }

    private void redraw(Context context, AppWidgetManager manager, int[] widgetIds) {
        PendingResult pending = goAsync();
        WORKER.execute(() -> {
            try {
                for (int id : widgetIds) draw(context, manager, id);
            } finally {
                pending.finish();
            }
        });
    }

    private static void draw(Context context, AppWidgetManager manager, int widgetId) {
        File source = ImageStore.file(context, widgetId);
        try {
            if (source.exists()) {
                WidgetRenderer.render(context, manager, widgetId, source);
                return;
            }
        } catch (Exception | OutOfMemoryError e) {
            Log.w("Wigets", "No se pudo dibujar el widget " + widgetId, e);
        }
        WidgetRenderer.renderEmpty(context, manager, widgetId);
    }
}
