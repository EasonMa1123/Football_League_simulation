import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import simulation_object.calendar;
import simulation_object.club;
import simulation_object.match;

class calendarTest {
    @Test
    void storesMultipleMatchesOnEachDayOfThe365DayCalendar() {
        calendar calendar = new calendar();
        club home = new club();
        club away = new club();
        match firstMatch = new match(home, away);
        match secondMatch = new match(away, home);

        assertEquals(365, calendar.DAYS_IN_YEAR);
        for (int day = 0; day < calendar.DAYS_IN_YEAR; day++) {
            assertEquals(List.of(), calendar.getMatches(day));
        }

        calendar.addMatch(0, firstMatch);
        calendar.addMatch(0, secondMatch);
        calendar.addMatch(364, firstMatch);

        assertEquals(List.of(firstMatch, secondMatch), calendar.getMatches(0));
        assertEquals(List.of(firstMatch), calendar.getMatches(364));
    }

    @Test
    void rejectsInvalidDaysAndNullMatches() {
        calendar calendar = new calendar();

        assertThrows(IndexOutOfBoundsException.class, () -> calendar.getMatches(-1));
        assertThrows(IndexOutOfBoundsException.class,
                () -> calendar.addMatch(365, new match(new club(), new club())));
        assertThrows(IllegalArgumentException.class, () -> calendar.addMatch(0, null));
    }
}
