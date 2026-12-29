package semweb.map;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ValuesTest {

    @Test
    void splitsOnMalformedLineBreaks() {
        List<String> items = Values.split("Liberty<r>Capitol<br<Curb>br>MCA<br />Country<pop rock");

        assertEquals(List.of("Liberty", "Capitol", "Curb", "MCA", "Country", "pop rock"), items);
    }

    @Test
    void removesInvisibleCharactersFootnotesAndQuotes() {
        assertEquals("Catherine Shepherd", Values.plain("Catherine Shepherd \u200B"));
        assertEquals("Windmill Lane", Values.plain("Windmill Lane[3]"));
        assertEquals("Up!", Values.mention("\"Up!\"").label());
        assertEquals("Little Miss Twain (album)",
                Values.mention("[[Little Miss Twain (album)}Little Miss Twain]]").target());
    }

    @Test
    void keepsBadlyWrittenDatesOutOfTheTypedValues() {
        assertEquals(Optional.of(new Values.Date("2002-10-07", false)), Values.date("7 October 2002"));
        assertEquals(Optional.of(new Values.Date("2002", true)), Values.date("2002"));
        assertEquals(Optional.empty(), Values.date("October 23, 20011"));
        assertEquals(Optional.empty(), Values.date("February 30, 2003"));
    }

    @Test
    void readsDurations() {
        assertEquals(List.of("PT3M33S", "PT4M2S"), Values.durations("3:33 (album), 4:02 (single)"));
        assertEquals(List.of("PT1H27M0S"), Values.durations("1:27:00"));
        assertEquals(List.of("PT90M"), Values.durations("90 minutes"));
    }
}
