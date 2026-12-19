package com.buddyapps.kokerqualizer;

public final class TimelineDragTests {
    public static void main(String[] args) {
        TimelineDrag drag = new TimelineDrag(8);
        check(!drag.begin(180, 20, 100, 20, 10));
        check(!drag.move(205, 20));
        check(drag.begin(100, 20, 100, 20, 10));
        check(!drag.move(105, 20));
        check(drag.move(110, 21));
        check(drag.move(112, 45));
        drag.reset();
        check(!drag.move(120, 20));
        check(drag.begin(100, 20, 100, 20, 10));
        check(!drag.move(101, 32));
        check(!drag.move(130, 35));
        check(drag.begin(96, 20, 100, 20, 10));
        check(drag.move(80, 20));
        System.out.println("12 timeline gesture checks passed");
    }

    private static void check(boolean result) {
        if (!result) throw new AssertionError("Timeline gesture check failed");
    }
}
