package lab3.stage1;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lab3.Schedule;

public class FlightIndex {
    private final Schedule schedule;
    private final Map<Integer, List<Integer>> airportsFlights = new HashMap<>();
    private final Map<AirportPair, List<Integer>> pairFlights = new HashMap<>();

    private record AirportPair(int from, int to) {
    }

    public FlightIndex(Schedule schedule) {
        this.schedule = schedule;

        for (int flightId = 0; flightId < schedule.nFlights; flightId++) {
            int from = schedule.from(flightId);
            int to = schedule.to(flightId);

            airportsFlights
                    .computeIfAbsent(from, _ -> new ArrayList<>())
                    .add(flightId);

            pairFlights
                    .computeIfAbsent(
                            new AirportPair(from, to),
                            _ -> new ArrayList<>()
                    )
                    .add(flightId);
        }

        for (var flights : airportsFlights.values()) {
            flights.sort(Comparator.comparingInt(schedule::dep));
        }

        for (var flights : pairFlights.values()) {
            flights.sort(Comparator.comparingInt(schedule::dep));
        }
    }

    public List<Integer> findDepartures(int airportId, int earliest, int latest) {
        return findInRange(getFlights(airportId), earliest, latest);
    }

    public List<Integer> getFlights(int airportId) {
        return airportsFlights.getOrDefault(airportId, List.of());
    }

    public List<Integer> findDeparturesTo(int from, int to, int earliest, int latest) {
        var flights = pairFlights.getOrDefault(new AirportPair(from, to), List.of());

        return findInRange(flights, earliest, latest);
    }

    private List<Integer> findInRange(List<Integer> flights, int earliest, int latest) {
        if (earliest > latest) {
            return List.of();
        }

        int left = 0;
        int right = flights.size();

        while (left < right) {
            int mid = left + (right - left) / 2;

            if (schedule.dep(flights.get(mid)) < earliest) {
                left = mid + 1;
            } else {
                right = mid;
            }
        }

        int first = left;
        right = flights.size();
        while (left < right) {
            int mid = left + (right - left) / 2;

            if (schedule.dep(flights.get(mid)) <= latest) {
                left = mid + 1;
            } else {
                right = mid;
            }
        }

        return flights.subList(first, left);
    }


}