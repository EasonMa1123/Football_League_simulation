package simulation_object;

public class player extends person{
    private attributes playerAttributes = new attributes();

    player(String name,int age){
        super(name,age);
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
}
