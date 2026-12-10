package simulation_object;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class league_table {

    private HashMap<club, Integer> table = new HashMap<club, Integer>();

    public league_table(club[] clubs) {
        for (club currentClub : clubs) {
            table.put(currentClub, 0);
        }
    }

    // Returns a new LinkedHashMap sorted by points (value) descending,
    // using a tie-breaker comparator if two clubs have equal points.
    public Map<club, Integer> getSortedByPointsDesc(Comparator<club> tieBreaker) {
        return table.entrySet()
            .stream()
            .sorted(
                Map.Entry.<club, Integer>comparingByValue(Comparator.reverseOrder())
                    .thenComparing(Map.Entry.comparingByKey(tieBreaker))
            )
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                Map.Entry::getValue,
                (existing, replacement) -> existing,
                LinkedHashMap::new
            ));
    }

    // Overload without an explicit tie-breaker (requires club to implement Comparable<club>)
    public Map<club, Integer> getSortedByPointsDesc() {
        List<Map.Entry<club, Integer>> entries = new ArrayList<>(table.entrySet());
        entries.sort(Map.Entry.<club, Integer>comparingByValue(Comparator.reverseOrder()));

        Map<club, Integer> sorted = new LinkedHashMap<>();
        for (Map.Entry<club, Integer> entry : entries) {
            sorted.put(entry.getKey(), entry.getValue());
        }
        return sorted;
    }

    // Optional: replace internal table order if you want iteration order updated
    public void sortTableByPointsDesc(Comparator<club> tieBreaker) {
        HashMap<club, Integer> updated = new HashMap<>();
        for (Map.Entry<club, Integer> entry : getSortedByPointsDesc(tieBreaker).entrySet()) {
            updated.put(entry.getKey(), entry.getValue());
        }
        this.table = updated;
    }
}