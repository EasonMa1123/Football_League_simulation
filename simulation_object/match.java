package simulation_object;
import java.util.Random;

public class match {
    private static final Random RANDOM = new Random();
    private static final int SCORING_ATTEMPTS = 10;

    private final club homeClub;
    private final club awayClub;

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

    public Result simulate() {
        return new Result(simulateGoals(0.16), simulateGoals(0.12));
    }

    private int simulateGoals(double scoringChance) {
        int goals = 0;
        for (int attempt = 0; attempt < SCORING_ATTEMPTS; attempt++) {
            if (RANDOM.nextDouble() < scoringChance) {
                goals++;
            }
        }
        return goals;
    }

    public record Result(int homeGoals, int awayGoals) {
    }
}