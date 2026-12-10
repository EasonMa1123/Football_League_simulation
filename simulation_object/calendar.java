package simulation_object;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class calendar {
    public static final int DAYS_IN_YEAR = 365;

    private final List<match>[] matchesByDay;

    @SuppressWarnings("unchecked")
    public calendar() {
        matchesByDay = (List<match>[]) new List<?>[DAYS_IN_YEAR];
        for (int day = 0; day < DAYS_IN_YEAR; day++) {
            matchesByDay[day] = new ArrayList<>();
        }
    }

    public void addMatch(int day, match game) {
        validateDay(day);
        if (game == null) {
            throw new IllegalArgumentException("Match cannot be null");
        }
        matchesByDay[day].add(game);
    }

    public List<match> getMatches(int day) {
        validateDay(day);
        return Collections.unmodifiableList(new ArrayList<>(matchesByDay[day]));
    }

    private void validateDay(int day) {
        if (day < 0 || day >= DAYS_IN_YEAR) {
            throw new IndexOutOfBoundsException(
                    "Day must be between 0 and " + (DAYS_IN_YEAR - 1) + ": " + day);
        }
    }
}