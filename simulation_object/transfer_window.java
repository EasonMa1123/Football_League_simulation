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
 * The mid-season transfer window. Each manager looks at the weakest
 * slot in his starting XI — the position his formation most needs
 * upgraded — scouts players who fit that slot at other clubs, and pays
 * a negotiated fee: the player's market value adjusted by how
 * important he is to his current club, with starters and stars costing
 * a premium and fringe players going for a discount. Struggling clubs
 * move first, every club is limited to three signings and three sales,
 * and nobody sells below a minimum squad size. Fees move money
 * between budgets, so club finances change but the league's total
 * money is conserved. After each deal both managers reassess their
 * formations for their new squads.
 */
public class transfer_window {

    private static final int MAX_PASSES = 3;
    private static final int MAX_BUYS_PER_CLUB = 3;
    private static final int MAX_SALES_PER_CLUB = 3;

    private record Candidate(player player, club seller, long marketValue,
                             long requiredFee, double score) {
    }

    private transfer_window() {
    }

    /**
     * Runs the window and returns every completed deal. Squads and
     * budgets are updated in place.
     */
    public static List<transfer> run(club[] clubs, league_table table,
                                     Map<player, Integer> goalsByPlayer,
                                     int matchweek, int day, Random random) {
        List<transfer> deals = new ArrayList<>();
        Map<club, Integer> buys = new HashMap<>();
        Map<club, Integer> sales = new HashMap<>();
        Set<player> moved = new HashSet<>();
        int maxDeals = clubs.length * 3 / 2;

        List<club> buyerOrder = new ArrayList<>();
        List<league_table.Standing> standings = table.getStandings();
        for (int i = standings.size() - 1; i >= 0; i--) {
            buyerOrder.add(standings.get(i).getClub());
        }

        for (int pass = 0; pass < MAX_PASSES && deals.size() < maxDeals; pass++) {
            boolean relaxed = deals.isEmpty() && pass == MAX_PASSES - 1;
            for (club buyer : buyerOrder) {
                if (deals.size() >= maxDeals
                        || buys.getOrDefault(buyer, 0) >= MAX_BUYS_PER_CLUB
                        || buyer.getSquadSize() >= club.MAX_SQUAD_SIZE
                        || buyer.getTransferBudget() < 200_000) {
                    continue;
                }
                Candidate chosen = pickTarget(buyer, clubs, sales, moved,
                        goalsByPlayer, random, relaxed);
                if (chosen == null) {
                    continue;
                }
                long fee = club.roundToNearestFiftyThousand(
                        (long) (chosen.requiredFee() * (0.98 + random.nextDouble() * 0.14)));
                if (fee > buyer.getTransferBudget()) {
                    fee = club.roundToNearestFiftyThousand(buyer.getTransferBudget());
                }
                if (fee < chosen.requiredFee()) {
                    continue;
                }
                execute(chosen, buyer, fee, matchweek, day, goalsByPlayer, deals);
                buys.merge(buyer, 1, Integer::sum);
                sales.merge(chosen.seller(), 1, Integer::sum);
                moved.add(chosen.player());
            }
        }
        return deals;
    }

    private static void execute(Candidate chosen, club buyer, long fee, int matchweek,
                                int day, Map<player, Integer> goalsByPlayer,
                                List<transfer> deals) {
        player signing = chosen.player();
        club seller = chosen.seller();
        seller.removePlayer(signing);
        buyer.addPlayer(signing);
        buyer.spendOnTransfer(fee);
        seller.receiveTransferFee(fee);
        deals.add(new transfer(signing, seller, buyer, fee, chosen.marketValue(),
                matchweek, day, (int) Math.round(signing.getOverall()),
                signing.getAge(), goalsByPlayer.getOrDefault(signing, 0),
                signing.getPosition()));
    }

    /**
     * Finds a signing for the weakest slot in the buyer's starting XI:
     * the manager's formation decides which position is needed, and a
     * candidate must genuinely upgrade that slot to be considered.
     */
    private static Candidate pickTarget(club buyer, club[] clubs,
                                        Map<club, Integer> sales, Set<player> moved,
                                        Map<player, Integer> goalsByPlayer,
                                        Random random, boolean relaxed) {
        manager.selection weakestSlot = buyer.getWeakestSelection();
        if (weakestSlot == null) {
            return null;
        }
        position neededPosition = weakestSlot.position();
        double minimumUpgrade = relaxed ? 1.5 : 3.0;

        List<Candidate> candidates = new ArrayList<>();
        for (club seller : clubs) {
            if (seller == buyer
                    || sales.getOrDefault(seller, 0) >= MAX_SALES_PER_CLUB
                    || seller.getSquadSize() <= club.MIN_SQUAD_SIZE) {
                continue;
            }
            for (player candidate : seller.getSquad()) {
                if (moved.contains(candidate)) {
                    continue;
                }
                double upgrade = candidate.getRatingAt(neededPosition) - weakestSlot.rating();
                if (upgrade < minimumUpgrade) {
                    continue;
                }
                int goals = goalsByPlayer.getOrDefault(candidate, 0);
                long marketValue = candidate.getMarketValue(goals);
                long requiredFee = club.roundToNearestFiftyThousand(
                        (long) (marketValue * sellerThreshold(seller, candidate)));
                if (requiredFee > buyer.getTransferBudget()) {
                    continue;
                }
                double score = upgrade * 4
                        - requiredFee / 2_000_000.0
                        + (candidate.getPosition() == neededPosition ? 3 : 0)
                        + (candidate.getAge() <= 24 ? 4 : candidate.getAge() >= 32 ? -4 : 0)
                        + (neededPosition.getGroup() == position.group.ATTACK ? goals * 0.8 : 0)
                        + random.nextDouble() * 3;
                candidates.add(new Candidate(candidate, seller, marketValue, requiredFee, score));
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        candidates.sort(Comparator.comparingDouble(Candidate::score).reversed());
        int shortlist = Math.min(3, candidates.size());
        return candidates.get(random.nextInt(shortlist));
    }

    /**
     * How much of his market value a club demands for a player: fringe
     * players are let go cheaply, the star costs well over the odds.
     */
    private static double sellerThreshold(club seller, player candidate) {
        List<player> byOverall = new ArrayList<>(List.of(seller.getSquad()));
        byOverall.sort(Comparator.comparingDouble(player::getOverall).reversed());
        int rank = byOverall.indexOf(candidate);
        double threshold;
        if (rank == 0) {
            threshold = 1.50;
        } else if (rank < 3) {
            threshold = 1.30;
        } else if (rank < byOverall.size() / 4) {
            threshold = 1.15;
        } else if (rank >= byOverall.size() * 3 / 4) {
            threshold = 0.80;
        } else {
            threshold = 0.95;
        }
        if (seller.isStarter(candidate)) {
            threshold += 0.10;
        }
        return threshold;
    }
}
