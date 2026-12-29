package com.nekocoder.widgets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FramePlanTest {
    @Test
    public void gifsNeverPassTheBudget() {
        int[] sides = {1, 100, 240, 600, 1080, 2400};
        for (int w : sides) {
            for (int h : sides) {
                for (int bpp : new int[] {2, 4}) {
                    for (int duration : new int[] {1, 500, 3000, 60000}) {
                        FramePlan p = FramePlan.gif(w, h, bpp, duration);
                        assertTrue((long) p.width * p.height * bpp * p.frames
                                <= FramePlan.BUDGET_BYTES);
                        assertTrue(p.frames >= 1);
                        assertTrue(p.intervalMs >= 80);
                    }
                }
            }
        }
    }

    @Test
    public void photosNeverPassTheBudget() {
        FramePlan p = FramePlan.photo(2400, 2400, 4);
        assertTrue((long) p.width * p.height * 4 <= FramePlan.BUDGET_BYTES);
    }

    @Test
    public void shortGifKeepsItsSpeed() {
        FramePlan p = FramePlan.gif(400, 400, 2, 1600);
        assertEquals(20, p.frames);
        assertEquals(80, p.intervalMs);
    }
}
