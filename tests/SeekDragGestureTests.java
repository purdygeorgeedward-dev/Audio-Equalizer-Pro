package com.buddyapps.kokerqualizer;

public final class SeekDragGestureTests {
    public static void main(String[] args) {
        SeekDragGesture g = new SeekDragGesture(8);
        g.down(100, 50);
        check(!g.move(104, 50), "small movement must not seek");
        check(!g.move(102, 64), "vertical swipe must not seek");
        check(!g.move(150, 64), "vertical gesture cannot turn into an accidental seek");
        g.down(100, 50);
        check(!g.move(108, 57), "ambiguous diagonal must not seek");
        check(g.move(115, 53), "deliberate right scrub");
        check(g.move(101, 50), "scrub stays active after moving back");
        g.down(100, 50);
        check(!g.move(100, 50), "touch without motion must not seek");
        check(g.move(90, 49), "deliberate left scrub");
        System.out.println("Seek drag gesture tests passed");
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
