package simulation_object;

import java.util.List;

/**
 * A team formation: eleven slots, each with a position and pitch
 * coordinates (x across the pitch, y down it, with y=0 at the
 * attacking end and y=100 at the team's own goal). Formations also
 * carry small attack and defence modifiers — a 3-4-3 attacks better
 * and defends worse than a 5-3-2.
 */
public enum formation {
    FOUR_FOUR_TWO("4-4-2", 1.00, 1.00, List.of(
            slot(position.GK, 50, 92),
            slot(position.LB, 15, 75), slot(position.CB, 38, 78),
            slot(position.CB, 62, 78), slot(position.RB, 85, 75),
            slot(position.LM, 15, 50), slot(position.CM, 38, 55),
            slot(position.CM, 62, 55), slot(position.RM, 85, 50),
            slot(position.ST, 38, 18), slot(position.ST, 62, 18))),
    FOUR_THREE_THREE("4-3-3", 1.04, 0.98, List.of(
            slot(position.GK, 50, 92),
            slot(position.LB, 15, 75), slot(position.CB, 38, 78),
            slot(position.CB, 62, 78), slot(position.RB, 85, 75),
            slot(position.CM, 30, 55), slot(position.CDM, 50, 62),
            slot(position.CM, 70, 55),
            slot(position.LW, 15, 22), slot(position.ST, 50, 15),
            slot(position.RW, 85, 22))),
    FOUR_TWO_THREE_ONE("4-2-3-1", 1.02, 1.01, List.of(
            slot(position.GK, 50, 92),
            slot(position.LB, 15, 75), slot(position.CB, 38, 78),
            slot(position.CB, 62, 78), slot(position.RB, 85, 75),
            slot(position.CDM, 38, 60), slot(position.CDM, 62, 60),
            slot(position.LM, 15, 40), slot(position.CAM, 50, 38),
            slot(position.RM, 85, 40),
            slot(position.ST, 50, 15))),
    THREE_FIVE_TWO("3-5-2", 1.01, 1.02, List.of(
            slot(position.GK, 50, 92),
            slot(position.CB, 25, 77), slot(position.CB, 50, 79),
            slot(position.CB, 75, 77),
            slot(position.LM, 10, 52), slot(position.CDM, 35, 60),
            slot(position.CM, 50, 50), slot(position.CM, 65, 60),
            slot(position.RM, 90, 52),
            slot(position.ST, 38, 18), slot(position.ST, 62, 18))),
    THREE_FOUR_THREE("3-4-3", 1.05, 0.97, List.of(
            slot(position.GK, 50, 92),
            slot(position.CB, 25, 77), slot(position.CB, 50, 79),
            slot(position.CB, 75, 77),
            slot(position.LM, 12, 50), slot(position.CM, 38, 55),
            slot(position.CM, 62, 55), slot(position.RM, 88, 50),
            slot(position.LW, 15, 20), slot(position.ST, 50, 14),
            slot(position.RW, 85, 20))),
    FIVE_THREE_TWO("5-3-2", 0.97, 1.04, List.of(
            slot(position.GK, 50, 92),
            slot(position.LB, 10, 72), slot(position.CB, 30, 77),
            slot(position.CB, 50, 79), slot(position.CB, 70, 77),
            slot(position.RB, 90, 72),
            slot(position.CM, 30, 52), slot(position.CDM, 50, 60),
            slot(position.CM, 70, 52),
            slot(position.ST, 38, 18), slot(position.ST, 62, 18)));

    /** One place in the formation: a position and where it sits on the pitch. */
    public record slot(position position, int x, int y) {
    }

    private final String displayName;
    private final double attackModifier;
    private final double defenceModifier;
    private final List<slot> slots;

    formation(String displayName, double attackModifier, double defenceModifier,
              List<slot> slots) {
        this.displayName = displayName;
        this.attackModifier = attackModifier;
        this.defenceModifier = defenceModifier;
        this.slots = slots;
    }

    private static slot slot(position position, int x, int y) {
        return new slot(position, x, y);
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<slot> getSlots() {
        return slots;
    }

    public double getAttackModifier() {
        return attackModifier;
    }

    public double getDefenceModifier() {
        return defenceModifier;
    }

    /** How many slots belong to the given position group. */
    public long countGroup(position.group group) {
        return slots.stream().filter(s -> s.position().getGroup() == group).count();
    }
}
