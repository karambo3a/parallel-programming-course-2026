package lab3.stage1;


import java.util.Arrays;
import java.util.List;
import lab3.Schedule;

public class ThreadSearch extends Searcher {
    private final int threadsCnt;
    private final FlightIndex flightIndex;
    private List<WorkerStats> lastStats = List.of();

    public ThreadSearch(FlightIndex flightIndex, Schedule schedule, int threadsCnt) {
        super(flightIndex, schedule);
        this.threadsCnt = threadsCnt;
        this.flightIndex = flightIndex;
    }

    public SearchResult search(int from, int to, int day) throws InterruptedException {
        lastStats = List.of();
        var firstFlights = flightIndex.findDepartures(from, day * 1440, (day + 1) * 1440 - 1);
        Thread[] threads = new Thread[threadsCnt];
        SearchResult[] searchResults = new SearchResult[threadsCnt];
        WorkerStats[] statistics = new WorkerStats[threadsCnt];
        Throwable[] failures = new Throwable[threadsCnt];

        for (int i = 0; i < threadsCnt; ++i) {
            var threadId = i;
            threads[i] = new Thread(() -> {
                int begin = (int) ((long) firstFlights.size() * threadId / threadsCnt);
                int end = (int) ((long) firstFlights.size() * (threadId + 1) / threadsCnt);

                try {
                    var result = searchRange(from, to, firstFlights, begin, end);
                    searchResults[threadId] = result;
                    statistics[threadId] = new WorkerStats(String.valueOf(threadId), end - begin, result.count());
                } catch (Throwable failure) {
                    failures[threadId] = failure;
                }
            });
            threads[i].start();
        }

        for (var thread : threads) {
            thread.join();
        }
        for (var failure : failures) {
            if (failure != null) {
                throw new IllegalStateException(failure);
            }
        }

        lastStats = List.copyOf(Arrays.asList(statistics));

        var accumulator = new SearchResultBuilder();
        for (var result : searchResults) {
            accumulator.merge(result);
        }
        return accumulator.finish();
    }

    public List<WorkerStats> lastStats() {
        return lastStats;
    }
}
