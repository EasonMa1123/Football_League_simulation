package simulation_object;
public class nameGeneration{
    private String[] first_name = {"Ben","Josh","John","William","Alex","Clayton","Denis",
            "Marco","Liam","Noah","Oliver","Ethan","Lucas","Mason","Leo","Felix","Hugo","Oscar","Ryan","Adam"};
    private String[] last_name = {"White","Velon","Ame","Jacob","Wolfson",
            "Smith","Brown","Taylor","Wilson","Davies","Evans","Thomas","Roberts","Walker","Wright","Thompson","Hughes","Edwards","Green","Hall"};
    private String[] club_first_name = {"Wolf","Lion","Queen","King","Spur","Knight","Golden","Laker",
            "Harbour","Castle","North","South","East","West","Royal","Iron","Stone","River","Hill","Bridge"};
    private String[] club_last_name = {"Ranger","United","FC","City","Rovers","Wanderers","Athletic","Town"};

    public String playerName(){
        return first_name[(int)(first_name.length*Math.random())]+" "+last_name[(int)(last_name.length*Math.random())];
    }

    public String clubName(){
        return club_first_name[(int)(club_first_name.length*Math.random())]+" "+club_last_name[(int)(club_last_name.length*Math.random())];
    }
}
