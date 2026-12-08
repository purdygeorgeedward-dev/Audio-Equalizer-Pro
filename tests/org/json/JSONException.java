package org.json;

/**
 * Test-only stand-in for Android's org.json.JSONException (2026-12-08).
 *
 * The SDK's android.jar has only stubs for org.json ("Stub!" at run time), so the unit test
 * harness on CI puts these classes ahead of android.jar on the class path. Never packaged into
 * the APK: build-apk.sh compiles only java/ and build/gen/.
 */
public class JSONException extends Exception {
    public JSONException(String message) { super(message); }
    public JSONException(String message, Throwable cause) { super(message, cause); }
}
