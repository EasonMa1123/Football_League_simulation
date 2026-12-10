package simulation_object;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Full league standings: played, won, drawn, lost, goals for/against,
 * goal difference, points and recent form for every club. Feed it match
 * results with {@link #applyResult(match)} and read the sorted table with
 * {@link #getStandings()}.
 */
public class league_table {

    /** One club's row in the table. */
    public static class Standing {
        private final club club;
        private int played;
        private int won;
        private int drawn;
        private int lost;
        private int goalsFor;
        private int goalsAgainst;
        private final List<Character> form = new ArrayList<>();

        private Standing(club club) {
            this.club = club;
        }

        public club getClub() { return club; }
        public int getPlayed() { return played; }
        public int getWon() { return won; }
        public int getDrawn() { return drawn; }
        public int getLost() { return lost; }
        public int getGoalsFor() { return goalsFor; }
        public int getGoalsAgainst() { return goalsAgainst; }
        public int getGoalDifference() { return goalsFor - goalsAgainst; }
        public int getPoints() { return won * 3 + drawn; }

        /** Last five results, oldest first, as W/D/L characters. */
        public String getForm() {
            int from = Math.max(0, form.size() - 5);
            StringBuilder builder = new StringBuilder();
            for (int i = from; i < form.size(); i++) {
                builder.append(form.get(i));
            }
            return builder.toString();
        }

        private void record(int scored, int conceded) {
            played++;
            goalsFor += scored;
            goalsAgainst += conceded;
            if (scored > conceded) {
                won++;
                form.add('W');
            } else if (scored == conceded) {
                drawn++;
                form.add('D');
            } else {
                lost++;
                form.add('L');
            }
        }
    }

    /** Points, then goal difference, then goals scored, then name. */
    public static final Comparator<Standing> ORDER =
            Comparator.comparingInt(Standing::getPoints).reversed()
                    .thenComparing(Comparator.comparingInt(Standing::getGoalDifference).reversed())
                    .thenComparing(Comparator.comparingInt(Standing::getGoalsFor).reversed())
                    .thenComparing(standing -> standing.getClub().getName(),
                            String.CASE_INSENSITIVE_ORDER);

    private final Map<club, Standing> standings = new HashMap<>();

    public league_table(club[] clubs) {
        for (club currentClub : clubs) {
            standings.put(currentClub, new Standing(currentClub));
        }
    }

    /** Records a played match in the table. */
    public void applyResult(match game) {
        match.Result result = game.getResult();
        if (result == null) {
            throw new IllegalStateException("Cannot apply a match that has not been played");
        }
        Standing home = standings.get(game.getHomeClub());
        Standing away = standings.get(game.getAwayClub());
        if (home == null || away == null) {
            throw new IllegalArgumentException("Match involves a club that is not in this table");
        }
        home.record(result.homeGoals(), result.awayGoals());
        away.record(result.awayGoals(), result.homeGoals());
        game.getHomeClub().changePoint(pointsFor(result.homeGoals(), result.awayGoals()));
        game.getAwayClub().changePoint(pointsFor(result.awayGoals(), result.homeGoals()));
    }

    private int pointsFor(int scored, int conceded) {
        if (scored > conceded) {
            return 3;
        }
        return scored == conceded ? 1 : 0;
    }

    /** The table in league order. */
    public List<Standing> getStandings() {
        List<Standing> sorted = new ArrayList<>(standings.values());
        sorted.sort(ORDER);
        return sorted;
    }

    public Standing getStanding(club club) {
        return standings.get(club);
    }

    /** The club currently top of the table, or null if there are no clubs. */
    public club getLeader() {
        List<Standing> sorted = getStandings();
        return sorted.isEmpty() ? null : sorted.get(0).getClub();
    }

    // ---- Compatibility with the original points-only API ----

    public Map<club, Integer> getSortedByPointsDesc(Comparator<club> tieBreaker) {
        Map<club, Integer> sorted = new LinkedHashMap<>();
        for (Standing standing : getStandings()) {
            sorted.put(standing.getClub(), standing.getPoints());
        }
        return sorted;
    }

    public Map<club, Integer> getSortedByPointsDesc() {
        return getSortedByPointsDesc(Comparator.naturalOrder());
    }

    public void sortTableByPointsDesc(Comparator<club> tieBreaker) {
        // Standings are always returned sorted; nothing to reorder internally.
    }
}
