package com.nekocoder.widgets;

/** Calcula tamaño y número de cuadros para no pasar del presupuesto de memoria. */
final class FramePlan {
    /** Máximo de memoria que ocupan las imágenes de un widget. */
    static final int BUDGET_BYTES = 5 * 1024 * 1024;
    private static final int MAX_GIF_SIDE = 240;
    private static final int MAX_FRAMES = 40;
    private static final int IDEAL_FRAME_MS = 80;

    final int width;
    final int height;
    final int frames;
    final int intervalMs;

    private FramePlan(int width, int height, int frames, int intervalMs) {
        this.width = width;
        this.height = height;
        this.frames = frames;
        this.intervalMs = intervalMs;
    }

    static FramePlan photo(int widgetW, int widgetH, int bytesPerPixel) {
        double maxPixels = (double) BUDGET_BYTES / bytesPerPixel;
        double scale = Math.min(1.0, Math.sqrt(maxPixels / ((double) widgetW * widgetH)));
        return new FramePlan(side(widgetW * scale), side(widgetH * scale), 1, 0);
    }

    static FramePlan gif(int widgetW, int widgetH, int bytesPerPixel, int durationMs) {
        double scale = Math.min(1.0, (double) MAX_GIF_SIDE / Math.max(widgetW, widgetH));
        int w = side(widgetW * scale);
        int h = side(widgetH * scale);
        int affordable = Math.min(MAX_FRAMES, BUDGET_BYTES / (w * h * bytesPerPixel));
        int wanted = (durationMs + IDEAL_FRAME_MS - 1) / IDEAL_FRAME_MS;
        int n = Math.max(1, Math.min(wanted, affordable));
        return new FramePlan(w, h, n, Math.max(IDEAL_FRAME_MS, durationMs / n));
    }

    private static int side(double value) {
        return Math.max(1, (int) value);
    }
}
