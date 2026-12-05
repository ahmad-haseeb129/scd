package hadithdb.pl;

/**
 * English / Urdu texts of the presentation layer, in one place.
 * Every label is written "English / اردو" so both groups of users can read it.
 * Sources are compiled as UTF-8, so Urdu is written as plain text.
 */
final class Messages
{
    // ---------- application shell ----------
    static final String APP_TITLE = "Hadith Database / حدیث ڈیٹا بیس";
    static final String READER_WINDOW_TITLE = "Hadith Database — Reader / قاری";
    static final String ADMIN_MODE = "Admin\nمنتظم";
    static final String READER_MODE = "Reader\nقاری";
    static final String MODE = "Mode / موڈ";
    static final String NAV_COLLECTIONS = "Collections / مجموعے";
    static final String NAV_NARRATORS = "Narrators / راوی";
    static final String NAV_TOPICS = "Topics / موضوعات";
    static final String NAV_GRADES = "Grades / درجات";
    static final String NAV_BROWSE = "Browse / براؤز";
    static final String NAV_SEARCH = "Search / تلاش";
    static final String NAV_DAILY = "Hadith of the Day\nآج کی حدیث";
    static final String EXIT = "Exit / باہر نکلیں";
    static final String CLOSE = "Close / بند کریں";
    static final String OPEN_READER_WINDOW = "Open Reader in new window / قاری نئی ونڈو میں";
    static final String OPEN_READER_WINDOW_TIP = "Read the Hadith in a second window while you keep editing here."
            + "\nدوسری ونڈو میں احادیث پڑھیں اور یہاں ترمیم جاری رکھیں۔";
    static final String SHORTCUTS_TIP = "Shortcuts: Ctrl+F search, Alt+Left back, Ctrl+1… sidebar items"
            + "\nشارٹ کٹ: Ctrl+F تلاش، Alt+Left واپس، Ctrl+1… فہرست";
    static final String CRUMBS = "Breadcrumbs / آپ کہاں ہیں";
    static final String HADITH_DETAILS = "Hadith details / حدیث کی تفصیل";

    // ---------- common actions and feedback ----------
    static final String BACK = "← Back / واپس";
    static final String BACK_TIP = "Return to the previous screen / پچھلی اسکرین پر واپس جائیں";
    static final String SAVE_CHANGES = "Save changes / تبدیلیاں محفوظ کریں";
    static final String DELETE = "Delete / حذف کریں";
    static final String CANCEL = "Cancel / منسوخ کریں";
    static final String EDITING = "Editing / ترمیم: ";
    static final String SAVED = "✓ Saved / محفوظ ہو گیا";
    static final String DELETED = "✓ Deleted / حذف ہو گیا";
    static final String REMOVED = "✓ Removed / ہٹا دیا گیا";
    static final String ERROR_ICON = "⚠";
    static final String SELECT_ROW_FIRST = "Select a row first / پہلے قطار منتخب کریں";
    static final String SEARCH_PROMPT = "Search this list / اس فہرست میں تلاش";
    static final String NOTHING_MATCHES = "Nothing matches your search. / تلاش سے کچھ نہیں ملا۔";
    static final String LOADING = "Loading… / لوڈ ہو رہا ہے…";
    static final String FILTERING = "Applying filters… / فلٹر لاگو ہو رہے ہیں…";
    static final String SEARCHING = "Searching… / تلاش جاری ہے…";
    static final String REQUIRED_NOTE = "Fields marked * are required. / * والے خانے لازمی ہیں۔";
    static final String ESCAPE_TIP = "Esc cancels editing / Esc سے ترمیم منسوخ";
    static final String SAVE_TIP = "Enter saves the form / Enter سے محفوظ کریں";

    // ---------- dialogs and errors ----------
    static final String CONFIRM_DELETE_TITLE = "Confirm delete / حذف کرنے کی تصدیق";
    static final String CONFIRM_REMOVE_TITLE = "Confirm removal / ہٹانے کی تصدیق";
    static final String DELETE_THIS_RECORD = "this record / یہ ریکارڈ";
    static final String CANNOT_UNDO = "This cannot be undone. / یہ عمل واپس نہیں ہو سکتا۔";
    static final String ALSO_DELETES = "This will also delete / ساتھ یہ بھی حذف ہوگا: ";
    static final String HADITH_STAY = " (the Hadith themselves stay)";
    static final String HADITH_STAY_URDU = "احادیث خود محفوظ رہیں گی۔";
    static final String LINKS_REMOVED = "Linked entries will be removed. / حدیث کے متعلقہ روابط حذف ہوں گے۔";
    static final String DATABASE_ERROR = "Database error / ڈیٹا بیس کی خرابی";
    static final String NOT_FOUND = "Record not found / ریکارڈ نہیں ملا";
    static final String ERROR = "Error / خرابی";
    static final String STARTUP_ERROR = "Startup error / آغاز میں خرابی";
    static final String UNEXPECTED = "Something went wrong. The application is still running."
            + "\nکچھ غلط ہو گیا۔ ایپلیکیشن بدستور چل رہی ہے۔";
    static final String REVIEW_LINKS = "Review links / روابط دیکھیں";
    static final String DETAILS_UNAVAILABLE = "Hadith details cannot be opened right now. Please try again."
            + "\nحدیث کی تفصیل ابھی نہیں کھل سکی۔ دوبارہ کوشش کریں۔";
    static final String READER_DATA_CHANGED = "Page updated / صفحہ بدل گیا";
    static final String READER_DATA_CHANGED_TEXT = "An administrator changed this information while you were reading. "
            + "Please go back and open it again."
            + "\nآپ کے پڑھنے کے دوران منتظم نے یہ معلومات بدل دیں۔ واپس جا کر دوبارہ کھولیں۔";

    // ---------- admin screens ----------
    static final String COLLECTIONS = "Collections / مجموعے";
    static final String BOOKS = "Books / کتابیں";
    static final String CHAPTERS = "Chapters / ابواب";
    static final String NARRATORS = "Narrators / راوی";
    static final String BOOK_GLOSSARY = "Book glossary / کتاب کی لغت";
    static final String CHAPTER_GLOSSARY = "Chapter glossary / باب کی لغت";
    static final String GLOSSARY = "Glossary / لغت";
    static final String BOOK = "Book / کتاب";
    static final String CHAPTER = "Chapter / باب";

    static final String NAME = "Name / نام";
    static final String COMPILER = "Compiler / مرتب";
    static final String EDITION = "Edition / ایڈیشن";
    static final String PUBLICATION_INFO = "Publication info / اشاعت کی معلومات";
    static final String DESCRIPTION = "Description / تفصیل";
    static final String NUMBER = "Number / نمبر";
    static final String TITLE = "Title / عنوان";
    static final String DISPLAY_NAME = "Display name / ظاہری نام";
    static final String ARABIC_NAME = "Arabic name / عربی نام";
    static final String URDU_NAME = "Urdu name / اردو نام";
    static final String ALTERNATIVE_NAMES = "Alternative names (one per line) / متبادل نام (ہر سطر میں ایک)";
    static final String NOTES = "Notes / حواشی";
    static final String ARABIC_TERM = "Arabic term / عربی اصطلاح";
    static final String URDU_MEANING = "Urdu meaning / اردو معنی";
    static final String URDU_EXPLANATION = "Urdu explanation / اردو وضاحت";
    static final String LANGUAGE = "Language / زبان";
    static final String TRANSLATED_TEXT = "Translated text / ترجمہ شدہ متن";
    static final String TRANSLATOR = "Translator / source / مترجم یا ماخذ";

    static final String OPEN_BOOKS = "Open books / کتابیں کھولیں";
    static final String OPEN_CHAPTERS = "Open chapters / ابواب کھولیں";
    static final String OPEN_HADITH = "Open Hadith / احادیث کھولیں";
    static final String OPEN_GLOSSARY = "Open glossary / لغت کھولیں";

    static final String COLLECTION_EMPTY = "No collections yet. Fill in the form below to add one."
            + "\nابھی کوئی مجموعہ نہیں۔ نیچے فارم سے شامل کریں۔";
    static final String BOOK_EMPTY = "This collection has no books yet. Fill in the form below to add one."
            + "\nاس مجموعے میں ابھی کوئی کتاب نہیں۔ نیچے فارم سے شامل کریں۔";
    static final String CHAPTER_EMPTY = "This book has no chapters yet. Fill in the form below to add one."
            + "\nاس کتاب میں ابھی کوئی باب نہیں۔ نیچے فارم سے شامل کریں۔";
    static final String NARRATOR_EMPTY = "No narrators yet. Fill in the form below to add one."
            + "\nابھی کوئی راوی نہیں۔ نیچے فارم سے شامل کریں۔";
    static final String GLOSSARY_EMPTY = "No glossary entries yet. Fill in the form below to add one."
            + "\nابھی لغت میں کوئی اندراج نہیں۔ نیچے فارم سے شامل کریں۔";
    static final String TRANSLATION_EMPTY = "No translations yet. / ابھی کوئی ترجمہ نہیں۔";
    static final String ADMIN_HINT = "Select a row to edit it. Double-click opens the next level."
            + " / ترمیم کے لیے قطار منتخب کریں۔ ڈبل کلک سے اگلا درجہ کھلتا ہے۔";
    static final String ADMIN_EDIT_HINT = "Select a row to edit it. / ترمیم کے لیے قطار منتخب کریں۔";
    static final String WHOLE_NUMBER_BOOK = "Book number must be a whole number, for example 1."
            + " / کتاب نمبر پورا عدد ہونا چاہیے، مثلاً 1۔";
    static final String WHOLE_NUMBER_CHAPTER = "Chapter number must be a whole number, for example 1."
            + " / باب نمبر پورا عدد ہونا چاہیے، مثلاً 1۔";

    // ---------- reader ----------
    static final String SELECT_SOURCE_FIRST = "Choose a source Hadith first / پہلے بنیادی حدیث منتخب کریں";
    static final String TYPE_QUERY_FIRST = "Type something to search for / تلاش کے لیے کچھ لکھیں";
    static final String DETAILS_REFERENCE = "Reference / حوالہ";
    static final String DETAILS_ARABIC = "Arabic / عربی";
    static final String DETAILS_NARRATORS = "Narrators in transmission order / سلسلۂ رواۃ";
    static final String DETAILS_TOPICS = "Topics / موضوعات";
    static final String DETAILS_GRADES = "Authenticity grades / صحت کے درجات";

    private Messages()
    {
    }

    /** "New book / نیا اندراج" style heading and button texts for a form. */
    static String addNew(String english, String urdu)
    {
        return "Add " + english + " / " + urdu + " شامل کریں";
    }

    static String newHeading(String english, String urdu)
    {
        return "New " + english + " / نیا اندراج: " + urdu;
    }

    static String deleteQuestion(String name)
    {
        String item = name == null || name.isBlank() ? DELETE_THIS_RECORD : "“" + name.strip() + "”";
        return "Delete " + item + "? / کیا " + item + " حذف کر دیں؟";
    }

    static String removeQuestion(String name)
    {
        return "Remove the " + name + " link from this Hadith? / کیا یہ ربط اس حدیث سے ہٹا دیں؟"
                + "\nThe Hadith itself will be preserved. / حدیث خود محفوظ رہے گی۔";
    }

    static String numbered(String englishWord, String urduWord, Object number, String title)
    {
        return englishWord + " " + number + " / " + urduWord + " " + number
                + (title == null || title.isBlank() ? "" : ": " + title);
    }
}
