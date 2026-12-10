package simulation_object;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class club implements Comparable<club>{
    public static final int SQUAD_SIZE = 25;
    /** A club never sells below this squad size in the transfer window. */
    public static final int MIN_SQUAD_SIZE = 20;
    /** A club never buys above this squad size in the transfer window. */
    public static final int MAX_SQUAD_SIZE = 30;

    /** Squad composition by position: a balanced 25-man squad. */
    private static final position[] SQUAD_POSITIONS = {
            position.GK, position.GK,
            position.LB, position.LB, position.CB, position.CB,
            position.CB, position.CB, position.RB, position.RB,
            position.CDM, position.CDM, position.CM, position.CM, position.CM,
            position.CAM, position.LM, position.RM,
            position.LW, position.LW, position.RW, position.RW,
            position.ST, position.ST, position.ST
    };

    private nameGeneration generator = new nameGeneration();
    private final List<player> squadList = new ArrayList<>();
    private final manager teamManager;
    private long transferBudget;
    private long initialTransferBudget;
    private long transferSpent = 0;
    private long transferReceived = 0;
    private String Name;
    private int point = 0;

    public club(){
        this(null);
    }

    public club(String name){
        this.Name = (name == null || name.isBlank()) ? generator.clubName() : name;
        for (position squadPosition : SQUAD_POSITIONS) {
            squadList.add(new player(generator.playerName(),
                    18 + (int) (Math.random() * 18), squadPosition));
        }
        this.teamManager = manager.random(generator);
        this.teamManager.reassess(squadList);
        this.transferBudget = startingBudget();
        this.initialTransferBudget = this.transferBudget;
    }

    /**
     * Mid-season transfer budget: stronger squads are richer, with some
     * randomness so equally rated clubs do not all spend the same.
     * Typical budgets land between about £8m and £30m.
     */
    private long startingBudget() {
        double ratingBonus = Math.max(0, getSquadRating() - 42) * 900_000;
        long randomBonus = (long) (Math.random() * 6_000_000);
        return roundToNearestFiftyThousand(6_000_000 + (long) ratingBonus + randomBonus);
    }

    static long roundToNearestFiftyThousand(long amount) {
        return Math.round(amount / 50_000.0) * 50_000;
    }

    public String getName() {
        return Name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Club name cannot be blank");
        }
        this.Name = name;
    }

    public player[] getSquad() {
        return squadList.toArray(new player[0]);
    }

    public int getSquadSize() {
        return squadList.size();
    }

    public boolean hasPlayer(player candidate) {
        return squadList.contains(candidate);
    }

    /** Adds a signed player. The squad may grow up to {@link #MAX_SQUAD_SIZE}. */
    public void addPlayer(player signing) {
        if (signing == null) {
            throw new IllegalArgumentException("Signing cannot be null");
        }
        if (squadList.contains(signing)) {
            throw new IllegalArgumentException(signing.getName() + " is already at " + Name);
        }
        if (squadList.size() >= MAX_SQUAD_SIZE) {
            throw new IllegalStateException(Name + " already has a full squad");
        }
        squadList.add(signing);
        teamManager.reassess(squadList);
    }

    /** Removes a sold player. Returns false if he was not in the squad. */
    public boolean removePlayer(player departing) {
        boolean removed = squadList.remove(departing);
        if (removed) {
            teamManager.reassess(squadList);
        }
        return removed;
    }

    /** The club's manager. */
    public manager getManager() {
        return teamManager;
    }

    /** The formation the manager is currently using. */
    public formation getFormation() {
        return teamManager.getFormation(squadList);
    }

    /** The starting XI the manager picks for the current formation. */
    public List<manager.selection> getStartingXI() {
        return teamManager.selectStartingXI(squadList);
    }

    /** True if the player is in the manager's current starting XI. */
    public boolean isStarter(player candidate) {
        return getStartingXI().stream()
                .anyMatch(selection -> selection.player() == candidate);
    }

    /** The weakest slot in the starting XI — where the manager wants a signing. */
    public manager.selection getWeakestSelection() {
        return getStartingXI().stream()
                .min(Comparator.comparingDouble(manager.selection::rating))
                .orElse(null);
    }

    /** Money left to spend in the transfer window. */
    public long getTransferBudget() {
        return transferBudget;
    }

    /** Budget the club started the season with, before any transfers. */
    public long getInitialTransferBudget() {
        return initialTransferBudget;
    }

    /**
     * How the club's finances have changed through transfers: fees
     * received minus fees paid. Positive means the club is better off
     * than it started; negative means it has spent down its budget.
     */
    public long getBudgetChange() {
        return transferBudget - initialTransferBudget;
    }

    /** Total fees paid for signings this season. */
    public long getTransferSpent() {
        return transferSpent;
    }

    /** Total fees received for sales this season. */
    public long getTransferReceived() {
        return transferReceived;
    }

    /** Spent minus received: positive means the club spent more than it earned. */
    public long getNetSpend() {
        return transferSpent - transferReceived;
    }

    public boolean canAfford(long fee) {
        return fee <= transferBudget;
    }

    /** Pays a transfer fee out of the budget. */
    public void spendOnTransfer(long fee) {
        if (fee < 0) {
            throw new IllegalArgumentException("Fee cannot be negative");
        }
        if (!canAfford(fee)) {
            throw new IllegalStateException(Name + " cannot afford " + transfer.formatMoney(fee));
        }
        transferBudget -= fee;
        transferSpent += fee;
    }

    /** Receives a transfer fee into the budget. */
    public void receiveTransferFee(long fee) {
        if (fee < 0) {
            throw new IllegalArgumentException("Fee cannot be negative");
        }
        transferBudget += fee;
        transferReceived += fee;
    }

    /** Kept for compatibility: the club's remaining transfer budget. */
    public long getMoney() {
        return transferBudget;
    }

    public void changePoint(int point){
        this.point+=point;
    }

    public int getPoint(){return this.point;}

    /**
     * Attack rating of the manager's starting XI in his formation:
     * forwards count most, midfielders less, defenders least, scaled
     * by the formation's and manager's attacking modifiers.
     */
    public double getAttackRating() {
        double weightedSum = 0;
        double weightTotal = 0;
        for (manager.selection selection : getStartingXI()) {
            double weight = switch (selection.position().getGroup()) {
                case ATTACK -> 1.0;
                case MIDFIELD -> 0.55;
                case DEFENCE -> 0.20;
                case GOALKEEPER -> 0.0;
            };
            weightedSum += selection.player().getAttackRating() * weight;
            weightTotal += weight;
        }
        double base = weightTotal == 0 ? 0 : weightedSum / weightTotal;
        return clampRating(base * getFormation().getAttackModifier()
                * teamManager.getAttackModifier());
    }

    /**
     * Defence rating of the manager's starting XI: goalkeeper and
     * defenders count most (the goalkeeper by his goalkeeping rating),
     * scaled by formation and manager modifiers.
     */
    public double getDefenceRating() {
        double weightedSum = 0;
        double weightTotal = 0;
        for (manager.selection selection : getStartingXI()) {
            double weight = switch (selection.position().getGroup()) {
                case GOALKEEPER, DEFENCE -> 1.0;
                case MIDFIELD -> 0.50;
                case ATTACK -> 0.15;
            };
            double rating = selection.position() == position.GK
                    ? selection.player().getGoalkeepingRating()
                    : selection.player().getDefenceRating();
            weightedSum += rating * weight;
            weightTotal += weight;
        }
        double base = weightTotal == 0 ? 0 : weightedSum / weightTotal;
        return clampRating(base * getFormation().getDefenceModifier()
                * teamManager.getDefenceModifier());
    }

    /** Mean fit rating of the starting XI in the current formation. */
    public double getFormationRating() {
        return teamManager.xiRating(getStartingXI());
    }

    private double clampRating(double rating) {
        return Math.max(1, Math.min(99, rating));
    }

    /** Mean overall rating of the whole squad. */
    public double getSquadRating() {
        return squadList.stream().mapToDouble(player::getOverall).average().orElse(0);
    }

    /** The highest-rated player in the squad, or null if the squad is empty. */
    public player getBestPlayer() {
        return squadList.stream()
                .max(Comparator.comparingDouble(player::getOverall))
                .orElse(null);
    }

    /** The lowest-rated player in the squad, or null if the squad is empty. */
    public player getWeakestPlayer() {
        return squadList.stream()
                .min(Comparator.comparingDouble(player::getOverall))
                .orElse(null);
    }

    @Override
    public int compareTo(club other) {
        return Name.compareToIgnoreCase(other.Name);
    }

    @Override
    public String toString() {
        return Name;
    }
}
