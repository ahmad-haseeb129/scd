package hadithdb.bll;

/**
 * "Natural" comparison of two texts, used to order Hadith numbers and references (UC-10).
 *
 * Runs of digits are compared by their number, not letter by letter, so 2 comes before 10
 * and "Bukhari 2" before "Bukhari 10". Other characters are compared ignoring case.
 *
 *   1 < 2 < 10 < 1234a < 1234b
 *
 * Details that keep the order the same every time:
 * - Digit runs of any length work (they are compared as text, never converted to a number).
 * - Any Unicode digit counts, so Arabic-Indic digits order by value too.
 * - Digit runs precede non-digit characters, regardless of script.
 * - If everything else is equal, fewer leading zeros come first: "1" < "01" < "001".
 * - Null counts as an empty text.
 * - It is a pure function: it never changes its input.
 */
public final class NaturalOrder
{
    private NaturalOrder()
    {
    }

    public static int compare(String first, String second)
    {
        String a = first == null ? "" : first;
        String b = second == null ? "" : second;

        int i = 0;
        int j = 0;
        int leadingZerosTie = 0;
        while (i < a.length() && j < b.length())
        {
            int codeA = a.codePointAt(i);
            int codeB = b.codePointAt(j);

            boolean digitA = Character.isDigit(codeA);
            boolean digitB = Character.isDigit(codeB);
            if (digitA != digitB)
            {
                return digitA ? -1 : 1;
            }

            if (digitA && digitB)
            {
                int endA = digitRunEnd(a, i);
                int endB = digitRunEnd(b, j);
                String digitsA = asciiDigits(a, i, endA);
                String digitsB = asciiDigits(b, j, endB);

                int byValue = compareByValue(digitsA, digitsB);
                if (byValue != 0)
                {
                    return byValue;
                }
                if (leadingZerosTie == 0)
                {
                    leadingZerosTie = Integer.compare(digitsA.length(), digitsB.length());
                }
                i = endA;
                j = endB;
            }
            else
            {
                int lowerA = Character.toLowerCase(codeA);
                int lowerB = Character.toLowerCase(codeB);
                if (lowerA != lowerB)
                {
                    return Integer.compare(lowerA, lowerB);
                }
                i += Character.charCount(codeA);
                j += Character.charCount(codeB);
            }
        }

        if (i < a.length())
        {
            return 1;
        }
        if (j < b.length())
        {
            return -1;
        }
        return leadingZerosTie;
    }

    private static int digitRunEnd(String text, int start)
    {
        int end = start;
        while (end < text.length() && Character.isDigit(text.codePointAt(end)))
        {
            end += Character.charCount(text.codePointAt(end));
        }
        return end;
    }

    /** The digits of text[start, end) as ASCII 0-9, whatever script they were written in. */
    private static String asciiDigits(String text, int start, int end)
    {
        StringBuilder digits = new StringBuilder();
        for (int index = start; index < end; index += Character.charCount(text.codePointAt(index)))
        {
            digits.append((char) ('0' + Character.digit(text.codePointAt(index), 10)));
        }
        return digits.toString();
    }

    /** Compares two ASCII digit strings by number, ignoring leading zeros. */
    private static int compareByValue(String digitsA, String digitsB)
    {
        String a = withoutLeadingZeros(digitsA);
        String b = withoutLeadingZeros(digitsB);
        int byLength = Integer.compare(a.length(), b.length());
        return byLength != 0 ? byLength : a.compareTo(b);
    }

    private static String withoutLeadingZeros(String digits)
    {
        int start = 0;
        while (start < digits.length() && digits.charAt(start) == '0')
        {
            start++;
        }
        return digits.substring(start);
    }
}
