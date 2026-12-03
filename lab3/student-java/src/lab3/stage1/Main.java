package lab3.stage1;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import lab3.Schedule;

public class Main {
    private record Query(String text, int from, int to, int day) {
    }

    static void main(String[] args) throws Exception {
        boolean checkOnly = Arrays.asList(args).contains("--check");
        args = Arrays.stream(args).filter(arg -> !arg.equals("--check")).toArray(String[]::new);
        String mode = args.length > 0 ? args[0] : "sequential";
        int threads = args.length > 1 ? Integer.parseInt(args[1]) : Runtime.getRuntime().availableProcessors();
        int threshold = args.length > 2 ? Integer.parseInt(args[2]) : 256;

        var data = Path.of("../data");
        var schedule = Schedule.open(data.resolve("schedule.bin"));
        var index = new FlightIndex(schedule);

        Searcher searcher = switch (mode) {
            case "sequential" -> new SequentialSearch(index, schedule);
            case "threads" -> new ThreadSearch(index, schedule, threads);
            case "forkjoin" -> new ForkJoinSearch(index, schedule, threads, threshold);
            default -> throw new IllegalArgumentException();
        };

        var queries = readQueries(data.resolve("queries.txt"), schedule);
        if (checkOnly) {
            for (int i = 0; i < queries.size(); i++) {
                var query = queries.get(i);

                long start = System.nanoTime();
                var result = searcher.search(query.from(), query.to(), query.day());
                long ms = (System.nanoTime() - start) / 1_000_000;

                System.out.printf("Q%d %s count=%d ms=%d%n", i + 1, query.text(), result.count(), ms);

                for (var route : result.top()) {
                    String flights = Arrays.stream(route.flightIds()).mapToObj(String::valueOf).collect(Collectors.joining("-"));

                    System.out.printf("  %d %d %s%n", route.price(), route.duration(), flights);
                }
            }

            return;
        }

        for (int pass = 0; pass < 3; pass++) {
            for (var query : queries) {
                searcher.search(query.from(), query.to(), query.day());
            }
        }

        var results = new SearchResult[queries.size()];
        var times = new long[queries.size()][9];

        for (int pass = 0; pass < 9; pass++) {
            for (int i = 0; i < queries.size(); i++) {
                var query = queries.get(i);

                long start = System.nanoTime();
                results[i] = searcher.search(query.from(), query.to(), query.day());
                times[i][pass] = System.nanoTime() - start;

                if (pass == 9 - 1) {
                    for (var worker : searcher.lastStats()) {
                        System.err.printf("Q%d worker=%s firstFlights=%d count=%d%n", i + 1, worker.worker(), worker.firstFlights(), worker.count());
                    }
                }
            }
        }

        for (int i = 0; i < queries.size(); i++) {
            Arrays.sort(times[i]);
            long medianMs = times[i][9 / 2] / 1_000_000;

            System.out.printf("Q%d %s count=%d ms=%d%n", i + 1, queries.get(i).text(), results[i].count(), medianMs);

            for (var route : results[i].top()) {
                String flights = Arrays.stream(route.flightIds()).mapToObj(String::valueOf).collect(Collectors.joining("-"));

                System.out.printf("  %d %d %s%n", route.price(), route.duration(), flights);
            }
        }
    }

    private static List<Query> readQueries(Path file, Schedule schedule) throws Exception {
        var queries = new java.util.ArrayList<Query>();

        for (String line : Files.readAllLines(file)) {
            String text = line.strip();
            String[] parts = text.split("\\s+");
            int from = schedule.airportId(parts[0]);
            int to = schedule.airportId(parts[1]);
            int day = Integer.parseInt(parts[2]);
            queries.add(new Query(text, from, to, day));
        }

        return queries;
    }
}