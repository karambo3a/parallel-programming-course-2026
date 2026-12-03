package lab3.stage1;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;
import lab3.Schedule;

public class ForkJoinSearch extends Searcher {
    private final int threshold;
    private final FlightIndex flightIndex;
    private final Schedule schedule;
    private final ForkJoinPool pool;

    private List<WorkerStats> lastStats = List.of();

    public ForkJoinSearch(FlightIndex flightIndex, Schedule schedule, int threadsCnt, int threshold) {
        super(flightIndex, schedule);
        this.flightIndex = flightIndex;
        this.schedule = schedule;
        this.threshold = threshold;
        this.pool = new ForkJoinPool(threadsCnt);
    }

    public SearchResult search(int from, int to, int day) {
        lastStats = List.of();
        var statistics = new ConcurrentHashMap<String, WorkerCounters>();

        var firstFlights = flightIndex.findDepartures(from, day * 1440, (day + 1) * 1440 - 1);

        var result = pool.invoke(new Task(from, to, firstFlights, 0, firstFlights.size(), -1, statistics));

        var snapshot = new ArrayList<WorkerStats>();

        statistics.forEach((worker, counters) ->
                snapshot.add(new WorkerStats(worker, counters.firstFlights, counters.count))
        );

        lastStats = List.copyOf(snapshot);

        return result;
    }

    private class Task extends RecursiveTask<SearchResult> {
        private final int from;
        private final int to;
        private final List<Integer> flights;
        private final int begin;
        private final int end;
        private final int firstFlightId;

        private final ConcurrentHashMap<String, WorkerCounters> statistics;

        Task(int from, int to, List<Integer> flights,
             int begin, int end, int firstFlightId,
             ConcurrentHashMap<String, WorkerCounters> statistics
        ) {
            this.from = from;
            this.to = to;
            this.flights = flights;
            this.begin = begin;
            this.end = end;
            this.firstFlightId = firstFlightId;
            this.statistics = statistics;
        }

        @Override
        protected SearchResult compute() {
            if (end - begin > threshold) {
                int mid = begin + (end - begin) / 2;

                var left = new Task(
                        from, to, flights, begin, mid,
                        firstFlightId, statistics
                );

                var right = new Task(
                        from, to, flights, mid, end,
                        firstFlightId, statistics
                );

                left.fork();
                var rightResult = right.compute();
                var leftResult = left.join();

                return merge(leftResult, rightResult);
            }

            if (firstFlightId == -1) {
                return processFirstFlights();
            }

            var result = searchSecondRange(
                    from, to, firstFlightId,
                    flights, begin, end
            );

            recordStats(0, result.count());

            return result;
        }

        private SearchResult processFirstFlights() {
            long directCount = 0;
            var accumulator = new SearchResultBuilder();

            for (int i = begin; i < end; i++) {
                int f1 = flights.get(i);
                int x = schedule.to(f1);

                if (x == from) {
                    continue;
                }

                if (x == to) {
                    directCount++;
                    accumulator.add(new Route(
                            schedule.price(f1),
                            schedule.arr(f1) - schedule.dep(f1),
                            new int[]{f1}
                    ));

                    continue;
                }

                var secondFlights = flightIndex.findDepartures(x, schedule.arr(f1) + 60, schedule.arr(f1) + 360);
                var result = new Task(from, to, secondFlights, 0, secondFlights.size(), f1, statistics)
                        .compute();
                accumulator.merge(result);
            }

            recordStats(end - begin, directCount);

            return accumulator.finish();
        }

        private void recordStats(int firstFlights, long count) {
            var counters = statistics.computeIfAbsent(
                    Thread.currentThread().getName(),
                    _ -> new WorkerCounters()
            );

            counters.firstFlights += firstFlights;
            counters.count += count;
        }
    }

    private SearchResult merge(SearchResult left, SearchResult right) {
        var accumulator = new SearchResultBuilder();
        accumulator.merge(left);
        accumulator.merge(right);

        return accumulator.finish();
    }

    public List<WorkerStats> lastStats() {
        return lastStats;
    }

    private static class WorkerCounters {
        int firstFlights;
        long count;
    }
}