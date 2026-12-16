package com.buddyapps.kokerqualizer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import java.util.HashMap;
import java.util.Map;

/**
 * Vector icons for the Pro UI, drawn in code so every icon takes the user's accent color.
 *
 * <p>Most shapes are Google Material Symbols (Outlined, 24px), Apache License 2.0, from
 * github.com/google/material-design-icons. They were converted offline to absolute
 * M/L/C/Z commands on a 0..24 grid (arcs and quadratics turned into cubics) so this class
 * only needs a tiny parser. The instrument shapes Material lacks (guitar, saxophone, grand
 * piano, the logo and the vertical-sliders tab icon) are drawn by hand below.
 *
 * <p>Genre medallions first look for an optional painted drawable named
 * {@code genre_<id>} (for example res/drawable-nodpi/genre_rock.png) and fall back to these.
 */
final class ProIcons {
    private ProIcons() {}

    private static final String[] DATA = new String[] {
            "add_circle", "M11 17L13 17L13 13L17 13L17 11L13 11L13 7L11 7L11 11L7 11L7 13L11 13L11 17ZM12 22C10.62 22 9.32 21.74 8.1 21.21C6.88 20.69 5.83 19.98 4.92 19.07C4.03 18.18 3.31 17.12 2.79 15.9C2.26 14.68 2 13.38 2 12C2 10.62 2.26 9.32 2.79 8.1C3.31 6.88 4.03 5.83 4.92 4.92C5.83 4.03 6.88 3.31 8.1 2.79C9.32 2.26 10.62 2 12 2C13.38 2 14.68 2.26 15.9 2.79C17.12 3.31 18.18 4.03 19.07 4.92C19.98 5.83 20.69 6.88 21.21 8.1C21.74 9.32 22 10.62 22 12C22 13.38 21.74 14.68 21.21 15.9C20.69 17.12 19.98 18.18 19.07 19.07C18.18 19.98 17.12 20.69 15.9 21.21C14.68 21.74 13.38 22 12 22ZM12 20C14.23 20 16.12 19.23 17.68 17.68C19.23 16.12 20 14.23 20 12C20 9.77 19.23 7.88 17.68 6.33C16.12 4.78 14.23 4 12 4C9.77 4 7.88 4.78 6.33 6.33C4.78 7.88 4 9.77 4 12C4 14.23 4.78 16.12 6.33 17.68C7.88 19.23 9.77 20 12 20ZM12 12Z",
            "album", "M12 16.5C13.25 16.5 14.31 16.06 15.19 15.19C16.06 14.31 16.5 13.25 16.5 12C16.5 10.75 16.06 9.69 15.19 8.81C14.31 7.94 13.25 7.5 12 7.5C10.75 7.5 9.69 7.94 8.81 8.81C7.94 9.69 7.5 10.75 7.5 12C7.5 13.25 7.94 14.31 8.81 15.19C9.69 16.06 10.75 16.5 12 16.5ZM12 13C11.72 13 11.48 12.9 11.29 12.71C11.1 12.52 11 12.28 11 12C11 11.72 11.1 11.48 11.29 11.29C11.48 11.1 11.72 11 12 11C12.28 11 12.52 11.1 12.71 11.29C12.9 11.48 13 11.72 13 12C13 12.28 12.9 12.52 12.71 12.71C12.52 12.9 12.28 13 12 13ZM12 22C10.62 22 9.32 21.74 8.1 21.21C6.88 20.69 5.83 19.98 4.92 19.07C4.03 18.18 3.31 17.12 2.79 15.9C2.26 14.68 2 13.38 2 12C2 10.62 2.26 9.32 2.79 8.1C3.31 6.88 4.03 5.83 4.92 4.92C5.83 4.03 6.88 3.31 8.1 2.79C9.32 2.26 10.62 2 12 2C13.38 2 14.68 2.26 15.9 2.79C17.12 3.31 18.18 4.03 19.07 4.92C19.98 5.83 20.69 6.88 21.21 8.1C21.74 9.32 22 10.62 22 12C22 13.38 21.74 14.68 21.21 15.9C20.69 17.12 19.98 18.18 19.07 19.07C18.18 19.98 17.12 20.69 15.9 21.21C14.68 21.74 13.38 22 12 22ZM12 20C14.23 20 16.12 19.23 17.68 17.68C19.23 16.12 20 14.23 20 12C20 9.77 19.23 7.88 17.68 6.33C16.12 4.78 14.23 4 12 4C9.77 4 7.88 4.78 6.33 6.33C4.78 7.88 4 9.77 4 12C4 14.23 4.78 16.12 6.33 17.68C7.88 19.23 9.77 20 12 20ZM12 12Z",
            "bolt", "M10.55 18.2L15.72 12L11.72 12L12.45 6.33L7.83 13L11.3 13L10.55 18.2ZM8 22L9 15L4 15L13 2L15 2L14 10L20 10L10 22L8 22ZM11.78 12.25Z",
            "check", "M9.55 18L3.85 12.3L5.28 10.88L9.55 15.15L18.73 5.97L20.15 7.4L9.55 18Z",
            "close", "M6.4 19L5 17.6L10.6 12L5 6.4L6.4 5L12 10.6L17.6 5L19 6.4L13.4 12L19 17.6L17.6 19L12 13.4L6.4 19Z",
            // 2026-12-13: Material Symbols play_pause (Apache 2.0), for the one play/pause button.
            // 2026-12-13: drawn 1.4x around the centre so it is as big as the other transport icons
            // ("Why is that play/pause icon so small?"). Old (Material size):
            // "play_pause", "M5 16.2L5 7.8L11 12L5 16.2ZM13 16L13 8L15 8L15 16L13 16ZM17 16L17 8L19 8L19 16L17 16Z",
            "play_pause", "M2.2 17.88L2.2 6.12L10.6 12L2.2 17.88ZM13.4 17.6L13.4 6.4L16.2 6.4L16.2 17.6L13.4 17.6ZM19 17.6L19 6.4L21.8 6.4L21.8 17.6L19 17.6Z",
            // 2026-12-13: double_arrow_down turned upside down, for the Full screen button.
            "double_arrow_up", "M12 11.82L6 17.82L7.4 19.23L12 14.63L16.6 19.23L18 17.82L12 11.82ZM12 6.02L6 12.02L7.4 13.43L12 8.83L16.6 13.43L18 12.02L12 6.02Z",
            "expand_more", "M12 15.38L6 9.38L7.4 7.97L12 12.57L16.6 7.97L18 9.38L12 15.38Z",
            // 2026-12-13: two stacked expand_more chevrons, built here, for the full-screen Done button.
            "double_arrow_down", "M12 12.18L6 6.18L7.4 4.77L12 9.37L16.6 4.77L18 6.18L12 12.18ZM12 17.98L6 11.98L7.4 10.57L12 15.17L16.6 10.57L18 11.98L12 17.98Z",
            "filter_alt", "M11 20C10.72 20 10.48 19.9 10.29 19.71C10.1 19.52 10 19.28 10 19L10 13L4.2 5.6C3.95 5.27 3.91 4.92 4.09 4.55C4.26 4.18 4.57 4 5 4L19 4C19.43 4 19.74 4.18 19.91 4.55C20.09 4.92 20.05 5.27 19.8 5.6L14 13L14 19C14 19.28 13.9 19.52 13.71 19.71C13.52 19.9 13.28 20 13 20L11 20ZM12 12.3L16.95 6L7.05 6L12 12.3ZM12 12.3Z",
            "graphic_eq", "M7 18L7 6L9 6L9 18L7 18ZM11 22L11 2L13 2L13 22L11 22ZM3 14L3 10L5 10L5 14L3 14ZM15 18L15 6L17 6L17 18L15 18ZM19 14L19 10L21 10L21 14L19 14Z",
            "headphones", "M9 21L5 21C4.45 21 3.98 20.8 3.59 20.41C3.2 20.02 3 19.55 3 19L3 12C3 10.75 3.24 9.58 3.71 8.49C4.19 7.4 4.83 6.45 5.64 5.64C6.45 4.83 7.4 4.19 8.49 3.71C9.58 3.24 10.75 3 12 3C13.25 3 14.42 3.24 15.51 3.71C16.6 4.19 17.55 4.83 18.36 5.64C19.17 6.45 19.81 7.4 20.29 8.49C20.76 9.58 21 10.75 21 12L21 19C21 19.55 20.8 20.02 20.41 20.41C20.02 20.8 19.55 21 19 21L15 21L15 13L19 13L19 12C19 10.05 18.32 8.4 16.96 7.04C15.6 5.68 13.95 5 12 5C10.05 5 8.4 5.68 7.04 7.04C5.68 8.4 5 10.05 5 12L5 13L9 13L9 21ZM7 15L5 15L5 19L7 19L7 15ZM17 15L17 19L19 19L19 15L17 15ZM7 15L5 15L7 15ZM17 15L19 15L17 15Z",
            "layers", "M12 21.05L3 14.05L4.65 12.8L12 18.5L19.35 12.8L21 14.05L12 21.05ZM12 16L3 9L12 2L21 9L12 16ZM12 9ZM12 13.45L17.75 9L12 4.55L6.25 9L12 13.45Z",
            "mic", "M12 14C11.17 14 10.46 13.71 9.88 13.12C9.29 12.54 9 11.83 9 11L9 5C9 4.17 9.29 3.46 9.88 2.88C10.46 2.29 11.17 2 12 2C12.83 2 13.54 2.29 14.12 2.88C14.71 3.46 15 4.17 15 5L15 11C15 11.83 14.71 12.54 14.12 13.12C13.54 13.71 12.83 14 12 14ZM12 8ZM11 21L11 17.93C9.27 17.69 7.83 16.92 6.7 15.6C5.57 14.28 5 12.75 5 11L7 11C7 12.38 7.49 13.56 8.46 14.54C9.44 15.51 10.62 16 12 16C13.38 16 14.56 15.51 15.54 14.54C16.51 13.56 17 12.38 17 11L19 11C19 12.75 18.43 14.28 17.3 15.6C16.17 16.92 14.73 17.69 13 17.93L13 21L11 21ZM12 12C12.28 12 12.52 11.9 12.71 11.71C12.9 11.52 13 11.28 13 11L13 5C13 4.72 12.9 4.48 12.71 4.29C12.52 4.1 12.28 4 12 4C11.72 4 11.48 4.1 11.29 4.29C11.1 4.48 11 4.72 11 5L11 11C11 11.28 11.1 11.52 11.29 11.71C11.48 11.9 11.72 12 12 12Z",
            "more_vert", "M12 20C11.45 20 10.98 19.8 10.59 19.41C10.2 19.02 10 18.55 10 18C10 17.45 10.2 16.98 10.59 16.59C10.98 16.2 11.45 16 12 16C12.55 16 13.02 16.2 13.41 16.59C13.8 16.98 14 17.45 14 18C14 18.55 13.8 19.02 13.41 19.41C13.02 19.8 12.55 20 12 20ZM12 14C11.45 14 10.98 13.8 10.59 13.41C10.2 13.02 10 12.55 10 12C10 11.45 10.2 10.98 10.59 10.59C10.98 10.2 11.45 10 12 10C12.55 10 13.02 10.2 13.41 10.59C13.8 10.98 14 11.45 14 12C14 12.55 13.8 13.02 13.41 13.41C13.02 13.8 12.55 14 12 14ZM12 8C11.45 8 10.98 7.8 10.59 7.41C10.2 7.02 10 6.55 10 6C10 5.45 10.2 4.98 10.59 4.59C10.98 4.2 11.45 4 12 4C12.55 4 13.02 4.2 13.41 4.59C13.8 4.98 14 5.45 14 6C14 6.55 13.8 7.02 13.41 7.41C13.02 7.8 12.55 8 12 8Z",
            "movie", "M4 4L6 8L9 8L7 4L9 4L11 8L14 8L12 4L14 4L16 8L19 8L17 4L20 4C20.55 4 21.02 4.2 21.41 4.59C21.8 4.98 22 5.45 22 6L22 18C22 18.55 21.8 19.02 21.41 19.41C21.02 19.8 20.55 20 20 20L4 20C3.45 20 2.98 19.8 2.59 19.41C2.2 19.02 2 18.55 2 18L2 6C2 5.45 2.2 4.98 2.59 4.59C2.98 4.2 3.45 4 4 4ZM4 10L4 18L20 18L20 10L4 10ZM4 10L4 18L4 10Z",
            "music_note", "M10 21C8.9 21 7.96 20.61 7.17 19.82C6.39 19.04 6 18.1 6 17C6 15.9 6.39 14.96 7.17 14.18C7.96 13.39 8.9 13 10 13C10.38 13 10.74 13.05 11.06 13.14C11.39 13.23 11.7 13.37 12 13.55L12 3L18 3L18 7L14 7L14 17C14 18.1 13.61 19.04 12.82 19.82C12.04 20.61 11.1 21 10 21Z",
            "piano", "M5 21C4.45 21 3.98 20.8 3.59 20.41C3.2 20.02 3 19.55 3 19L3 5C3 4.45 3.2 3.98 3.59 3.59C3.98 3.2 4.45 3 5 3L19 3C19.55 3 20.02 3.2 20.41 3.59C20.8 3.98 21 4.45 21 5L21 19C21 19.55 20.8 20.02 20.41 20.41C20.02 20.8 19.55 21 19 21L5 21ZM5 19L8.25 19L8.25 14.5L8 14.5C7.72 14.5 7.48 14.4 7.29 14.21C7.1 14.02 7 13.78 7 13.5L7 5L5 5L5 19ZM15.75 19L19 19L19 5L17 5L17 13.5C17 13.78 16.9 14.02 16.71 14.21C16.52 14.4 16.28 14.5 16 14.5L15.75 14.5L15.75 19ZM9.75 19L14.25 19L14.25 14.5L14 14.5C13.72 14.5 13.48 14.4 13.29 14.21C13.1 14.02 13 13.78 13 13.5L13 5L11 5L11 13.5C11 13.78 10.9 14.02 10.71 14.21C10.52 14.4 10.28 14.5 10 14.5L9.75 14.5L9.75 19Z",
            "podcasts", "M11 22L11 13.72C10.7 13.54 10.46 13.3 10.28 13.01C10.09 12.72 10 12.38 10 12C10 11.45 10.2 10.98 10.59 10.59C10.98 10.2 11.45 10 12 10C12.55 10 13.02 10.2 13.41 10.59C13.8 10.98 14 11.45 14 12C14 12.38 13.91 12.72 13.72 13.03C13.54 13.32 13.3 13.56 13 13.72L13 22L11 22ZM5.1 19.25C4.15 18.33 3.4 17.25 2.84 16.01C2.28 14.77 2 13.43 2 12C2 10.62 2.26 9.32 2.79 8.1C3.31 6.88 4.03 5.83 4.92 4.92C5.83 4.03 6.88 3.31 8.1 2.79C9.32 2.26 10.62 2 12 2C13.38 2 14.68 2.26 15.9 2.79C17.12 3.31 18.18 4.03 19.07 4.92C19.98 5.83 20.69 6.88 21.21 8.1C21.74 9.32 22 10.62 22 12C22 13.43 21.72 14.78 21.16 16.02C20.6 17.27 19.85 18.35 18.9 19.25L17.5 17.85C18.27 17.12 18.88 16.25 19.32 15.24C19.77 14.23 20 13.15 20 12C20 9.77 19.23 7.88 17.68 6.33C16.12 4.78 14.23 4 12 4C9.77 4 7.88 4.78 6.33 6.33C4.78 7.88 4 9.77 4 12C4 13.15 4.22 14.22 4.67 15.22C5.12 16.23 5.74 17.09 6.53 17.82L5.1 19.25ZM7.92 16.43C7.34 15.88 6.88 15.22 6.53 14.46C6.17 13.7 6 12.88 6 12C6 10.33 6.58 8.92 7.75 7.75C8.92 6.58 10.33 6 12 6C13.67 6 15.08 6.58 16.25 7.75C17.42 8.92 18 10.33 18 12C18 12.88 17.82 13.71 17.48 14.47C17.12 15.24 16.66 15.89 16.07 16.43L14.65 15C15.07 14.62 15.4 14.17 15.64 13.65C15.88 13.13 16 12.58 16 12C16 10.9 15.61 9.96 14.82 9.18C14.04 8.39 13.1 8 12 8C10.9 8 9.96 8.39 9.18 9.18C8.39 9.96 8 10.9 8 12C8 12.6 8.12 13.15 8.36 13.66C8.6 14.17 8.93 14.62 9.35 15L7.92 16.43Z",
            "restart_alt", "M11 20.95C8.98 20.7 7.31 19.82 5.99 18.31C4.66 16.8 4 15.03 4 13C4 11.9 4.22 10.85 4.65 9.84C5.08 8.83 5.7 7.95 6.5 7.2L7.92 8.62C7.29 9.19 6.81 9.85 6.49 10.6C6.16 11.35 6 12.15 6 13C6 14.47 6.47 15.76 7.4 16.89C8.33 18.01 9.53 18.7 11 18.95L11 20.95ZM13 20.95L13 18.95C14.45 18.68 15.65 17.99 16.59 16.88C17.53 15.76 18 14.47 18 13C18 11.33 17.42 9.92 16.25 8.75C15.08 7.58 13.67 7 12 7L11.93 7L13.03 8.1L11.62 9.5L8.12 6L11.62 2.5L13.03 3.9L11.93 5L12 5C14.23 5 16.12 5.78 17.68 7.33C19.23 8.88 20 10.77 20 13C20 15.02 19.34 16.78 18.01 18.29C16.69 19.8 15.02 20.68 13 20.95Z",
            "save", "M21 7L21 19C21 19.55 20.8 20.02 20.41 20.41C20.02 20.8 19.55 21 19 21L5 21C4.45 21 3.98 20.8 3.59 20.41C3.2 20.02 3 19.55 3 19L3 5C3 4.45 3.2 3.98 3.59 3.59C3.98 3.2 4.45 3 5 3L17 3L21 7ZM19 7.85L16.15 5L5 5L5 19L19 19L19 7.85ZM12 18C12.83 18 13.54 17.71 14.12 17.12C14.71 16.54 15 15.83 15 15C15 14.17 14.71 13.46 14.12 12.88C13.54 12.29 12.83 12 12 12C11.17 12 10.46 12.29 9.88 12.88C9.29 13.46 9 14.17 9 15C9 15.83 9.29 16.54 9.88 17.12C10.46 17.71 11.17 18 12 18ZM6 10L15 10L15 6L6 6L6 10ZM5 7.85L5 19L5 5L5 7.85Z",
            "search", "M19.6 21L13.3 14.7C12.8 15.1 12.22 15.42 11.57 15.65C10.93 15.88 10.23 16 9.5 16C7.68 16 6.15 15.37 4.89 14.11C3.63 12.85 3 11.32 3 9.5C3 7.68 3.63 6.15 4.89 4.89C6.15 3.63 7.68 3 9.5 3C11.32 3 12.85 3.63 14.11 4.89C15.37 6.15 16 7.68 16 9.5C16 10.23 15.88 10.93 15.65 11.57C15.42 12.22 15.1 12.8 14.7 13.3L21 19.6L19.6 21ZM9.5 14C10.75 14 11.81 13.56 12.69 12.69C13.56 11.81 14 10.75 14 9.5C14 8.25 13.56 7.19 12.69 6.31C11.81 5.44 10.75 5 9.5 5C8.25 5 7.19 5.44 6.31 6.31C5.44 7.19 5 8.25 5 9.5C5 10.75 5.44 11.81 6.31 12.69C7.19 13.56 8.25 14 9.5 14Z",
            "settings", "M9.25 22L8.85 18.8C8.63 18.72 8.43 18.62 8.24 18.5C8.05 18.38 7.86 18.26 7.67 18.12L4.7 19.38L1.95 14.62L4.53 12.68C4.51 12.56 4.5 12.45 4.5 12.34L4.5 11.66C4.5 11.55 4.51 11.44 4.53 11.32L1.95 9.38L4.7 4.62L7.67 5.88C7.86 5.74 8.05 5.62 8.25 5.5C8.45 5.38 8.65 5.28 8.85 5.2L9.25 2L14.75 2L15.15 5.2C15.37 5.28 15.57 5.38 15.76 5.5C15.95 5.62 16.14 5.74 16.32 5.88L19.3 4.62L22.05 9.38L19.48 11.32C19.49 11.44 19.5 11.55 19.5 11.66L19.5 12.34C19.5 12.45 19.48 12.56 19.45 12.68L22.02 14.62L19.27 19.38L16.32 18.12C16.14 18.26 15.95 18.38 15.75 18.5C15.55 18.62 15.35 18.72 15.15 18.8L14.75 22L9.25 22ZM11 20L12.97 20L13.32 17.35C13.84 17.22 14.32 17.02 14.76 16.76C15.2 16.5 15.61 16.19 15.97 15.82L18.45 16.85L19.43 15.15L17.27 13.53C17.36 13.29 17.42 13.05 17.45 12.79C17.48 12.53 17.5 12.27 17.5 12C17.5 11.73 17.48 11.47 17.45 11.21C17.42 10.95 17.36 10.71 17.27 10.47L19.43 8.85L18.45 7.15L15.97 8.2C15.61 7.82 15.2 7.5 14.76 7.24C14.32 6.98 13.84 6.78 13.32 6.65L13 4L11.03 4L10.68 6.65C10.16 6.78 9.68 6.98 9.24 7.24C8.8 7.5 8.39 7.81 8.03 8.18L5.55 7.15L4.58 8.85L6.72 10.45C6.64 10.7 6.58 10.95 6.55 11.2C6.52 11.45 6.5 11.72 6.5 12C6.5 12.27 6.52 12.53 6.55 12.78C6.58 13.03 6.64 13.28 6.72 13.53L4.58 15.15L5.55 16.85L8.03 15.8C8.39 16.18 8.8 16.5 9.24 16.76C9.68 17.02 10.16 17.22 10.68 17.35L11 20ZM12.05 15.5C13.02 15.5 13.84 15.16 14.53 14.47C15.21 13.79 15.55 12.97 15.55 12C15.55 11.03 15.21 10.21 14.53 9.53C13.84 8.84 13.02 8.5 12.05 8.5C11.07 8.5 10.24 8.84 9.56 9.53C8.89 10.21 8.55 11.03 8.55 12C8.55 12.97 8.89 13.79 9.56 14.47C10.24 15.16 11.07 15.5 12.05 15.5ZM12 12Z",
            "speaker", "M17 22L7 22C6.45 22 5.98 21.8 5.59 21.41C5.2 21.02 5 20.55 5 20L5 4C5 3.45 5.2 2.98 5.59 2.59C5.98 2.2 6.45 2 7 2L17 2C17.55 2 18.02 2.2 18.41 2.59C18.8 2.98 19 3.45 19 4L19 20C19 20.55 18.8 21.02 18.41 21.41C18.02 21.8 17.55 22 17 22ZM17 20L17 4L7 4L7 20L17 20ZM12 9C12.55 9 13.02 8.8 13.41 8.41C13.8 8.02 14 7.55 14 7C14 6.45 13.8 5.98 13.41 5.59C13.02 5.2 12.55 5 12 5C11.45 5 10.98 5.2 10.59 5.59C10.2 5.98 10 6.45 10 7C10 7.55 10.2 8.02 10.59 8.41C10.98 8.8 11.45 9 12 9ZM12 19C13.1 19 14.04 18.61 14.82 17.82C15.61 17.04 16 16.1 16 15C16 13.9 15.61 12.96 14.82 12.18C14.04 11.39 13.1 11 12 11C10.9 11 9.96 11.39 9.18 12.18C8.39 12.96 8 13.9 8 15C8 16.1 8.39 17.04 9.18 17.82C9.96 18.61 10.9 19 12 19ZM12 17C11.45 17 10.98 16.8 10.59 16.41C10.2 16.02 10 15.55 10 15C10 14.45 10.2 13.98 10.59 13.59C10.98 13.2 11.45 13 12 13C12.55 13 13.02 13.2 13.41 13.59C13.8 13.98 14 14.45 14 15C14 15.55 13.8 16.02 13.41 16.41C13.02 16.8 12.55 17 12 17ZM7 4L7 20L7 4Z",
            "star", "M8.85 16.82L12 14.93L15.15 16.85L14.32 13.25L17.1 10.85L13.45 10.53L12 7.12L10.55 10.5L6.9 10.82L9.68 13.25L8.85 16.82ZM5.83 21L7.45 13.97L2 9.25L9.2 8.62L12 2L14.8 8.62L22 9.25L16.55 13.97L18.18 21L12 17.27L5.83 21ZM12 12.25Z",
            "star_fill", "M5.83 21L7.45 13.97L2 9.25L9.2 8.62L12 2L14.8 8.62L22 9.25L16.55 13.97L18.18 21L12 17.27L5.83 21Z",
            "swap_vert", "M8 13L8 5.83L5.42 8.4L4 7L9 2L14 7L12.57 8.4L10 5.83L10 13L8 13ZM15 22L10 17L11.43 15.6L14 18.18L14 11L16 11L16 18.18L18.57 15.6L20 17L15 22Z",
            "verified_user", "M10.95 15.55L16.6 9.9L15.18 8.47L10.95 12.7L8.85 10.6L7.42 12.03L10.95 15.55ZM12 22C9.68 21.42 7.77 20.09 6.26 18.01C4.75 15.94 4 13.63 4 11.1L4 5L12 2L20 5L20 11.1C20 13.63 19.25 15.94 17.74 18.01C16.23 20.09 14.32 21.42 12 22ZM12 19.9C13.73 19.35 15.17 18.25 16.3 16.6C17.43 14.95 18 13.12 18 11.1L18 6.38L12 4.12L6 6.38L6 11.1C6 13.12 6.57 14.95 7.7 16.6C8.83 18.25 10.27 19.35 12 19.9ZM12 12Z",
            "volume_up", "M14 20.73L14 18.68C15.5 18.24 16.71 17.41 17.62 16.18C18.54 14.94 19 13.54 19 11.97C19 10.41 18.54 9.01 17.62 7.78C16.71 6.54 15.5 5.71 14 5.28L14 3.23C16.07 3.69 17.75 4.74 19.05 6.36C20.35 7.99 21 9.86 21 11.97C21 14.09 20.35 15.96 19.05 17.59C17.75 19.21 16.07 20.26 14 20.73ZM3 15L3 9L7 9L12 4L12 20L7 15L3 15ZM14 16L14 7.95C14.78 8.32 15.4 8.87 15.84 9.6C16.28 10.33 16.5 11.13 16.5 12C16.5 12.85 16.28 13.64 15.84 14.36C15.4 15.09 14.78 15.63 14 16ZM10 8.85L7.85 11L5 11L5 13L7.85 13L10 15.15L10 8.85ZM7.5 12Z",
            "content_copy", "M9 18C8.45 18 7.98 17.8 7.59 17.41C7.2 17.02 7 16.55 7 16L7 4C7 3.45 7.2 2.98 7.59 2.59C7.98 2.2 8.45 2 9 2L18 2C18.55 2 19.02 2.2 19.41 2.59C19.8 2.98 20 3.45 20 4L20 16C20 16.55 19.8 17.02 19.41 17.41C19.02 17.8 18.55 18 18 18L9 18ZM9 16L18 16L18 4L9 4L9 16ZM5 22C4.45 22 3.98 21.8 3.59 21.41C3.2 21.02 3 20.55 3 20L3 6L5 6L5 20L16 20L16 22L5 22ZM9 16L9 4L9 16Z",
            "edit", "M5 19L6.42 19L16.2 9.22L14.78 7.8L5 17.57L5 19ZM3 21L3 16.75L16.2 3.58C16.4 3.39 16.62 3.25 16.86 3.15C17.1 3.05 17.36 3 17.62 3C17.89 3 18.15 3.05 18.4 3.15C18.65 3.25 18.87 3.4 19.05 3.6L20.43 5C20.62 5.18 20.77 5.4 20.86 5.65C20.95 5.9 21 6.15 21 6.4C21 6.67 20.95 6.92 20.86 7.16C20.77 7.4 20.62 7.62 20.43 7.83L7.25 21L3 21ZM19 6.4L17.6 5L19 6.4ZM15.47 8.53L14.78 7.8L16.2 9.22L15.47 8.53Z",
            "delete", "M7 21C6.45 21 5.98 20.8 5.59 20.41C5.2 20.02 5 19.55 5 19L5 6L4 6L4 4L9 4L9 3L15 3L15 4L20 4L20 6L19 6L19 19C19 19.55 18.8 20.02 18.41 20.41C18.02 20.8 17.55 21 17 21L7 21ZM17 6L7 6L7 19L17 19L17 6ZM9 17L11 17L11 8L9 8L9 17ZM13 17L15 17L15 8L13 8L13 17ZM7 6L7 19L7 6Z",
            "arrow_drop_down", "M12 15L7 10L17 10L12 15Z",
            "arrow_upward", "M11 20L11 7.8L5.4 13.4L4 12L12 4L20 12L18.6 13.4L13 7.8L13 20Z",
            "arrow_downward", "M11 4L13 4L13 16.2L18.6 10.6L20 12L12 20L4 12L5.4 10.6L11 16.2Z",
            "sort_by_alpha", "M2 17L5.75 7L7.9 7L11.65 17L9.6 17L8.75 14.6L4.9 14.6L4.1 17L2 17ZM5.5 12.9L8.1 12.9L6.9 9.15L6.75 9.15L5.5 12.9ZM13.7 17L13.7 15.1L18.75 8.8L13.9 8.8L13.9 7L20.95 7L20.95 8.9L15.95 15.2L21 15.2L21 17L13.7 17ZM9 5L12 2L15 5L9 5ZM12 22L9 19L15 19L12 22Z",
            // 2026-12-07: player icons (Material Symbols Outlined; transport ones are the fill1 variant).
            "play_arrow", "M8 19L8 5L19 12L8 19Z",
            "pause", "M14 19L14 5L18 5L18 19L14 19ZM6 19L6 5L10 5L10 19L6 19Z",
            "stop", "M6 18L6 6L18 6L18 18L6 18Z",
            "skip_previous", "M5.5 18L5.5 6L7.5 6L7.5 18L5.5 18ZM18.5 18L9.5 12L18.5 6L18.5 18Z",
            // "skip_next", "M16.5 18L16.5 6L18.5 6L18.5 18L16.5 18ZM5.5 18L5.5 6L14.5 12L5.5 18Z",
            // 2026-12-14: Next is two triangles and a bar, so it can't be mistaken for play/pause (one
            // triangle and two bars).
            "skip_next", "M3.5 18L3.5 6L11 12L3.5 18ZM11 18L11 6L18.5 12L11 18ZM18.5 18L18.5 6L20.5 6L20.5 18L18.5 18Z",
            "shuffle", "M14 20L14 18L16.6 18L13.43 14.82L14.85 13.4L18 16.55L18 14L20 14L20 20L14 20ZM5.4 20L4 18.6L16.6 6L14 6L14 4L20 4L20 10L18 10L18 7.4L5.4 20ZM9.18 10.57L4 5.4L5.4 4L10.57 9.18L9.18 10.57Z",
            "repeat", "M7 22L3 18L7 14L8.4 15.45L6.85 17L17 17L17 13L19 13L19 19L6.85 19L8.4 20.55L7 22ZM5 11L5 5L17.15 5L15.6 3.45L17 2L21 6L17 10L15.6 8.55L17.15 7L7 7L7 11L5 11Z",
            "repeat_one", "M11.5 15L11.5 10.5L10 10.5L10 9L13 9L13 15L11.5 15ZM7 22L3 18L7 14L8.4 15.45L6.85 17L17 17L17 13L19 13L19 19L6.85 19L8.4 20.55L7 22ZM5 11L5 5L17.15 5L15.6 3.45L17 2L21 6L17 10L15.6 8.55L17.15 7L7 7L7 11L5 11Z",
            "queue_music", "M16 20C15.17 20 14.46 19.71 13.88 19.12C13.29 18.54 13 17.83 13 17C13 16.17 13.29 15.46 13.88 14.88C14.46 14.29 15.17 14 16 14C16.18 14 16.36 14.01 16.52 14.04C16.69 14.06 16.85 14.12 17 14.2L17 6L22 6L22 8L19 8L19 17C19 17.83 18.71 18.54 18.12 19.12C17.54 19.71 16.83 20 16 20ZM3 16L3 14L11 14L11 16L3 16ZM3 12L3 10L15 10L15 12L3 12ZM3 8L3 6L15 6L15 8L3 8Z",
            "folder", "M4 20C3.45 20 2.98 19.8 2.59 19.41C2.2 19.02 2 18.55 2 18L2 6C2 5.45 2.2 4.98 2.59 4.59C2.98 4.2 3.45 4 4 4L10 4L12 6L20 6C20.55 6 21.02 6.2 21.41 6.59C21.8 6.98 22 7.45 22 8L22 18C22 18.55 21.8 19.02 21.41 19.41C21.02 19.8 20.55 20 20 20L4 20ZM4 18L20 18L20 8L11.18 8L9.18 6L4 6L4 18ZM4 18L4 6L4 18Z",
            "radio", "M4 22C3.45 22 2.98 21.8 2.59 21.41C2.2 21.02 2 20.55 2 20L2 8C2 7.58 2.11 7.21 2.34 6.88C2.56 6.54 2.87 6.3 3.25 6.15L15.9 1L16.55 2.65L8.3 6L20 6C20.55 6 21.02 6.2 21.41 6.59C21.8 6.98 22 7.45 22 8L22 20C22 20.55 21.8 21.02 21.41 21.41C21.02 21.8 20.55 22 20 22L4 22ZM4 20L20 20L20 13L4 13L4 20ZM8 19C8.7 19 9.29 18.76 9.78 18.27C10.26 17.79 10.5 17.2 10.5 16.5C10.5 15.8 10.26 15.21 9.78 14.72C9.29 14.24 8.7 14 8 14C7.3 14 6.71 14.24 6.22 14.72C5.74 15.21 5.5 15.8 5.5 16.5C5.5 17.2 5.74 17.79 6.22 18.27C6.71 18.76 7.3 19 8 19ZM4 11L16 11L16 9L18 9L18 11L20 11L20 8L4 8L4 11ZM4 20L4 13L4 20Z",
            // 2026-12-13: Web mode tab (Material Symbols "language", Apache 2.0).
            "language", "M12 22C10.63 22 9.34 21.74 8.12 21.21C6.91 20.69 5.85 19.97 4.94 19.06C4.03 18.15 3.31 17.09 2.79 15.88C2.26 14.66 2 13.37 2 12C2 10.62 2.26 9.32 2.79 8.11C3.31 6.9 4.03 5.85 4.94 4.94C5.85 4.03 6.91 3.31 8.12 2.79C9.34 2.26 10.63 2 12 2C13.38 2 14.68 2.26 15.89 2.79C17.1 3.31 18.15 4.03 19.06 4.94C19.97 5.85 20.69 6.9 21.21 8.11C21.74 9.32 22 10.62 22 12C22 13.37 21.74 14.66 21.21 15.88C20.69 17.09 19.97 18.15 19.06 19.06C18.15 19.97 17.1 20.69 15.89 21.21C14.68 21.74 13.38 22 12 22ZM12 19.95C12.43 19.35 12.81 18.73 13.12 18.07C13.44 17.43 13.7 16.73 13.9 16L10.1 16C10.3 16.73 10.56 17.43 10.88 18.07C11.19 18.73 11.57 19.35 12 19.95ZM9.4 19.55C9.1 19 8.84 18.43 8.61 17.84C8.39 17.25 8.2 16.63 8.05 16L5.1 16C5.58 16.83 6.19 17.56 6.91 18.18C7.64 18.79 8.47 19.25 9.4 19.55ZM14.6 19.55C15.53 19.25 16.36 18.79 17.09 18.18C17.81 17.56 18.42 16.83 18.9 16L15.95 16C15.8 16.63 15.61 17.25 15.39 17.84C15.16 18.43 14.9 19 14.6 19.55ZM4.25 14L7.65 14C7.6 13.67 7.56 13.34 7.54 13.01C7.51 12.69 7.5 12.35 7.5 12C7.5 11.65 7.51 11.31 7.54 10.99C7.56 10.66 7.6 10.33 7.65 10L4.25 10C4.17 10.33 4.1 10.66 4.06 10.99C4.02 11.31 4 11.65 4 12C4 12.35 4.02 12.69 4.06 13.01C4.1 13.34 4.17 13.67 4.25 14ZM9.65 14L14.35 14C14.4 13.67 14.44 13.34 14.46 13.01C14.49 12.69 14.5 12.35 14.5 12C14.5 11.65 14.49 11.31 14.46 10.99C14.44 10.66 14.4 10.33 14.35 10L9.65 10C9.6 10.33 9.56 10.66 9.54 10.99C9.51 11.31 9.5 11.65 9.5 12C9.5 12.35 9.51 12.69 9.54 13.01C9.56 13.34 9.6 13.67 9.65 14ZM16.35 14L19.75 14C19.83 13.67 19.9 13.34 19.94 13.01C19.98 12.69 20 12.35 20 12C20 11.65 19.98 11.31 19.94 10.99C19.9 10.66 19.83 10.33 19.75 10L16.35 10C16.4 10.33 16.44 10.66 16.46 10.99C16.49 11.31 16.5 11.65 16.5 12C16.5 12.35 16.49 12.69 16.46 13.01C16.44 13.34 16.4 13.67 16.35 14ZM15.95 8L18.9 8C18.42 7.17 17.81 6.44 17.09 5.83C16.36 5.21 15.53 4.75 14.6 4.45C14.9 5 15.16 5.57 15.39 6.16C15.61 6.75 15.8 7.37 15.95 8ZM10.1 8L13.9 8C13.7 7.27 13.44 6.58 13.12 5.92C12.81 5.28 12.43 4.65 12 4.05C11.57 4.65 11.19 5.28 10.88 5.92C10.56 6.58 10.3 7.27 10.1 8ZM5.1 8L8.05 8C8.2 7.37 8.39 6.75 8.61 6.16C8.84 5.57 9.1 5 9.4 4.45C8.47 4.75 7.64 5.21 6.91 5.83C6.19 6.44 5.58 7.17 5.1 8Z",
            // 2026-12-13: Gothic preset card (Material Symbols "dark_mode", Apache 2.0).
            "dark_mode", "M12 21C9.5 21 7.38 20.12 5.62 18.38C3.88 16.62 3 14.5 3 12C3 9.5 3.88 7.38 5.62 5.62C7.38 3.88 9.5 3 12 3C12.23 3 12.46 3.01 12.69 3.02C12.91 3.04 13.13 3.07 13.35 3.1C12.67 3.58 12.12 4.21 11.71 4.99C11.3 5.76 11.1 6.6 11.1 7.5C11.1 9 11.62 10.28 12.68 11.32C13.72 12.38 15 12.9 16.5 12.9C17.42 12.9 18.26 12.7 19.02 12.29C19.79 11.88 20.42 11.33 20.9 10.65C20.93 10.87 20.96 11.09 20.98 11.31C20.99 11.54 21 11.77 21 12C21 14.5 20.12 16.62 18.38 18.38C16.62 20.12 14.5 21 12 21ZM12 19C13.47 19 14.78 18.6 15.95 17.79C17.12 16.98 17.97 15.93 18.5 14.62C18.17 14.71 17.83 14.78 17.5 14.82C17.17 14.88 16.83 14.9 16.5 14.9C14.45 14.9 12.7 14.18 11.26 12.74C9.82 11.3 9.1 9.55 9.1 7.5C9.1 7.17 9.12 6.83 9.18 6.5C9.22 6.17 9.29 5.83 9.38 5.5C8.07 6.03 7.02 6.88 6.21 8.05C5.4 9.22 5 10.53 5 12C5 13.93 5.68 15.58 7.05 16.95C8.42 18.32 10.07 19 12 19ZM11.75 12.25Z",
            "remove", "M5 13L5 11L19 11L19 13L5 13Z",
            "view_list", "M9 18L20 18L20 15.32L9 15.32L9 18ZM4 8.68L7 8.68L7 6L4 6L4 8.68ZM4 13.35L7 13.35L7 10.68L4 10.68L4 13.35ZM4 18L7 18L7 15.32L4 15.32L4 18ZM9 13.35L20 13.35L20 10.68L9 10.68L9 13.35ZM9 8.68L20 8.68L20 6L9 6L9 8.68ZM4 20C3.45 20 2.98 19.8 2.59 19.41C2.2 19.02 2 18.55 2 18L2 6C2 5.45 2.2 4.98 2.59 4.59C2.98 4.2 3.45 4 4 4L20 4C20.55 4 21.02 4.2 21.41 4.59C21.8 4.98 22 5.45 22 6L22 18C22 18.55 21.8 19.02 21.41 19.41C21.02 19.8 20.55 20 20 20L4 20Z",
            "open_in_full", "M3 21L3 13L5 13L5 17.6L17.6 5L13 5L13 3L21 3L21 11L19 11L19 6.4L6.4 19L11 19L11 21L3 21Z",
            "close_fullscreen", "M3.4 22L2 20.6L8.6 14L4 14L4 12L12 12L12 20L10 20L10 15.4L3.4 22ZM12 12L12 4L14 4L14 8.6L20.6 2L22 3.4L15.4 10L20 10L20 12L12 12Z",
            "refresh", "M12 20C9.77 20 7.88 19.23 6.33 17.68C4.78 16.12 4 14.23 4 12C4 9.77 4.78 7.88 6.33 6.33C7.88 4.78 9.77 4 12 4C13.15 4 14.25 4.24 15.3 4.71C16.35 5.19 17.25 5.87 18 6.75L18 4L20 4L20 11L13 11L13 9L17.2 9C16.67 8.07 15.94 7.33 15.01 6.8C14.09 6.27 13.08 6 12 6C10.33 6 8.92 6.58 7.75 7.75C6.58 8.92 6 10.33 6 12C6 13.67 6.58 15.08 7.75 16.25C8.92 17.42 10.33 18 12 18C13.28 18 14.44 17.63 15.47 16.9C16.51 16.17 17.23 15.2 17.65 14L19.75 14C19.28 15.77 18.33 17.21 16.9 18.32C15.47 19.44 13.83 20 12 20Z",
            "folder_open", "M4 20C3.45 20 2.98 19.8 2.59 19.41C2.2 19.02 2 18.55 2 18L2 6C2 5.45 2.2 4.98 2.59 4.59C2.98 4.2 3.45 4 4 4L10 4L12 6L20 6C20.55 6 21.02 6.2 21.41 6.59C21.8 6.98 22 7.45 22 8L11.18 8L9.18 6L4 6L4 18L6.4 10L23.5 10L20.93 18.57C20.79 19.01 20.55 19.35 20.19 19.61C19.83 19.87 19.43 20 19 20L4 20ZM6.1 18L19 18L20.8 12L7.9 12L6.1 18ZM6.1 18L7.9 12L6.1 18ZM4 8L4 6L4 8Z",
            "playlist_add", "M3 16L3 14L10 14L10 16L3 16ZM3 12L3 10L14 10L14 12L3 12ZM3 8L3 6L14 6L14 8L3 8ZM16 20L16 16L12 16L12 14L16 14L16 10L18 10L18 14L22 14L22 16L18 16L18 20L16 20Z",
            "library_music", "M12.5 15C13.2 15 13.79 14.76 14.28 14.28C14.76 13.79 15 13.2 15 12.5L15 7L18 7L18 5L14 5L14 10.5C13.78 10.33 13.55 10.21 13.3 10.12C13.05 10.04 12.78 10 12.5 10C11.8 10 11.21 10.24 10.72 10.72C10.24 11.21 10 11.8 10 12.5C10 13.2 10.24 13.79 10.72 14.28C11.21 14.76 11.8 15 12.5 15ZM8 18C7.45 18 6.98 17.8 6.59 17.41C6.2 17.02 6 16.55 6 16L6 4C6 3.45 6.2 2.98 6.59 2.59C6.98 2.2 7.45 2 8 2L20 2C20.55 2 21.02 2.2 21.41 2.59C21.8 2.98 22 3.45 22 4L22 16C22 16.55 21.8 17.02 21.41 17.41C21.02 17.8 20.55 18 20 18L8 18ZM8 16L20 16L20 4L8 4L8 16ZM4 22C3.45 22 2.98 21.8 2.59 21.41C2.2 21.02 2 20.55 2 20L2 6L4 6L4 20L18 20L18 22L4 22ZM8 4L8 16L8 4Z",
    };

    private static final Map<String, Path> CACHE = new HashMap<>();
    private static final Paint FILL = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint STROKE = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        FILL.setStyle(Paint.Style.FILL);
        STROKE.setStyle(Paint.Style.STROKE);
        STROKE.setStrokeCap(Paint.Cap.ROUND);
        STROKE.setStrokeJoin(Paint.Join.ROUND);
    }

    /** Parse "M x y L x y C x1 y1 x2 y2 x y Z" (letters glued to numbers) into a 24-unit path. */
    static Path parse(String d) {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        int n = d.length();
        int i = 0;
        char cmd = 0;
        float[] v = new float[6];
        while (i < n) {
            char c = d.charAt(i);
            if (c == 'M' || c == 'L' || c == 'C' || c == 'Z') {
                cmd = c;
                i++;
                if (c == 'Z') { p.close(); continue; }
            }
            int need = cmd == 'C' ? 6 : 2;
            for (int k = 0; k < need; k++) {
                while (i < n && d.charAt(i) == ' ') i++;
                int start = i;
                while (i < n) {
                    char ch = d.charAt(i);
                    if ((ch >= '0' && ch <= '9') || ch == '.' || (ch == '-' && i == start)) i++;
                    else break;
                }
                v[k] = start < i ? Float.parseFloat(d.substring(start, i)) : 0f;
            }
            if (cmd == 'M') p.moveTo(v[0], v[1]);
            else if (cmd == 'L') p.lineTo(v[0], v[1]);
            else if (cmd == 'C') p.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]);
            while (i < n && d.charAt(i) == ' ') i++;
        }
        return p;
    }

    private static synchronized Path material(String name) {
        Path cached = CACHE.get(name);
        if (cached != null) return cached;
        for (int i = 0; i < DATA.length; i += 2) {
            if (DATA[i].equals(name)) {
                Path p = parse(DATA[i + 1]);
                CACHE.put(name, p);
                return p;
            }
        }
        return null;
    }

    static boolean has(String name) {
        return material(name) != null || isCustom(name);
    }

    private static boolean isCustom(String name) {
        return "guitar".equals(name) || "electric_guitar".equals(name) || "sax".equals(name)
                || "grand_piano".equals(name) || "logo".equals(name) || "eq_sliders".equals(name)
                || "treble_clef".equals(name) || "podcast_back_15".equals(name) || "podcast_forward_30".equals(name);
    }

    /** Draw icon {@code name} centred on (cx, cy), {@code size} px square, in {@code color}. */
    static synchronized void draw(Canvas c, String name, float cx, float cy, float size, int color) {
        if (c == null || name == null || size <= 0f) return;
        float s = size / 24f;
        c.save();
        c.translate(cx - size / 2f, cy - size / 2f);
        c.scale(s, s);
        FILL.setColor(color);
        FILL.setShader(null);
        STROKE.setColor(color);
        STROKE.setShader(null);
        Path m = material(name);
        if (m != null) {
            c.drawPath(m, FILL);
        } else {
            drawCustom(c, name, color);
        }
        c.restore();
    }

    // ---------------------------------------------------------------------------------------
    // Hand-drawn shapes on the same 24-unit grid.
    // ---------------------------------------------------------------------------------------

    private static void drawCustom(Canvas c, String name, int color) {
        switch (name) {
            case "guitar": guitar(c, false); break;
            case "electric_guitar": guitar(c, true); break;
            case "sax": sax(c); break;
            case "grand_piano": grandPiano(c); break;
            case "logo": logo(c); break;
            case "eq_sliders": eqSliders(c); break;
            case "treble_clef": trebleClef(c); break;
            case "podcast_back_15": podcastSkip(c, false, color); break;
            case "podcast_forward_30": podcastSkip(c, true, color); break;
            default: break;
        }
    }

    /** Time-skip arrows, drawn as vectors so they inherit the themed accent color. */
    private static void podcastSkip(Canvas c, boolean forward, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.save();
        if (forward) c.scale(-1f, 1f, 12f, 12f);
        c.drawArc(2.5f, 3f, 21.5f, 22f, -145f, -305f, false, p);
        p.setStyle(Paint.Style.FILL);
        Path tip = new Path();
        tip.moveTo(8.2f, 3f);
        tip.lineTo(14.6f, .3f);
        tip.lineTo(14.6f, 5.7f);
        tip.close();
        c.drawPath(tip, p);
        c.restore();
        p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(9.4f);
        c.drawText(forward ? "30" : "15", 12f, 16f, p);
    }

    private static void guitar(Canvas c, boolean electric) {
        Path body = new Path();
        if (electric) {
            // Single-cut solid body: rounded lower bout with a horn on the upper treble side.
            body.addCircle(12f, 16.6f, 5.0f, Path.Direction.CW);
            Path upper = new Path();
            upper.addCircle(11.3f, 11.6f, 3.6f, Path.Direction.CW);
            body.op(upper, Path.Op.UNION);
            Path horn = new Path();
            horn.moveTo(13.4f, 9.6f);
            horn.cubicTo(15.4f, 9.0f, 16.2f, 10.6f, 16.0f, 12.6f);
            horn.lineTo(13.2f, 13.6f);
            horn.close();
            body.op(horn, Path.Op.UNION);
        } else {
            body.addCircle(12f, 16.8f, 5.0f, Path.Direction.CW);
            Path upper = new Path();
            upper.addCircle(12f, 10.9f, 3.7f, Path.Direction.CW);
            body.op(upper, Path.Op.UNION);
        }
        Path neck = new Path();
        neck.addRect(11.15f, 2.2f, 12.85f, 11f, Path.Direction.CW);
        body.op(neck, Path.Op.UNION);
        Path head = new Path();
        head.addRoundRect(new RectF(10.3f, 0.6f, 13.7f, 3.4f), 0.8f, 0.8f, Path.Direction.CW);
        body.op(head, Path.Op.UNION);
        Path cut = new Path();
        if (electric) {
            cut.addRoundRect(new RectF(10.0f, 13.6f, 14.0f, 14.9f), 0.4f, 0.4f, Path.Direction.CW);
            cut.addRoundRect(new RectF(10.0f, 16.3f, 14.0f, 17.6f), 0.4f, 0.4f, Path.Direction.CW);
        } else {
            cut.addCircle(12f, 14.2f, 1.6f, Path.Direction.CW);
        }
        cut.addRect(10.2f, 19.0f, 13.8f, 19.8f, Path.Direction.CW);
        body.op(cut, Path.Op.DIFFERENCE);
        c.save();
        c.rotate(electric ? 38f : -28f, 12f, 12f);
        c.scale(0.92f, 0.92f, 12f, 12f);
        c.drawPath(body, FILL);
        c.restore();
    }

    private static void sax(Canvas c) {
        STROKE.setStrokeWidth(2.4f);
        Path tube = new Path();
        tube.moveTo(8.4f, 2.4f);
        tube.lineTo(9.8f, 5.2f);
        tube.cubicTo(10.6f, 7.4f, 10.2f, 12.0f, 10.2f, 15.6f);
        tube.cubicTo(10.2f, 21.4f, 16.6f, 21.6f, 16.9f, 16.0f);
        tube.lineTo(17.2f, 12.6f);
        c.drawPath(tube, STROKE);
        Path bell = new Path();
        bell.moveTo(15.3f, 13.2f);
        bell.lineTo(19.8f, 9.8f);
        bell.lineTo(20.6f, 13.6f);
        bell.lineTo(18.6f, 14.2f);
        bell.close();
        c.drawPath(bell, FILL);
        // mouthpiece and keys
        c.drawCircle(8.0f, 1.9f, 0.9f, FILL);
        int keyColor = FILL.getColor();
        FILL.setColor(0xFF1A1614);
        c.drawCircle(10.25f, 9.5f, 0.55f, FILL);
        c.drawCircle(10.25f, 12.0f, 0.55f, FILL);
        c.drawCircle(10.3f, 14.5f, 0.55f, FILL);
        FILL.setColor(keyColor);
    }

    private static void grandPiano(Canvas c) {
        Path lid = new Path();
        lid.moveTo(2.8f, 10.6f);
        lid.lineTo(5.6f, 3.8f);
        lid.cubicTo(12.0f, 3.0f, 17.4f, 6.2f, 21.2f, 10.6f);
        lid.close();
        c.drawPath(lid, FILL);
        c.drawRect(2.6f, 11.2f, 21.4f, 14.0f, FILL);
        c.drawRect(4.2f, 14.0f, 5.4f, 20.6f, FILL);
        c.drawRect(18.6f, 14.0f, 19.8f, 20.6f, FILL);
        c.drawRect(11.4f, 14.0f, 12.6f, 18.2f, FILL);
        c.drawRect(9.8f, 18.2f, 14.2f, 19.0f, FILL);
        int keep = FILL.getColor();
        FILL.setColor(0xFF1A1614);
        for (int k = 0; k < 9; k++) c.drawRect(3.6f + k * 1.95f, 12.5f, 4.3f + k * 1.95f, 13.6f, FILL);
        FILL.setColor(keep);
    }

    /** Headphones with a waveform between the cups, like the mockup logo. */
    private static void logo(Canvas c) {
        STROKE.setStrokeWidth(2.0f);
        Path band = new Path();
        band.addArc(new RectF(2.6f, 2.6f, 21.4f, 21.4f), 180f, 180f);
        c.drawPath(band, STROKE);
        c.drawRoundRect(new RectF(1.2f, 11.6f, 4.8f, 20.4f), 1.4f, 1.4f, FILL);
        c.drawRoundRect(new RectF(19.2f, 11.6f, 22.8f, 20.4f), 1.4f, 1.4f, FILL);
        STROKE.setStrokeWidth(1.1f);
        float[] h = new float[]{1.4f, 3.0f, 5.6f, 2.4f, 7.0f, 3.6f, 4.8f, 2.0f};
        for (int k = 0; k < h.length; k++) {
            float x = 7.4f + k * 1.3f;
            c.drawLine(x, 15.6f - h[k] / 2f, x, 15.6f + h[k] / 2f, STROKE);
        }
    }

    /** Three vertical faders with knobs at different heights (Equalizer tab). */
    private static void eqSliders(Canvas c) {
        STROKE.setStrokeWidth(1.8f);
        float[] xs = new float[]{6f, 12f, 18f};
        float[] ys = new float[]{9f, 15.5f, 7.5f};
        for (int k = 0; k < 3; k++) {
            c.drawLine(xs[k], 3f, xs[k], 21f, STROKE);
            c.drawRoundRect(new RectF(xs[k] - 2.6f, ys[k] - 1.6f, xs[k] + 2.6f, ys[k] + 1.6f), 0.8f, 0.8f, FILL);
        }
    }

    /** A simplified G clef for the Treble card. */
    private static void trebleClef(Canvas c) {
        STROKE.setStrokeWidth(1.7f);
        Path p = new Path();
        p.moveTo(12.6f, 22.0f);
        p.cubicTo(13.6f, 15.0f, 12.0f, 6.0f, 12.8f, 3.2f);
        p.cubicTo(13.4f, 1.2f, 15.6f, 2.2f, 15.0f, 4.6f);
        p.cubicTo(14.4f, 7.4f, 8.0f, 10.6f, 7.6f, 14.6f);
        p.cubicTo(7.2f, 18.2f, 11.2f, 19.6f, 13.8f, 18.4f);
        p.cubicTo(16.6f, 17.0f, 16.2f, 12.8f, 13.0f, 12.6f);
        p.cubicTo(10.6f, 12.6f, 9.8f, 15.2f, 11.4f, 16.4f);
        c.drawPath(p, STROKE);
        c.drawCircle(11.6f, 21.4f, 1.3f, FILL);
    }

    // ---------------------------------------------------------------------------------------
    // Optional painted art and Drawable wrapper
    // ---------------------------------------------------------------------------------------

    private static final Map<String, Bitmap> ART = new HashMap<>();
    private static final Map<String, Boolean> ART_MISSING = new HashMap<>();

    /** A painted bitmap named {@code resName} in drawable-nodpi, or null when none is bundled. */
    static synchronized Bitmap optionalArt(Context ctx, String resName) {
        if (ctx == null || resName == null) return null;
        Bitmap b = ART.get(resName);
        if (b != null) return b;
        if (ART_MISSING.containsKey(resName)) return null;
        try {
            // 2026-12-08: the installed package ID (com.purdydesign.audioequalizerpro) no longer
            // matches the Java/resource package, so look up by the resource package instead.
            // old: int id = ctx.getResources().getIdentifier(resName, "drawable", ctx.getPackageName());
            String resPkg = ctx.getResources().getResourcePackageName(R.mipmap.ic_launcher);
            int id = ctx.getResources().getIdentifier(resName, "drawable", resPkg);
            if (id != 0) {
                b = BitmapFactory.decodeResource(ctx.getResources(), id);
            }
        } catch (Throwable ignored) {
            b = null;
        }
        if (b != null) ART.put(resName, b);
        else ART_MISSING.put(resName, Boolean.TRUE);
        return b;
    }

    /** Icon as a Drawable (for TextView compound drawables and buttons). */
    static Drawable drawable(final String name, final int color, final int sizePx) {
        return new Drawable() {
            private int tint = color;
            @Override public void draw(Canvas canvas) {
                Rect b = getBounds();
                ProIcons.draw(canvas, name, b.exactCenterX(), b.exactCenterY(),
                        Math.min(b.width(), b.height()), tint);
            }
            @Override public void setAlpha(int alpha) {
                tint = (tint & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
                invalidateSelf();
            }
            @Override public void setColorFilter(ColorFilter cf) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
            @Override public int getIntrinsicWidth() { return sizePx; }
            @Override public int getIntrinsicHeight() { return sizePx; }
        };
    }
}
