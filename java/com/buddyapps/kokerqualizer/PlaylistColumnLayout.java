package com.buddyapps.kokerqualizer;

/** Shared header/row layout, with two independently draggable separators. All values are in dp. */
final class PlaylistColumnLayout {
    private final boolean folderIndex;
    private boolean folderTrackDefaults;
    private float titleFraction = .55f, artistEndFraction = .80f;
    private float folderFraction = Float.NaN;
    /** 2026-12-13: no minimum width for playlist columns ("There should be no minimum column width.");
     *  2 dp only keeps the two dividers apart so each can still be grabbed. */
    static final float NO_MIN = 2f;

    PlaylistColumnLayout() { this(false); }

    private PlaylistColumnLayout(boolean folderIndex) { this.folderIndex = folderIndex; }

    static PlaylistColumnLayout folders() { return new PlaylistColumnLayout(true); }

    static PlaylistColumnLayout folderTracks() {
        PlaylistColumnLayout layout = new PlaylistColumnLayout();
        // Leave room on both sides of each grip at phone widths instead of pinning
        // the Artist or Duration column at its minimum on first use.
        layout.folderTrackDefaults = true;
        return layout;
    }
    private int trackCount = 1;

    void setTrackCount(int count) { trackCount = Math.max(1, count); }

    /** 2026-12-12: track-number text scale (playlist text size / 14 sp), so the column grows with it. */
    private float textScale = 1f;

    void setTextScale(float scale) { textScale = Float.isFinite(scale) && scale > 0f ? scale : 1f; }

    private float numberWidth(float width) {
        // 2026-12-12: widens with the playlist text size. Old:
        // return Math.min(width / 4f, Math.max(18f, 6f + 8f * Integer.toString(trackCount).length()));
        return Math.min(width / 4f, Math.max(18f, 6f + 8f * Integer.toString(trackCount).length()) * textScale);
    }

    float[] widths(float width) {
        width = Math.max(0f, width);
        if (folderIndex) {
            // float icon = Math.min(32f, width / 4f);
            // 2026-12-13: the folder icon column follows the list text size, as the # column does.
            float icon = Math.min(32f * textScale, width / 4f);
            float room = width - icon;
            float scale = Math.min(1f, room / 170f);
            float minName = 70f * scale;
            float maxName = room - 48f * scale;
            // float name = Float.isNaN(folderFraction) ? minName + .70f * (maxName - minName)
            //         : clamp(folderFraction * room, minName, maxName);
            // 2026-12-13: no minimum column width in the folder list either (folders view to work like the
            // playlist). The old 70/48 dp limits only place the dividers until one is moved.
            float name = Float.isNaN(folderFraction) ? clamp(minName + .70f * (maxName - minName), NO_MIN, room - NO_MIN)
                    : clamp(folderFraction * room, NO_MIN, room - NO_MIN);
            return new float[]{icon, name, room - name};
        }
        float number = numberWidth(width);
        float room = width - number;
        float scale = Math.min(1f, room / 185f);
        float titleMin = 66f * scale, artistMin = 51f * scale, timeMin = 37f * scale;
        if (folderTrackDefaults) {
            float extra = Math.max(0f, room - titleMin - artistMin - timeMin);
            return new float[]{number, titleMin + .60f * extra, artistMin + .22f * extra, timeMin + .18f * extra};
        }
        // float first = clamp(titleFraction * room, titleMin, room - artistMin - timeMin);
        // float second = clamp(artistEndFraction * room, first + artistMin, room - timeMin);
        // 2026-12-13: no minimum column width.
        float first = clamp(titleFraction * room, NO_MIN, room - 2 * NO_MIN);
        float second = clamp(artistEndFraction * room, first + NO_MIN, room - NO_MIN);
        return new float[]{number, first, second - first, room - second};
    }

    void moveDivider(int divider, float x, float width) {
        float[] w = widths(width);
        float room = width - w[0];
        if (room <= 0f || !Float.isFinite(x)) return;
        if (folderIndex) {
            float scale = Math.min(1f, room / 170f);
            // if (divider == 2) folderFraction = clamp(x - w[0], 70f * scale, room - 48f * scale) / room;
            // 2026-12-13: no minimum column width.
            if (divider == 2) folderFraction = clamp(x - w[0], NO_MIN, room - NO_MIN) / room;
            return;
        }
        float scale = Math.min(1f, room / 185f);
        if (divider == 2 || divider == 3) folderTrackDefaults = false;
        float second = w[1] + w[2];
        // 2026-12-13: no minimum column width. Old clamps: 66/51/37 dp times scale.
        // if (divider == 2) {
        //     titleFraction = clamp(x - w[0], 66f * scale, second - 51f * scale) / room;
        //     artistEndFraction = second / room;
        // } else if (divider == 3) {
        //     titleFraction = w[1] / room;
        //     artistEndFraction = clamp(x - w[0], w[1] + 51f * scale, room - 37f * scale) / room;
        // }
        if (divider == 2) {
            titleFraction = clamp(x - w[0], NO_MIN, second - NO_MIN) / room;
            artistEndFraction = second / room;
        } else if (divider == 3) {
            titleFraction = w[1] / room;
            artistEndFraction = clamp(x - w[0], w[1] + NO_MIN, room - NO_MIN) / room;
        }
    }

    /** Classify a move starting on a divider without stealing a vertical scroll. */
    static int dragAxis(float dx, float dy, float slop) {
        dx = Math.abs(dx);
        dy = Math.abs(dy);
        return dx > slop && dx > dy * 1.5f ? 1 : dy > slop ? -1 : 0;
    }

    /** 2026-12-11: divider positions as text, so they can be saved between runs. */
    String save() {
        return String.format(java.util.Locale.ROOT, "%.4f;%.4f;%.4f;%d",
                titleFraction, artistEndFraction, Float.isNaN(folderFraction) ? -1f : folderFraction,
                folderTrackDefaults ? 1 : 0);
    }

    /** 2026-12-11: puts back positions from {@link #save()}; bad or missing text keeps the defaults. */
    void restore(String saved) {
        if (saved == null || saved.isEmpty()) return;
        String[] p = saved.split(";");
        if (p.length < 4) return;
        try {
            float title = Float.parseFloat(p[0]), artistEnd = Float.parseFloat(p[1]), folder = Float.parseFloat(p[2]);
            if (!Float.isFinite(title) || !Float.isFinite(artistEnd) || !Float.isFinite(folder)) return;
            titleFraction = clamp(title, 0f, 1f);
            artistEndFraction = clamp(artistEnd, titleFraction, 1f);
            folderFraction = folder < 0f ? Float.NaN : clamp(folder, 0f, 1f);
            folderTrackDefaults = "1".equals(p[3].trim());
        } catch (NumberFormatException ignored) {
            // keep defaults
        }
    }

    private static float clamp(float x, float lo, float hi) { return Math.max(lo, Math.min(hi, x)); }
}
