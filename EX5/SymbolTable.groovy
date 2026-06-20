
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
        //אם נשלח סוג שלא קיים לא אחד מה4
        if (!counters.containsKey(normalizedKind)) {
            throw new IllegalArgumentException(
                    "Invalid variable kind: ${kind}"
            )
        }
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

    //פונקציה שמחזירה את האינדקס של סוג (כמה יש מהסוג משתנים הזה)
    int varCount(String kind) {
        String normalizedKind = kind.toUpperCase()

        if (!counters.containsKey(normalizedKind)) {
            throw new IllegalArgumentException(
                    "Invalid variable kind: ${kind}"
            )
        }
        return counters[normalizedKind]
    }


    //בהנתן שם משתנה הפונק תחזיר מפה של מאפייני המשתנה וערכיהם
    private Map<String, Object> findSymbol(String name) {
        //לשלוף את מאפייני המשתנה מתוך הטבלה שנמצא בה או של הפונק או של המחלקה
        if (subroutineScope.containsKey(name)) {
            return subroutineScope[name]
        }

        if (classScope.containsKey(name)) {
            return classScope[name]
        }

        return null
    }

    //בהנתן שם משתנה- החזרת הסוג שלו
    String kindOf(String name) {

        Map<String, Object> symbol = findSymbol(name)//מחזיר את כל מאפייני המשתנה

        if (symbol == null) {
            return null
        }

        return symbol.kind as String //להחזיר כמחרוזת את הסוג של המשתנה
    }

    //בהנתן שם משתנה- החזרת הטיפוס שלו
    String typeOf(String name) {
        Map<String, Object> symbol = findSymbol(name)

        if (symbol == null) {
            return null
        }

        return symbol.type as String
    }


    //בהנתן שם משתנה- החזרת האינדקס שלו בתוך הסוג שלו
    Integer indexOf(String name) {
        Map<String, Object> symbol = findSymbol(name)

        if (symbol == null) {
            return null
        }

        return symbol.index as Integer
    }
}
