package simulation_object;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A club's manager. He has a preferred formation and a tactical style,
 * picks the formation that suits his squad (stubborn managers stick to
 * their favourite; flexible ones adapt), and selects the starting XI:
 * for every formation slot he chooses the available player who fits it
 * best. His coaching rating and style nudge the team's attack and
 * defence ratings.
 */
public class manager extends person {

    public enum style { ATTACKING, BALANCED, DEFENSIVE }

    /** One player picked for one formation slot, with his fit rating. */
    public record selection(player player, formation.slot slot, double rating) {
        public position position() {
            return slot.position();
        }
    }

    private final formation preferredFormation;
    private final style tacticalStyle;
    private final int coachingRating;
    private final int flexibility;
    private formation currentFormation;

    public manager(String name, int age, formation preferredFormation, style style,
                   int coachingRating, int flexibility) {
        super(name, age);
        this.preferredFormation = preferredFormation;
        this.tacticalStyle = style;
        this.coachingRating = coachingRating;
        this.flexibility = flexibility;
    }

    /** Creates a manager with randomised preferences and ability. */
    public static manager random(nameGeneration generator) {
        formation[] formations = formation.values();
        style[] styles = style.values();
        return new manager(
                generator.playerName(),
                35 + (int) (Math.random() * 31),
                formations[(int) (Math.random() * formations.length)],
                styles[(int) (Math.random() * styles.length)],
                40 + (int) (Math.random() * 51),
                20 + (int) (Math.random() * 71));
    }

    public formation getPreferredFormation() {
        return preferredFormation;
    }

    public style getStyle() {
        return tacticalStyle;
    }

    public int getCoachingRating() {
        return coachingRating;
    }

    public int getFlexibility() {
        return flexibility;
    }

    /** The formation currently in use; chosen on first use. */
    public formation getFormation(List<player> squad) {
        if (currentFormation == null) {
            reassess(squad);
        }
        return currentFormation;
    }

    /** Re-chooses the formation for the squad as it stands now. */
    public void reassess(List<player> squad) {
        currentFormation = chooseFormation(squad);
    }

    /**
     * Picks the formation whose best XI rates highest, with a bonus for
     * the manager's preferred formation (bigger the more stubborn he
     * is) and a small nudge from his style: attacking managers favour
     * extra forwards, defensive ones extra defenders.
     */
    public formation chooseFormation(List<player> squad) {
        formation best = preferredFormation;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (formation candidate : formation.values()) {
            double score = xiRating(selectStartingXI(squad, candidate));
            if (candidate == preferredFormation) {
                score += (100 - flexibility) * 0.06;
            }
            if (tacticalStyle == style.ATTACKING) {
                score += (candidate.countGroup(position.group.ATTACK) - 2) * 0.5;
            } else if (tacticalStyle == style.DEFENSIVE) {
                score += (candidate.countGroup(position.group.DEFENCE) - 4) * 0.5;
            }
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    /** The starting XI in the current formation. */
    public List<selection> selectStartingXI(List<player> squad) {
        return selectStartingXI(squad, getFormation(squad));
    }

    /**
     * Picks eleven players for a formation: slots with the fewest
     * natural candidates are filled first (goalkeeper before all), and
     * each slot takes the remaining player with the best fit rating.
     */
    public List<selection> selectStartingXI(List<player> squad, formation formation) {
        List<formation.slot> slots = new ArrayList<>(formation.getSlots());
        slots.sort(Comparator
                .comparingInt((formation.slot slot) ->
                        slot.position() == position.GK ? 0 : 1)
                .thenComparingLong(slot -> squad.stream()
                        .filter(p -> p.getPosition() == slot.position()).count()));

        List<player> available = new ArrayList<>(squad);
        List<selection> xi = new ArrayList<>();
        for (formation.slot slot : slots) {
            player best = null;
            double bestRating = Double.NEGATIVE_INFINITY;
            for (player candidate : available) {
                if (slot.position() == position.GK
                        && candidate.getPosition() != position.GK
                        && available.stream().anyMatch(p -> p.getPosition() == position.GK)) {
                    continue;
                }
                double rating = candidate.getRatingAt(slot.position());
                if (rating > bestRating) {
                    bestRating = rating;
                    best = candidate;
                }
            }
            if (best != null) {
                xi.add(new selection(best, slot, bestRating));
                available.remove(best);
            }
        }
        xi.sort(Comparator.comparingInt(selection -> selection.slot().y()));
        return xi;
    }

    /** Mean fit rating of a starting XI. */
    public double xiRating(List<selection> xi) {
        return xi.stream().mapToDouble(selection::rating).average().orElse(0);
    }

    /** Attack multiplier from style and coaching ability. */
    public double getAttackModifier() {
        double styleModifier = switch (tacticalStyle) {
            case ATTACKING -> 1.04;
            case DEFENSIVE -> 0.97;
            case BALANCED -> 1.00;
        };
        return styleModifier * coachingBoost();
    }

    /** Defence multiplier from style and coaching ability. */
    public double getDefenceModifier() {
        double styleModifier = switch (tacticalStyle) {
            case ATTACKING -> 0.97;
            case DEFENSIVE -> 1.04;
            case BALANCED -> 1.00;
        };
        return styleModifier * coachingBoost();
    }

    private double coachingBoost() {
        return 1 + (coachingRating - 55) * 0.0015;
    }
}
