package com.buddyapps.kokerqualizer;

/**
 * Decides whether an audio-effect session broadcast is a real playback.
 *
 * <p>Those broadcasts are not protected, so any app can send one. The service asks the platform
 * which sessions are actually playing and passes that observation here. {@code 1} means the
 * session was seen, {@code 0} means the platform listed playbacks and this session was not among
 * them, and {@code -1} means this API cannot report session ids at all.
 */
final class AudioSessionGate {
    static final int ACCEPT = 1;
    static final int DELAY = 2;
    static final int REJECT = 0;

    private AudioSessionGate() {}

    /**
     * An observed session is accepted at once. A session the platform can see and did not list is
     * delayed once, because the broadcast can arrive before the playback config. When session ids
     * cannot be read, a non-empty package name plus some active playback is the only remaining
     * signal, and anything weaker is rejected.
     */
    // 2026-12-08: kept for the record; see the three-argument version below.
    // static int onOpen(int observation, boolean legacyTrusted) {
    //     if (observation > 0) return ACCEPT;
    //     if (observation == 0) return DELAY;
    //     return legacyTrusted ? ACCEPT : REJECT;
    // }
    static int onOpen(int observation, boolean legacyTrusted) {
        return onOpen(observation, legacyTrusted, legacyTrusted);
    }

    /**
     * 2026-12-08: session ids come from AudioPlaybackConfiguration methods that are not in the public
     * SDK, so on current phones they usually cannot be read ({@code -1}). Players often announce a
     * session before they start playing, when nothing is playing yet, and that open used to be
     * rejected outright, so the equalizer never attached to the player. Now an open that names a
     * package is delayed and checked again once playback has had time to start.
     */
    static int onOpen(int observation, boolean legacyTrusted, boolean hasPackage) {
        if (observation > 0) return ACCEPT;
        if (observation == 0) return DELAY;
        if (legacyTrusted) return ACCEPT;
        return hasPackage ? DELAY : REJECT;
    }

    /**
     * A close for a session that is not currently playing is accepted. A close that arrives while
     * the session still looks like it is playing is delayed, then accepted only if the session is
     * gone. A spoofed close during real playback therefore stays ignored.
     */
    static int onClose(int observation) {
        if (observation > 0) return DELAY;
        return ACCEPT;
    }
}
