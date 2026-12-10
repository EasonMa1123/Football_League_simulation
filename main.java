import java.awt.GraphicsEnvironment;
import java.util.List;

import gui.LeagueGui;
import simulation_object.club;
import simulation_object.league_table;
import simulation_object.match;
import simulation_object.season;
import simulation_object.transfer;

public class main {
    public static void main(String[] args) {
        boolean consoleMode = GraphicsEnvironment.isHeadless();
        for (String arg : args) {
            if (arg.equals("--console")) {
                consoleMode = true;
            }
        }

        if (consoleMode) {
            runConsoleSeason();
        } else {
            LeagueGui.launch();
        }
    }

    /** Text mode: simulates a whole season and prints every result plus the final table. */
    private static void runConsoleSeason() {
        season season = new season(20);

        System.out.println("Football League Season");
        while (!season.isFinished()) {
            if (season.isTransferWindowDue()) {
                List<transfer> deals = season.runTransferWindow();
                System.out.printf("%nMid-Season Transfer Window (%d deals, %s spent)%n",
                        deals.size(), transfer.formatMoney(season.getTotalTransferSpend()));
                for (transfer deal : deals) {
                    System.out.println("TRANSFER " + deal);
                }
            }
            int roundIndex = season.getNextRoundIndex();
            List<match> played = season.simulateNextRound();
            System.out.printf("%nMatchweek %d (Day %d)%n",
                    roundIndex + 1, season.getRoundDay(roundIndex) + 1);
            for (match game : played) {
                match.Result result = game.getResult();
                System.out.printf("%s %d - %d %s%n",
                        game.getHomeClub().getName(),
                        result.homeGoals(),
                        result.awayGoals(),
                        game.getAwayClub().getName());
            }
        }

        System.out.printf("%nFinal League Table%n");
        System.out.printf("%-4s %-22s %-8s %3s %3s %3s %3s %4s %4s %4s %4s%n",
                "Pos", "Team", "Form.", "P", "W", "D", "L", "GF", "GA", "GD", "Pts");
        List<league_table.Standing> standings = season.getTable().getStandings();
        for (int i = 0; i < standings.size(); i++) {
            league_table.Standing standing = standings.get(i);
            System.out.printf("%-4d %-22s %-8s %3d %3d %3d %3d %4d %4d %4d %4d%n",
                    i + 1,
                    standing.getClub().getName(),
                    standing.getClub().getFormation().getDisplayName(),
                    standing.getPlayed(),
                    standing.getWon(),
                    standing.getDrawn(),
                    standing.getLost(),
                    standing.getGoalsFor(),
                    standing.getGoalsAgainst(),
                    standing.getGoalDifference(),
                    standing.getPoints());
        }

        club champion = season.getChampion();
        System.out.printf("%nChampions: %s (manager %s, %s)%n", champion.getName(),
                champion.getManager().getName(),
                champion.getFormation().getDisplayName());

        System.out.printf("%nClub Finances After Transfers%n");
        for (league_table.Standing standing : standings) {
            club team = standing.getClub();
            System.out.printf("%-22s budget %s (started %s, %s) — spent %s, received %s%n",
                    team.getName(),
                    transfer.formatMoney(team.getTransferBudget()),
                    transfer.formatMoney(team.getInitialTransferBudget()),
                    (team.getBudgetChange() > 0 ? "+" : "")
                            + transfer.formatMoney(team.getBudgetChange()),
                    transfer.formatMoney(team.getTransferSpent()),
                    transfer.formatMoney(team.getTransferReceived()));
        }

        System.out.printf("%nTop Scorers%n");
        for (season.Scorer scorer : season.getTopScorers(10)) {
            System.out.printf("%s (%s) - %d goals%n",
                    scorer.player().getName(), scorer.club().getName(), scorer.goals());
        }
    }
}
