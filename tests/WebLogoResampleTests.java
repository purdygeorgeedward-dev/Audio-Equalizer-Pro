package com.buddyapps.kokerqualizer;

import java.util.Arrays;

public final class WebLogoResampleTests {
    public static void main(String[] args) {
        int[] red = new int[30];
        Arrays.fill(red, 0xffff0000);
        int[] shrink = WebLogoResample.downsample(red, 6, 5, 3, 2);
        check(shrink.length == 6, "non-square output dimensions");
        for (int c : shrink) check(c == 0xffff0000, "uniform opaque colors stay constant");

        int[] edge = {0xff00ff00, 0x00ff0000, 0xff00ff00, 0x000000ff};
        int color = WebLogoResample.downsample(edge, 4, 1, 1, 1)[0];
        check((color >>> 24) > 0 && (color >>> 24) < 255, "coverage retained across transparency");
        check((color & 0xffffff) == 0x00ff00, "invisible red and blue do not bleed into green");
        check(WebLogoResample.downsample(new int[]{0x00ffffff, 0x00776633}, 2, 1, 1, 1)[0] == 0,
                "entirely transparent source stays transparent");
        check(Arrays.equals(edge, WebLogoResample.downsample(edge, 4, 1, 4, 1)), "1:1 output matches source");
        try {
            WebLogoResample.downsample(red, 6, 5, 7, 4);
            throw new AssertionError("shrink path accepted an upscale");
        } catch (IllegalArgumentException expected) { }
        int[] stripes = new int[512];
        for (int i = 0; i < stripes.length; i++) stripes[i] = i % 2 == 0 ? 0xff000000 : 0xffffffff;
        for (int v : WebLogoResample.downsample(stripes, 512, 1, 17, 1)) {
            int value = v & 255;
            check(value > 110 && value < 145, "wide reductions integrate fine details rather than dropping them");
        }
        System.out.println("Web logo resampling: alpha, sizing, no upscaling, and high-frequency downsampling passed.");
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
