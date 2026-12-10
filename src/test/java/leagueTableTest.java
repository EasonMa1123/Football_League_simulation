import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import simulation_object.club;
import simulation_object.league_table;
import simulation_object.match;

class leagueTableTest {

    @Test
    void recordsWinsDrawsLossesAndPoints() {
        club home = new club("Home FC");
        club away = new club("Away FC");
        league_table table = new league_table(new club[]{home, away});

        match game = new match(home, away);
        match.Result result = game.simulate();
        table.applyResult(game);

        league_table.Standing homeStanding = table.getStanding(home);
        league_table.Standing awayStanding = table.getStanding(away);

        assertEquals(1, homeStanding.getPlayed());
        assertEquals(1, awayStanding.getPlayed());
        assertEquals(result.homeGoals(), homeStanding.getGoalsFor());
        assertEquals(result.awayGoals(), homeStanding.getGoalsAgainst());
        assertEquals(result.awayGoals(), awayStanding.getGoalsFor());
        assertEquals(result.homeGoals(), awayStanding.getGoalsAgainst());
        assertEquals(homeStanding.getGoalDifference(), -awayStanding.getGoalDifference());

        int totalPoints = homeStanding.getPoints() + awayStanding.getPoints();
        if (result.homeGoals() == result.awayGoals()) {
            assertEquals(2, totalPoints);
            assertEquals(1, homeStanding.getDrawn());
            assertEquals("D", homeStanding.getForm());
        } else {
            assertEquals(3, totalPoints);
            assertEquals(1, homeStanding.getWon() + awayStanding.getWon());
            assertEquals(1, homeStanding.getLost() + awayStanding.getLost());
        }
        assertEquals(homeStanding.getPoints(), home.getPoint());
        assertEquals(awayStanding.getPoints(), away.getPoint());
    }

    @Test
    void sortsByPointsThenGoalDifference() {
        club alpha = new club("Alpha");
        club bravo = new club("Bravo");
        club charlie = new club("Charlie");
        club delta = new club("Delta");
        league_table table = new league_table(new club[]{alpha, bravo, charlie, delta});

        play(table, alpha, bravo, 3, 0);   // Alpha: 3 pts, GD +3
        play(table, charlie, delta, 1, 0); // Charlie: 3 pts, GD +1

        List<league_table.Standing> standings = table.getStandings();
        assertEquals(alpha, standings.get(0).getClub());
        assertEquals(charlie, standings.get(1).getClub());
        assertEquals(delta, standings.get(2).getClub()); // 0 pts, GD -1
        assertEquals(bravo, standings.get(3).getClub()); // 0 pts, GD -3
        assertEquals(alpha, table.getLeader());
    }

    @Test
    void rejectsUnplayedMatches() {
        club home = new club("Home FC");
        club away = new club("Away FC");
        league_table table = new league_table(new club[]{home, away});

        assertThrows(IllegalStateException.class,
                () -> table.applyResult(new match(home, away)));
    }

    /** Applies a match with a forced scoreline, found by re-simulating (bounded). */
    private void play(league_table table, club home, club away, int homeGoals, int awayGoals) {
        match game = new match(home, away);
        for (int attempt = 0; attempt < 100_000; attempt++) {
            match.Result result = game.simulate();
            if (result.homeGoals() == homeGoals && result.awayGoals() == awayGoals) {
                table.applyResult(game);
                return;
            }
        }
        throw new IllegalStateException("Could not produce scoreline " + homeGoals + "-" + awayGoals);
    }
}
