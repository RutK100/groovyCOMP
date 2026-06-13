class SymbolTable {

    //טבלה של המשתנים של המחלקה יכול להיות static ו filed
    private Map<String, Map<String, Object>> classScope = [:]

    //טבלה של המשתנים של הפונקציה (תמחק במעבר בין הפונק) מכילה את האגרומנטים ומשתני הפונ ממש
    //מבנה המפה- שם של המשתנה ועבורו 3 הפרטים (type, kind, index)
    private Map<String, Map<String, Object>> subroutineScope = [:]
}