class SymbolTable {

    //טבלה של המשתנים של המחלקה יכול להיות static ו filed
    private Map<String, Map<String, Object>> classScope = [:]

    //טבלה של המשתנים של הפונקציה (תמחק במעבר בין הפונק) מכילה את האגרומנטים ומשתני הפונ ממש
    //מבנה המפה- שם של המשתנה ועבורו 3 הפרטים (type, kind, index)
    private Map<String, Map<String, Object>> subroutineScope = [:]

    //לכל משתנה נעשה counter כדי שנדע למלא למשתנה את האינדקס שלו בkind שלו
    //נאפס את המשתנים
    private Map<String, Integer> counters = [STATIC:0, FIELD:0, ARG:0, VAR:0]

    //כשנצא מפונק יהיה עלינו לאפס את המשתנים שלה
    //הפנימים של הפונק (VAR) והפרמטרים של הפונק (ARG)
    void startSubroutine() {
        subroutineScope.clear() //מחיקת כל מה שבמפה
        counters.ARG = 0//איפוס המשתנים
        counters.VAR = 0
    }

    //פונקציה שמגדירה למשתנה את המאפיינים שלו:)
    //מקבלת טיפוס סוג ושם ודואגת לשים בטבלה המתאימה עם האינדקס המתאים
    void define(String name, String type, String kind) {

        String normalizedKind = kind.toUpperCase() //להפוך לאותיות גדולות שתהיה אחידות

        int index = counters[normalizedKind] //השמה של האינדקס העכשווי של המשתנה האחרון מאותו סוג


        //יצירת מפה זמנית שהמפתחות הם שמות המאפיינים והערכים- מאפייני המשתנה שלנו
        Map<String, Object> symbol = [
                type : type,
                kind : normalizedKind,
                index: index
        ]

        if (normalizedKind == "STATIC" || normalizedKind == "FIELD") {
            //אם המשתנה שייך למחלקה תוסיף למפת משתני מחלקה
            classScope[name] = symbol
        } else {
            // אם המשתנה שייך לפונקציה שים אותו במפה הנכונה
            subroutineScope[name] = symbol
        }

        //עדכון counter של אותו סוג גדל ב1
        counters[normalizedKind] = index + 1
    }
}