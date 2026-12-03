package lab3.stage1;

import java.util.List;
import lab3.Schedule;

public abstract class Searcher {
    private final FlightIndex flightIndex;
    private final Schedule schedule;

    Searcher(FlightIndex flightIndex, Schedule schedule) {
        this.flightIndex = flightIndex;
        this.schedule = schedule;
    }

    SearchResult searchRange(int from, int to, List<Integer> firstFlights, int begin, int end) {
        var accumulator = new SearchResultBuilder();

        for (int i = begin; i < end; i++) {
            int f1 = firstFlights.get(i);
            int x = schedule.to(f1);

            if (x == from) {
                continue;
            }

            if (x == to) {
                accumulator.add(new Route(schedule.price(f1), schedule.arr(f1) - schedule.dep(f1), new int[]{f1}));
                continue;
            }

            var secondFlights = flightIndex.findDepartures(x, schedule.arr(f1) + 60, schedule.arr(f1) + 360);

            var result = searchSecondRange(from, to, f1, secondFlights, 0, secondFlights.size());
            accumulator.merge(result);
        }

        return accumulator.finish();
    }

    SearchResult searchSecondRange(int from, int to, int f1, List<Integer> secondFlights, int begin, int end) {
        if (from == to) {
            return new SearchResult(0, List.of());
        }

        var accumulator = new SearchResultBuilder();
        int x = schedule.to(f1);

        for (int i = begin; i < end; i++) {
            int f2 = secondFlights.get(i);
            int y = schedule.to(f2);

            if (y == from || y == x) {
                continue;
            }

            if (y == to) {
                accumulator.add(new Route(
                        schedule.price(f1) + schedule.price(f2),
                        schedule.arr(f2) - schedule.dep(f1),
                        new int[]{f1, f2}
                ));
                continue;
            }

            var thirdFlights = flightIndex.findDeparturesTo(y, to, schedule.arr(f2) + 60, schedule.arr(f2) + 360);

            for (int f3 : thirdFlights) {
                accumulator.add(new Route(
                                schedule.price(f1) + schedule.price(f2) + schedule.price(f3),
                                schedule.arr(f3) - schedule.dep(f1),
                                new int[]{f1, f2, f3}
                        )
                );
            }
        }

        return accumulator.finish();
    }

    public SearchResult search(int from, int to, int day)
            throws InterruptedException {
        throw new UnsupportedOperationException();
    }

    public List<WorkerStats> lastStats() {
        return List.of();
    }
}
