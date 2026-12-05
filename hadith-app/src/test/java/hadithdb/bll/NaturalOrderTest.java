package hadithdb.bll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class NaturalOrderTest {

    // ---------- numbers are compared by value ----------

    @Test
    void compare_twoBeforeTen_notTenBeforeTwo() {
        assertTrue(NaturalOrder.compare("2", "10") < 0);
        assertTrue(NaturalOrder.compare("10", "2") > 0);
    }

    @Test
    void compare_hadithNumbersWithLetters_followTheNumberThenTheLetter() {
        assertTrue(NaturalOrder.compare("10", "1234a") < 0);
        assertTrue(NaturalOrder.compare("1234a", "1234b") < 0);
        assertTrue(NaturalOrder.compare("1", "1a") < 0);
    }

    @Test
    void sorting_aShuffledList_givesTheNaturalSequence() {
        List<String> expected = Arrays.asList("1", "2", "10", "100", "1234a", "1234b", "1235");
        List<String> shuffled = new ArrayList<>(expected);
        Collections.shuffle(shuffled, new Random(7));

        shuffled.sort(NaturalOrder::compare);

        assertEquals(expected, shuffled);
    }

    @Test
    void compare_referencesWithWordsAndNumbers_orderTheNumbersByValue() {
        assertTrue(NaturalOrder.compare("Bukhari 2", "Bukhari 10") < 0);
        assertTrue(NaturalOrder.compare("Bukhari 100", "Muslim 5") < 0);
        assertTrue(NaturalOrder.compare("Muslim 5", "Bukhari 100") > 0);
    }

    @Test
    void compare_digitRunsLongerThanAnyNumberType_stillWork() {
        String shorter = "99999999999999999999999";
        String longer = "100000000000000000000000";

        assertTrue(NaturalOrder.compare(shorter, longer) < 0);
        assertTrue(NaturalOrder.compare(longer, shorter) > 0);
    }

    @Test
    void compare_arabicIndicDigits_areComparedByValue() {
        String two = "\u0662";
        String ten = "\u0661\u0660";

        assertTrue(NaturalOrder.compare(two, ten) < 0);
        assertEquals(0, NaturalOrder.compare("\u0662", "2"));
    }

    @Test
    void compare_mixedScriptDigitsUseTheSameOrderAgainstNonDigits() {
        assertEquals(0, NaturalOrder.compare("2", "\u0662"));
        assertTrue(NaturalOrder.compare("2", "a") < 0);
        assertTrue(NaturalOrder.compare("\u0662", "a") < 0);
        assertTrue(NaturalOrder.compare("\u06F2", "a") < 0);
    }

    @Test
    void compare_mixedScriptOrderIsTransitive() {
        String[] values = {"", "2", "\u0662", "\u06F2", "10", "a", "!", "01", "1a", "\u0661a", "\uD835\uDFD0"};
        for (String a : values) {
            for (String b : values) {
                for (String c : values) {
                    if (NaturalOrder.compare(a, b) <= 0 && NaturalOrder.compare(b, c) <= 0) {
                        assertTrue(NaturalOrder.compare(a, c) <= 0);
                    }
                }
            }
        }
    }

    // ---------- letters and other characters ----------

    @Test
    void compare_ignoresCase() {
        assertEquals(0, NaturalOrder.compare("a1", "A1"));
        assertTrue(NaturalOrder.compare("abc", "ABD") < 0);
    }

    @Test
    void compare_aTextBeforeItsLongerForm() {
        assertTrue(NaturalOrder.compare("ab", "abc") < 0);
        assertTrue(NaturalOrder.compare("abc", "ab") > 0);
    }

    @Test
    void compare_digitsComeBeforeLetters() {
        assertTrue(NaturalOrder.compare("1", "a") < 0);
        assertTrue(NaturalOrder.compare("a", "1") > 0);
    }

    @Test
    void compare_identicalTexts_areEqual() {
        assertEquals(0, NaturalOrder.compare("abc 12", "abc 12"));
        assertEquals(0, NaturalOrder.compare("", ""));
    }

    // ---------- leading zeros ----------

    @Test
    void compare_leadingZeros_doNotChangeTheValueOrder() {
        assertTrue(NaturalOrder.compare("08", "7") > 0);
        assertTrue(NaturalOrder.compare("007", "8") < 0);
    }

    @Test
    void compare_sameValueWithLeadingZeros_fewerZerosComeFirst() {
        assertTrue(NaturalOrder.compare("1", "01") < 0);
        assertTrue(NaturalOrder.compare("01", "001") < 0);
        assertTrue(NaturalOrder.compare("007", "7") > 0);
        assertTrue(NaturalOrder.compare("a1", "a01") < 0);
    }

    @Test
    void compare_aLaterDifferenceBeatsTheLeadingZeroTie() {
        assertTrue(NaturalOrder.compare("01a", "1b") < 0);
        assertTrue(NaturalOrder.compare("01b", "1a") > 0);
    }

    // ---------- null and empty ----------

    @Test
    void compare_nullIsTreatedAsEmpty() {
        assertEquals(0, NaturalOrder.compare(null, ""));
        assertEquals(0, NaturalOrder.compare(null, null));
        assertTrue(NaturalOrder.compare(null, "a") < 0);
        assertTrue(NaturalOrder.compare("a", null) > 0);
        assertTrue(NaturalOrder.compare("", "1") < 0);
    }

    // ---------- a consistent order ----------

    @Test
    void compare_isAntiSymmetric() {
        String[] samples = {"", "1", "01", "2", "10", "1234a", "1234B", "a", "A1", "a01", "Bukhari 2", "Bukhari 10", "\u0662"};
        for (String first : samples) {
            for (String second : samples) {
                assertEquals(Integer.signum(NaturalOrder.compare(first, second)),
                        -Integer.signum(NaturalOrder.compare(second, first)),
                        "'" + first + "' vs '" + second + "'");
            }
        }
    }

    @Test
    void compare_isTransitive_onASample() {
        List<String> sample = Arrays.asList("1", "01", "001", "2", "02", "10", "1a", "01a", "a1", "A01");
        List<String> sorted = new ArrayList<>(sample);
        sorted.sort(NaturalOrder::compare);

        for (int i = 0; i < sorted.size(); i++) {
            for (int j = i + 1; j < sorted.size(); j++) {
                assertTrue(NaturalOrder.compare(sorted.get(i), sorted.get(j)) <= 0,
                        sorted.get(i) + " should not come after " + sorted.get(j));
            }
        }
    }
}
