package lab3.stage1;

import lab3.Schedule;

public class SequentialSearch extends Searcher {
    private final FlightIndex flightIndex;

    public SequentialSearch(FlightIndex flightIndex, Schedule schedule) {
        super(flightIndex, schedule);
        this.flightIndex = flightIndex;
    }

    public SearchResult search(int from, int to, int day) {
        var firstFlights = flightIndex.findDepartures(from, day * 1440, (day + 1) * 1440 - 1);
        return searchRange(from, to, firstFlights, 0, firstFlights.size());
    }
}