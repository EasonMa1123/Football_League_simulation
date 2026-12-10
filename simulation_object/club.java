package simulation_object;
import java.util.Arrays;

public class club implements Comparable<club>{
    private nameGeneration generator = new nameGeneration();
    private player[] squadList = new player[25];
    private int money = 100000;
    private String Name  = generator.clubName();
    private int point = 0;

    public club(){
        
        Arrays.fill(squadList,new player(generator.playerName(),18));


    }

    public String getName() {
        return Name;
    }

    public void changePoint(int point){
        this.point+=point;
    }

    public int getPoint(){return this.point;}

    @Override
    public int compareTo(club other) {
        return Name.compareToIgnoreCase(other.Name);
    }
}