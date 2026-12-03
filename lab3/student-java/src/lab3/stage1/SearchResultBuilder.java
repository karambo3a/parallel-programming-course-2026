package lab3.stage1;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

final class SearchResultBuilder {
    private long count;
    private final PriorityQueue<Route> top = new PriorityQueue<>(10, Route.BEST_FIRST.reversed());

    void add(Route route) {
        count++;
        offer(route);
    }

    void merge(SearchResult result) {
        count += result.count();

        for (var route : result.top()) {
            offer(route);
        }
    }

    SearchResult finish() {
        var routes = new ArrayList<>(top);
        routes.sort(Route.BEST_FIRST);

        return new SearchResult(count, List.copyOf(routes));
    }

    private void offer(Route route) {
        if (top.size() < 10) {
            top.offer(route);
        } else if (Route.BEST_FIRST.compare(route, top.peek()) < 0) {
            top.poll();
            top.offer(route);
        }
    }
}