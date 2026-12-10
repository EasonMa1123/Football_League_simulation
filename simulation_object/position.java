package simulation_object;

/**
 * A player's position on the pitch. Every position belongs to a group
 * (goalkeeper, defence, midfield or attack) and a flank, which the
 * manager uses to judge how well a player fits a formation slot:
 * natural position is best, a related position in the same group costs
 * a little, and playing out of group costs a lot.
 */
public enum position {
    GK(group.GOALKEEPER, flank.CENTRE, "Goalkeeper"),
    LB(group.DEFENCE, flank.LEFT, "Left Back"),
    CB(group.DEFENCE, flank.CENTRE, "Centre Back"),
    RB(group.DEFENCE, flank.RIGHT, "Right Back"),
    CDM(group.MIDFIELD, flank.CENTRE, "Defensive Midfield"),
    CM(group.MIDFIELD, flank.CENTRE, "Central Midfield"),
    CAM(group.MIDFIELD, flank.CENTRE, "Attacking Midfield"),
    LM(group.MIDFIELD, flank.LEFT, "Left Midfield"),
    RM(group.MIDFIELD, flank.RIGHT, "Right Midfield"),
    LW(group.ATTACK, flank.LEFT, "Left Wing"),
    RW(group.ATTACK, flank.RIGHT, "Right Wing"),
    ST(group.ATTACK, flank.CENTRE, "Striker");

    public enum group { GOALKEEPER, DEFENCE, MIDFIELD, ATTACK }

    public enum flank { LEFT, CENTRE, RIGHT }

    private final group positionGroup;
    private final flank positionFlank;
    private final String displayName;

    position(group positionGroup, flank positionFlank, String displayName) {
        this.positionGroup = positionGroup;
        this.positionFlank = positionFlank;
        this.displayName = displayName;
    }

    public group getGroup() {
        return positionGroup;
    }

    public flank getFlank() {
        return positionFlank;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** True when the two flanks are opposite sides of the pitch. */
    public boolean isOppositeFlank(position other) {
        return (positionFlank == flank.LEFT && other.positionFlank == flank.RIGHT)
                || (positionFlank == flank.RIGHT && other.positionFlank == flank.LEFT);
    }
}
