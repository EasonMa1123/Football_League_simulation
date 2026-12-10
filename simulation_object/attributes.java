package simulation_object;

public class attributes{
    private int pace;
    private int shooting;
    private int passing;
    private int vision;
    private int tackle;
    private int physical;
    private int stamina;
    private int jumping;
    private int consistency;


    attributes(){
        this(null);
    }

    /**
     * Generates attributes biased towards a position: a striker shoots
     * better than he tackles, a centre back the other way round, and a
     * goalkeeper is strong in the air but poor at shooting.
     */
    attributes(position position){
        this.pace = biased(position, "pace");
        this.shooting = biased(position, "shooting");
        this.passing = biased(position, "passing");
        this.vision = biased(position, "vision");
        this.tackle = biased(position, "tackle");
        this.physical = biased(position, "physical");
        this.stamina = biased(position, "stamina");
        this.jumping = biased(position, "jumping");
        this.consistency = biased(position, "consistency");
    }

    private int biased(position position, String attribute){
        int value = 25 + (int)(Math.random() * 55) + bias(position, attribute);
        return Math.max(5, Math.min(99, value));
    }

    private int bias(position position, String attribute){
        if (position == null) {
            return 0;
        }
        return switch (position) {
            case GK -> switch (attribute) {
                case "jumping" -> 18;
                case "consistency" -> 15;
                case "physical" -> 12;
                case "tackle", "stamina" -> 5;
                case "passing", "vision" -> -5;
                case "pace" -> -10;
                case "shooting" -> -25;
                default -> 0;
            };
            case LB, RB -> switch (attribute) {
                case "pace", "tackle" -> 15;
                case "stamina" -> 12;
                case "passing" -> 8;
                case "shooting" -> -8;
                default -> 0;
            };
            case CB -> switch (attribute) {
                case "tackle" -> 18;
                case "physical" -> 15;
                case "jumping" -> 12;
                case "consistency" -> 8;
                case "pace" -> -5;
                case "shooting" -> -12;
                default -> 0;
            };
            case CDM -> switch (attribute) {
                case "tackle" -> 15;
                case "passing" -> 12;
                case "physical" -> 10;
                case "vision" -> 8;
                case "shooting" -> -5;
                default -> 0;
            };
            case CM -> switch (attribute) {
                case "passing" -> 15;
                case "vision" -> 12;
                case "stamina" -> 10;
                case "consistency" -> 8;
                default -> 0;
            };
            case CAM -> switch (attribute) {
                case "vision", "passing" -> 15;
                case "shooting" -> 10;
                case "pace" -> 8;
                case "tackle" -> -10;
                default -> 0;
            };
            case LM, RM -> switch (attribute) {
                case "pace" -> 15;
                case "passing", "stamina" -> 12;
                case "vision" -> 8;
                case "tackle" -> -5;
                default -> 0;
            };
            case LW, RW -> switch (attribute) {
                case "pace" -> 18;
                case "shooting" -> 12;
                case "passing" -> 10;
                case "vision" -> 8;
                case "tackle" -> -12;
                default -> 0;
            };
            case ST -> switch (attribute) {
                case "shooting" -> 18;
                case "pace" -> 12;
                case "physical", "jumping" -> 8;
                case "passing" -> -5;
                case "tackle" -> -12;
                default -> 0;
            };
        };
    }

    public int[] getAllAttribute(){
        return new int[] {this.pace,
        this.shooting,
        this.passing,
        this.vision,
        this.tackle,
        this.physical,
        this.stamina,
        this.jumping,
        this.consistency};
    }

    public int getAttribute(String attribute){
        return switch (attribute) {
            case "pace" -> this.pace;
            case "shooting" -> this.shooting;
            case "passing" -> this.passing;
            case "vision" -> this.vision;
            case "tackle" -> this.tackle;
            case "physical" -> this.physical;
            case "stamina" -> this.stamina;
            case "jumping" -> this.jumping;
            case "consistency" -> this.consistency;
            default -> throw new IllegalArgumentException("Unknown attribute: " + attribute);
        };
    }
}
