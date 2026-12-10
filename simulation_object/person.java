package simulation_object;
abstract public class person{
    private String name;
    private int age;

    person(String name,int age){
        this.age = age;
        this.name = name;
    }

    public String getName(){
        return name;
    }

    public int getAge(){
        return age;
    }
}
