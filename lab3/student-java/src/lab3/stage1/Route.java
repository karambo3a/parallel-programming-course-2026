package lab3.stage1;

import java.util.Arrays;
import java.util.Comparator;

public record Route(int price, int duration, int[] flightIds) {
    static final Comparator<Route> BEST_FIRST = (a, b) -> {
        if (a.price != b.price) {
            return Integer.compare(a.price, b.price);
        }

        if (a.duration != b.duration) {
            return Integer.compare(a.duration, b.duration);
        }
        return Arrays.compare(a.flightIds, b.flightIds);
    };
}
