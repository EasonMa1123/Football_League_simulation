package simulation_object;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class match {
    private static final Random RANDOM = new Random();

    /** Expected goals for an average team against an average defence. */
    private static final double BASE_EXPECTED_GOALS = 1.35;
    private static final double HOME_ADVANTAGE = 1.18;
    private static final double MIN_EXPECTED_GOALS = 0.15;
    private static final double MAX_EXPECTED_GOALS = 4.5;

    private final club homeClub;
    private final club awayClub;
    private Result result;

    public match(club homeClub, club awayClub) {
        if (homeClub == null || awayClub == null) {
            throw new IllegalArgumentException("A match must have a home and away club");
        }
        if (homeClub == awayClub) {
            throw new IllegalArgumentException("A club cannot play against itself");
        }

        this.homeClub = homeClub;
        this.awayClub = awayClub;
    }

    public club getHomeClub() {
        return homeClub;
    }

    public club getAwayClub() {
        return awayClub;
    }

    public boolean isPlayed() {
        return result != null;
    }

    /** The stored result, or null if the match has not been simulated yet. */
    public Result getResult() {
        return result;
    }

    /**
     * Simulates the match from the two squads' ratings: each side's expected
     * goals scale with its attack rating against the opponent's defence
     * rating, with a home advantage for the home club. Goals are sampled
     * from a Poisson distribution and credited to squad players, weighted
     * by their shooting attribute. Calling this again re-simulates.
     */
    public Result simulate() {
        double homeExpected = expectedGoals(
                homeClub.getAttackRating(), awayClub.getDefenceRating(), true);
        double awayExpected = expectedGoals(
                awayClub.getAttackRating(), homeClub.getDefenceRating(), false);

        List<Goal> homeGoals = simulateGoals(homeClub, homeExpected);
        List<Goal> awayGoals = simulateGoals(awayClub, awayExpected);

        result = new Result(homeGoals.size(), awayGoals.size(),
                List.copyOf(homeGoals), List.copyOf(awayGoals));
        return result;
    }

    private double expectedGoals(double attack, double defence, boolean atHome) {
        double ratio = defence <= 0 ? 1.0 : attack / defence;
        double expected = BASE_EXPECTED_GOALS * ratio * (atHome ? HOME_ADVANTAGE : 1.0);
        return Math.max(MIN_EXPECTED_GOALS, Math.min(MAX_EXPECTED_GOALS, expected));
    }

    private List<Goal> simulateGoals(club team, double expectedGoals) {
        int goals = samplePoisson(expectedGoals);
        List<Goal> scored = new ArrayList<>();
        for (int i = 0; i < goals; i++) {
            scored.add(new Goal(pickScorer(team), 1 + RANDOM.nextInt(90)));
        }
        scored.sort(java.util.Comparator.comparingInt(Goal::minute));
        return scored;
    }

    /**
     * Picks a goalscorer from the manager's starting XI, weighted by
     * shooting and by position: strikers score most, goalkeepers
     * almost never.
     */
    private player pickScorer(club team) {
        List<manager.selection> xi = team.getStartingXI();
        double totalWeight = 0;
        double[] weights = new double[xi.size()];
        for (int i = 0; i < xi.size(); i++) {
            manager.selection selection = xi.get(i);
            double shooting = selection.player().getAttributes().getAttribute("shooting") + 1;
            weights[i] = shooting * shooting * positionScoringWeight(selection.position());
            totalWeight += weights[i];
        }
        double pick = RANDOM.nextDouble() * totalWeight;
        for (int i = 0; i < xi.size(); i++) {
            pick -= weights[i];
            if (pick <= 0) {
                return xi.get(i).player();
            }
        }
        return xi.get(xi.size() - 1).player();
    }

    private double positionScoringWeight(position position) {
        return switch (position) {
            case ST -> 3.0;
            case LW, RW -> 2.5;
            case CAM -> 2.0;
            case LM, RM -> 1.5;
            case CM -> 1.0;
            case CDM -> 0.6;
            case LB, CB, RB -> 0.3;
            case GK -> 0.02;
        };
    }

    private int samplePoisson(double lambda) {
        double limit = Math.exp(-lambda);
        double product = 1.0;
        int count = 0;
        do {
            count++;
            product *= RANDOM.nextDouble();
        } while (product > limit);
        return count - 1;
    }

    /** One goal: who scored it and in which minute. */
    public record Goal(player scorer, int minute) {
    }

    public record Result(int homeGoals, int awayGoals,
                         List<Goal> homeScorers, List<Goal> awayScorers) {

        public Result(int homeGoals, int awayGoals) {
            this(homeGoals, awayGoals, List.of(), List.of());
        }

        /** All goals in minute order, home goals marked with the home club. */
        public List<Goal> allGoals() {
            List<Goal> all = new ArrayList<>(homeScorers);
            all.addAll(awayScorers);
            all.sort(java.util.Comparator.comparingInt(Goal::minute));
            return Collections.unmodifiableList(all);
        }
    }
}
