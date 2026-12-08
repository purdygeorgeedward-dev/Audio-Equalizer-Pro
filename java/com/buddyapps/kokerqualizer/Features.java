package com.buddyapps.kokerqualizer;

/**
 * Feature switches (2026-12-08).
 *
 * Two features are turned off for the Google Play build, because the permissions they need were
 * removed from AndroidManifest.xml (see the dated comments there). Their code stays in place;
 * setting a switch back to true restores the feature once its permissions are restored too.
 */
final class Features {
    private Features() {}

    /** The floating orb over other apps (needs SYSTEM_ALERT_WINDOW, "Appear on top"). */
    static final boolean FLOATING_ORB = false;

    /** Car Mode's GPS speed-linked highway boost (needs ACCESS_FINE/COARSE_LOCATION). The manual
     *  HWY button is not affected. */
    static final boolean CAR_GPS_SPEED = false;
}
