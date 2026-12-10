package simulation_object;

public class player extends person{
    private final position naturalPosition;
    private attributes playerAttributes;

    player(String name,int age){
        this(name, age, position.CM);
    }

    player(String name,int age,position position){
        super(name,age);
        this.naturalPosition = position;
        this.playerAttributes = new attributes(position);
    }

    /** The player's natural position. */
    public position getPosition(){
        return naturalPosition;
    }

    public attributes getAttributes(){
        return playerAttributes;
    }

    /** Mean of all nine attributes, 0-99. */
    public double getOverall(){
        int[] all = playerAttributes.getAllAttribute();
        int sum = 0;
        for (int value : all) {
            sum += value;
        }
        return (double) sum / all.length;
    }

    /** Attacking rating: shooting, passing and vision. */
    public double getAttackRating(){
        return (playerAttributes.getAttribute("shooting")
                + playerAttributes.getAttribute("passing")
                + playerAttributes.getAttribute("vision")) / 3.0;
    }

    /** Defensive rating: tackling, physicality and jumping. */
    public double getDefenceRating(){
        return (playerAttributes.getAttribute("tackle")
                + playerAttributes.getAttribute("physical")
                + playerAttributes.getAttribute("jumping")) / 3.0;
    }

    /** Goalkeeping rating: aerial ability, strength, consistency and stamina. */
    public double getGoalkeepingRating(){
        return (playerAttributes.getAttribute("jumping")
                + playerAttributes.getAttribute("physical")
                + playerAttributes.getAttribute("consistency")
                + playerAttributes.getAttribute("stamina")) / 4.0;
    }

    /**
     * How well this player fits a formation slot: the attributes that
     * matter for that position, minus a penalty for playing out of
     * position — small within his group, larger on the wrong flank or
     * in another group, and severe in or out of goal.
     */
    public double getRatingAt(position slot){
        double base = switch (slot) {
            case GK -> getGoalkeepingRating();
            case LB, RB -> playerAttributes.getAttribute("pace") * 0.25
                    + playerAttributes.getAttribute("tackle") * 0.30
                    + playerAttributes.getAttribute("stamina") * 0.20
                    + playerAttributes.getAttribute("passing") * 0.25;
            case CB -> playerAttributes.getAttribute("tackle") * 0.35
                    + playerAttributes.getAttribute("physical") * 0.25
                    + playerAttributes.getAttribute("jumping") * 0.20
                    + playerAttributes.getAttribute("consistency") * 0.20;
            case CDM -> playerAttributes.getAttribute("tackle") * 0.30
                    + playerAttributes.getAttribute("passing") * 0.30
                    + playerAttributes.getAttribute("physical") * 0.20
                    + playerAttributes.getAttribute("vision") * 0.20;
            case CM -> playerAttributes.getAttribute("passing") * 0.30
                    + playerAttributes.getAttribute("vision") * 0.25
                    + playerAttributes.getAttribute("stamina") * 0.20
                    + playerAttributes.getAttribute("consistency") * 0.25;
            case CAM -> playerAttributes.getAttribute("vision") * 0.30
                    + playerAttributes.getAttribute("passing") * 0.30
                    + playerAttributes.getAttribute("shooting") * 0.20
                    + playerAttributes.getAttribute("pace") * 0.20;
            case LM, RM -> playerAttributes.getAttribute("pace") * 0.30
                    + playerAttributes.getAttribute("passing") * 0.25
                    + playerAttributes.getAttribute("stamina") * 0.25
                    + playerAttributes.getAttribute("vision") * 0.20;
            case LW, RW -> playerAttributes.getAttribute("pace") * 0.30
                    + playerAttributes.getAttribute("shooting") * 0.30
                    + playerAttributes.getAttribute("passing") * 0.20
                    + playerAttributes.getAttribute("vision") * 0.20;
            case ST -> playerAttributes.getAttribute("shooting") * 0.40
                    + playerAttributes.getAttribute("pace") * 0.20
                    + playerAttributes.getAttribute("physical") * 0.20
                    + playerAttributes.getAttribute("jumping") * 0.20;
        };
        double penalty;
        if (naturalPosition == slot) {
            penalty = 0;
        } else if (naturalPosition.getGroup() == position.group.GOALKEEPER
                || slot.getGroup() == position.group.GOALKEEPER) {
            penalty = 25;
        } else if (naturalPosition.getGroup() == slot.getGroup()) {
            penalty = naturalPosition.isOppositeFlank(slot) ? 5 : 3;
        } else {
            penalty = 12;
        }
        return Math.max(1, base - penalty);
    }

    /** Market value in pounds, ignoring this season's goals. */
    public long getMarketValue() {
        return getMarketValue(0);
    }

    /**
     * Market value in pounds. Value rises steeply with overall rating,
     * young players carry a potential premium, older players are
     * discounted, and goals scored this season add a bonus. Rounded to
     * the nearest £50k, with a £100k floor.
     */
    public long getMarketValue(int goalsThisSeason) {
        double overall = getOverall();
        double base = Math.pow(Math.max(0, overall - 35), 2.0) * 8_000;
        double ageMultiplier;
        int age = getAge();
        if (age <= 21) {
            ageMultiplier = 1.35;
        } else if (age <= 24) {
            ageMultiplier = 1.20;
        } else if (age <= 28) {
            ageMultiplier = 1.00;
        } else if (age <= 31) {
            ageMultiplier = 0.75;
        } else {
            ageMultiplier = 0.45;
        }
        double goalBonus = Math.max(0, goalsThisSeason) * 150_000.0;
        long value = Math.round(base * ageMultiplier + goalBonus);
        return Math.max(100_000, club.roundToNearestFiftyThousand(value));
    }
}
