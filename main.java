import java.util.List;

import simulation_object.calendar;
import simulation_object.club;
import simulation_object.league;
import simulation_object.match;

public class main {
    public static void main(String[] args) {
        int teamCount = 20;
        club[] clubs = new club[teamCount];
        for (int i = 0; i < teamCount; i++) {
            clubs[i] = new club();
        }
        league season = new league(clubs);
        List<List<match>> rounds = season.getFixture().getRounds();

        if (rounds.size() > calendar.DAYS_IN_YEAR) {
            throw new IllegalStateException("The league has more rounds than calendar days");
        }

        calendar seasonCalendar = new calendar();
        for (int roundIndex = 0; roundIndex < rounds.size(); roundIndex++) {
            int day = rounds.size() <= 1
                    ? 0
                    : roundIndex * (calendar.DAYS_IN_YEAR - 1) / (rounds.size() - 1);
            for (match game : rounds.get(roundIndex)) {
                seasonCalendar.addMatch(day, game);
            }
        }

        System.out.println("Football League Season");
        for (int day = 0; day < calendar.DAYS_IN_YEAR; day++) {
            List<match> matches = seasonCalendar.getMatches(day);
            if (matches.isEmpty()) {
                continue;
            }

            System.out.printf("%nDay %d%n", day + 1);
            for (match game : matches) {
                match.Result result = game.simulate();
                System.out.printf("%s %d - %d %s%n",
                        game.getHomeClub().getName(),
                        result.homeGoals(),
                        result.awayGoals(),
                        game.getAwayClub().getName());
            }
        }
    }
}
