import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import simulation_object.club;
import simulation_object.league_table;
import simulation_object.match;
import simulation_object.season;

class seasonTest {

    @Test
    void createsClubsWithUniqueNamesAndDistinctSquads() {
        club[] clubs = season.createClubs(20);
        Set<String> names = new HashSet<>();
        for (club team : clubs) {
            assertTrue(names.add(team.getName()), "duplicate club name: " + team.getName());
            Set<Object> players = new HashSet<>();
            for (Object squadPlayer : team.getSquad()) {
                assertTrue(players.add(squadPlayer), "squad contains the same player twice");
            }
            assertEquals(club.SQUAD_SIZE, team.getSquad().length);
        }
    }

    @Test
    void simulatesAFullSeasonConsistently() {
        season season = new season(20);

        assertEquals(38, season.getRoundCount());
        assertFalse(season.isFinished());
        assertNull(season.getChampion());

        season.simulateAll();

        assertTrue(season.isFinished());
        assertNotNull(season.getChampion());
        assertTrue(season.simulateNextRound().isEmpty());

        int totalPlayed = 0;
        int totalGoalsFor = 0;
        int totalGoalsAgainst = 0;
        int totalPoints = 0;
        for (league_table.Standing standing : season.getTable().getStandings()) {
            assertEquals(38, standing.getPlayed());
            assertEquals(standing.getPlayed(),
                    standing.getWon() + standing.getDrawn() + standing.getLost());
            totalPlayed += standing.getPlayed();
            totalGoalsFor += standing.getGoalsFor();
            totalGoalsAgainst += standing.getGoalsAgainst();
            totalPoints += standing.getPoints();
        }
        assertEquals(20 * 38, totalPlayed);
        assertEquals(totalGoalsFor, totalGoalsAgainst);

        // Every match awards 3 points, or 2 for a draw.
        int matches = 20 * 38 / 2;
        int draws = 0;
        int goals = 0;
        for (List<match> round : season.getRounds()) {
            for (match game : round) {
                assertTrue(game.isPlayed());
                match.Result result = game.getResult();
                assertEquals(result.homeGoals(), result.homeScorers().size());
                assertEquals(result.awayGoals(), result.awayScorers().size());
                if (result.homeGoals() == result.awayGoals()) {
                    draws++;
                }
                goals += result.homeGoals() + result.awayGoals();
            }
        }
        assertEquals(matches * 3 - draws, totalPoints);
        assertEquals(totalGoalsFor, goals);

        List<season.Scorer> topScorers = season.getTopScorers(10);
        assertFalse(topScorers.isEmpty());
        assertTrue(topScorers.get(0).goals() >= topScorers.get(topScorers.size() - 1).goals());
    }

    @Test
    void roundsMapToIncreasingCalendarDays() {
        season season = new season(4);
        int previousDay = -1;
        for (int round = 0; round < season.getRoundCount(); round++) {
            int day = season.getRoundDay(round);
            assertTrue(day >= previousDay);
            assertEquals(season.getRounds().get(round).size(),
                    season.getCalendar().getMatches(day).size());
            previousDay = day;
        }
    }
}
