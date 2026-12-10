package simulation_object;
import java.util.Arrays;
import java.util.Comparator;
import java.util.function.ToDoubleFunction;

public class club implements Comparable<club>{
    public static final int SQUAD_SIZE = 25;
    private static final int STARTING_XI = 11;

    private nameGeneration generator = new nameGeneration();
    private player[] squadList = new player[SQUAD_SIZE];
    private int money = 100000;
    private String Name;
    private int point = 0;

    public club(){
        this(null);
    }

    public club(String name){
        this.Name = (name == null || name.isBlank()) ? generator.clubName() : name;
        for (int i = 0; i < squadList.length; i++) {
            squadList[i] = new player(generator.playerName(), 18 + (int) (Math.random() * 18));
        }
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
        return squadList.clone();
    }

    public int getMoney() {
        return money;
    }

    public void changePoint(int point){
        this.point+=point;
    }

    public int getPoint(){return this.point;}

    /** Mean attack rating of the best eleven attackers in the squad. */
    public double getAttackRating() {
        return topElevenAverage(player::getAttackRating);
    }

    /** Mean defence rating of the best eleven defenders in the squad. */
    public double getDefenceRating() {
        return topElevenAverage(player::getDefenceRating);
    }

    /** Mean overall rating of the whole squad. */
    public double getSquadRating() {
        return Arrays.stream(squadList).mapToDouble(player::getOverall).average().orElse(0);
    }

    private double topElevenAverage(ToDoubleFunction<player> rating) {
        return Arrays.stream(squadList)
                .sorted(Comparator.comparingDouble(rating).reversed())
                .limit(STARTING_XI)
                .mapToDouble(rating)
                .average()
                .orElse(0);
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
