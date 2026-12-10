package simulation_object;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Runs one full league season: creates the clubs, generates the fixture
 * list, spreads the rounds across the 365-day calendar and simulates
 * matches round by round, keeping the league table and top scorers up
 * to date. Both the GUI and the console mode drive the simulation
 * through this class.
 */
public class season {

    /** One entry in the top-scorers list. */
    public record Scorer(player player, club club, int goals) {
    }

    private final club[] clubs;
    private final league league;
    private final calendar calendar;
    private final league_table table;
    private final List<List<match>> rounds;
    private final int[] roundDays;
    private final Map<player, Integer> goalsByPlayer = new HashMap<>();
    private final Map<player, club> clubByPlayer = new HashMap<>();
    private final List<transfer> transfers = new ArrayList<>();
    private final int transferWindowRound;
    private final Random transferRandom = new Random();

    private int nextRound = 0;
    private boolean transferWindowCompleted = false;

    public season(int teamCount) {
        this(createClubs(teamCount));
    }

    public season(club[] clubs) {
        if (clubs == null || clubs.length < 2) {
            throw new IllegalArgumentException("A season needs at least two clubs");
        }
        this.clubs = clubs.clone();
        this.league = new league(this.clubs);
        this.rounds = league.getFixture().getRounds();
        if (rounds.size() > simulation_object.calendar.DAYS_IN_YEAR) {
            throw new IllegalStateException("The league has more rounds than calendar days");
        }
        this.table = new league_table(this.clubs);
        this.calendar = new calendar();
        this.roundDays = new int[rounds.size()];
        for (int roundIndex = 0; roundIndex < rounds.size(); roundIndex++) {
            int day = rounds.size() <= 1
                    ? 0
                    : roundIndex * (calendar.DAYS_IN_YEAR - 1) / (rounds.size() - 1);
            roundDays[roundIndex] = day;
            for (match game : rounds.get(roundIndex)) {
                calendar.addMatch(day, game);
            }
        }
        for (club team : this.clubs) {
            for (player squadPlayer : team.getSquad()) {
                clubByPlayer.put(squadPlayer, team);
            }
        }
        this.transferWindowRound = rounds.size() / 2;
    }

    /** Creates clubs with unique names. */
    public static club[] createClubs(int teamCount) {
        if (teamCount < 2) {
            throw new IllegalArgumentException("A league needs at least two clubs");
        }
        club[] clubs = new club[teamCount];
        Set<String> usedNames = new HashSet<>();
        nameGeneration generator = new nameGeneration();
        for (int i = 0; i < teamCount; i++) {
            club candidate = new club();
            int attempts = 0;
            while (!usedNames.add(candidate.getName()) && attempts++ < 50) {
                candidate.setName(generator.clubName());
            }
            if (usedNames.contains(candidate.getName()) && attempts >= 50) {
                candidate.setName(candidate.getName() + " " + (i + 1));
                usedNames.add(candidate.getName());
            }
            clubs[i] = candidate;
        }
        return clubs;
    }

    public club[] getClubs() {
        return clubs.clone();
    }

    public league getLeague() {
        return league;
    }

    public calendar getCalendar() {
        return calendar;
    }

    public league_table getTable() {
        return table;
    }

    public List<List<match>> getRounds() {
        return rounds;
    }

    public int getRoundCount() {
        return rounds.size();
    }

    /** Index of the next round to play (0-based); equals round count when finished. */
    public int getNextRoundIndex() {
        return nextRound;
    }

    /** Calendar day (0-based) the given round is played on. */
    public int getRoundDay(int roundIndex) {
        return roundDays[roundIndex];
    }

    public boolean isFinished() {
        return nextRound >= rounds.size();
    }

    /** Round index (0-based) before which the mid-season window opens. */
    public int getTransferWindowRound() {
        return transferWindowRound;
    }

    /** True when half the season is played and the window has not run yet. */
    public boolean isTransferWindowDue() {
        return !transferWindowCompleted && nextRound == transferWindowRound && !isFinished();
    }

    public boolean isTransferWindowCompleted() {
        return transferWindowCompleted;
    }

    /** Every completed transfer this season, in the order deals were done. */
    public List<transfer> getTransfers() {
        return List.copyOf(transfers);
    }

    /** Total fees paid across all transfers this season. */
    public long getTotalTransferSpend() {
        return transfers.stream().mapToLong(transfer::fee).sum();
    }

    /** The most expensive transfer this season, or null if there were none. */
    public transfer getBiggestTransfer() {
        return transfers.stream()
                .max(Comparator.comparingLong(transfer::fee))
                .orElse(null);
    }

    /** The club a player currently belongs to. */
    public club getClubOf(player player) {
        return clubByPlayer.get(player);
    }

    /**
     * Runs the mid-season transfer window if it is due: clubs buy and
     * sell, fees move between budgets, and squads change before the
     * second half of the season. Returns the deals done, or an empty
     * list if the window is not due or has already run. Safe to call
     * more than once — the window only ever runs once.
     */
    public List<transfer> runTransferWindow() {
        if (!isTransferWindowDue()) {
            return List.of();
        }
        int day = roundDays[transferWindowRound];
        List<transfer> deals = transfer_window.run(clubs, table, goalsByPlayer,
                transferWindowRound, day, transferRandom);
        for (transfer deal : deals) {
            clubByPlayer.put(deal.player(), deal.toClub());
        }
        transfers.addAll(deals);
        transferWindowCompleted = true;
        return deals;
    }

    /**
     * Simulates the next round of matches and updates the table. The
     * mid-season transfer window runs automatically before the first
     * round of the second half. Returns the matches played, or an
     * empty list if the season is over.
     */
    public List<match> simulateNextRound() {
        if (isFinished()) {
            return List.of();
        }
        runTransferWindow();
        List<match> played = rounds.get(nextRound);
        for (match game : played) {
            match.Result result = game.simulate();
            table.applyResult(game);
            for (match.Goal goal : result.allGoals()) {
                goalsByPlayer.merge(goal.scorer(), 1, Integer::sum);
            }
        }
        nextRound++;
        return played;
    }

    /** Simulates every remaining round. */
    public void simulateAll() {
        while (!isFinished()) {
            simulateNextRound();
        }
    }

    /** The league champion, or null while the season is still running. */
    public club getChampion() {
        return isFinished() ? table.getLeader() : null;
    }

    /** Top scorers so far, most goals first (ties broken by name). */
    public List<Scorer> getTopScorers(int limit) {
        List<Scorer> scorers = new ArrayList<>();
        for (Map.Entry<player, Integer> entry : goalsByPlayer.entrySet()) {
            scorers.add(new Scorer(entry.getKey(), clubByPlayer.get(entry.getKey()), entry.getValue()));
        }
        scorers.sort(Comparator.comparingInt(Scorer::goals).reversed()
                .thenComparing(scorer -> scorer.player().getName(), String.CASE_INSENSITIVE_ORDER));
        return scorers.size() <= limit ? scorers : new ArrayList<>(scorers.subList(0, limit));
    }

    /** Goals scored by one player this season. */
    public int getGoals(player player) {
        return goalsByPlayer.getOrDefault(player, 0);
    }
}
