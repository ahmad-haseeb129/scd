package hadithdb.pl;

import javafx.event.Event;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.text.Font;

public final class UiFonts
{
    private static final String[] CANDIDATES = {
        "Noto Naskh Arabic",
        "Segoe UI",
        "Tahoma",
        "Arial",
        "Times New Roman",
        "DejaVu Sans"
    };

    private static final String SAMPLE = "ابپتٹثجچحخدڈذرڑزژسشصضطظعغفقکگلمنںوہھءیے َُِّْ";

    /** Arabic source text (matn, isnad, Hadith of the Day, details, the editor). */
    public static final double ARABIC = 22;
    /** Urdu and other right-to-left reading text (translations, glossary meanings). */
    public static final double URDU = 20;
    /** English reading text such as an English translation. */
    public static final double BODY = 16;
    /** Right-to-left text inside table rows. */
    public static final double TABLE_RTL = 18;
    /** Ordinary interface text: labels, buttons, fields. Matches the stylesheet's root size. */
    public static final double UI = 14;

    private static String family;

    private UiFonts()
    {
    }

    public static Font arabicCapable(double size)
    {
        return Font.font(family(), size);
    }

    public static Font pickArabicFont()
    {
        return arabicCapable(TABLE_RTL);
    }

    public static void makeTabMoveFocus(TextArea area)
    {
        area.addEventFilter(KeyEvent.KEY_PRESSED, e ->
        {
            if (e.getCode() == KeyCode.TAB && !e.isControlDown())
            {
                e.consume();
                Event.fireEvent(area, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB,
                        e.isShiftDown(), true, false, false));
            }
        });
    }

    /** The installed family that draws Arabic and Urdu, or "System" when none is found. */
    static synchronized String family()
    {
        if (family == null)
        {
            family = "System";
            for (String name : CANDIDATES)
            {
                java.awt.Font font = new java.awt.Font(name, java.awt.Font.PLAIN, 14);
                boolean installed = font.getFamily().equalsIgnoreCase(name);
                if (installed && font.canDisplayUpTo(SAMPLE) == -1)
                {
                    family = name;
                    break;
                }
            }
        }
        return family;
    }
}
