package com.buddyapps.kokerqualizer;

public final class SeekDragGestureTests {
    public static void main(String[] args) {
        SeekDragGesture g = new SeekDragGesture(8);
        g.down(100, 50, 1000);
        check(!g.release(100, 50, 1119), "brief tap must not seek");
        g.down(100, 50, 1000);
        check(g.release(100, 50, 1120), "brief hold keeps press-to-seek");
        g.down(100, 50, 1000);
        check(!g.move(108, 57, 1050), "ambiguous diagonal must not start a scrub");
        check(!g.move(115, 53, 1119), "sideways movement must wait out the delay");
        check(g.move(116, 54, 1120), "deliberate right scrub");
        check(g.release(101, 50, 1130), "scrub stays active after moving back");
        g.down(100, 50, 2000);
        check(!g.move(102, 64, 2020), "vertical swipe must not seek");
        check(!g.release(150, 64, 2300), "vertical swipe still must not seek after delay");
        g.down(100, 50, 3000);
        check(g.move(90, 49, 3125), "deliberate left scrub");
        System.out.println("Seek intent and delay tests passed");
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
