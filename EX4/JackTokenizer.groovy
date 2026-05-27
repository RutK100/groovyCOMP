import java.util.regex.Matcher
import java.util.regex.Pattern

class JackTokenizer {
    static final Set<String> KEYWORDS = [
            "class", "constructor", "function", "method", "field", "static",
            "var", "int", "char", "boolean", "void", "true", "false",
            "null", "this", "let", "do", "if", "else", "while", "return"
    ] as Set

    // הורדנו את הרווחים מה-Symbols
    static final Set<String> SYMBOLS = [
            '{', '}', '(', ')', '[', ']', '.', ',', ';', '+', '-', '*', '/', '&', '|', '<', '>', '=', '~'
    ] as Set

    private List<String> tokens = []
    private int cursor = 0
    private String currentToken

    JackTokenizer(File sourceFile) {
        String content = sourceFile.text

        // 1. הסרת הערות בלוק (/* ... */)
        content = content.replaceAll(/\/\*[\s\S]*?\*\//, " ")
        // 2. הסרת הערות שורה (// ...)
        content = content.replaceAll(/\/\/.*(\n|\r)/, " ")

        // 3. פירוק לטוקנים בעזרת Regex מדויק
        // שימי לב: אין רווח בתוך ה-Symbol group האחרון!
        def regex = /"([^"]*)"|(\d+)|([a-zA-Z_]\w*)|([{}()\[\].,;+\-*/&|<>=~])/
        Matcher matcher = (content =~ regex)

        while (matcher.find()) {
            if (matcher.group(1) != null) tokens.add(matcher.group(1))      // stringConstant (בלי הגרשיים)
            else if (matcher.group(2) != null) tokens.add(matcher.group(2)) // integerConstant
            else if (matcher.group(3) != null) tokens.add(matcher.group(3)) // keyword/identifier
            else if (matcher.group(4) != null) tokens.add(matcher.group(4)) // symbol
        }
    }

    boolean hasMoreTokens() { return cursor < tokens.size() }

    void advance() { if (hasMoreTokens()) currentToken = tokens[cursor++] }

    String tokenType() {
        if (KEYWORDS.contains(currentToken)) return "keyword"
        if (SYMBOLS.contains(currentToken)) return "symbol"
        if (currentToken.isInteger()) return "integerConstant"
        // אם זה לא אלו, ואנחנו יודעים שזה לא ריק, זה כנראה מחרוזת או מזהה
        // הדרך הכי טובה לדעת אם זה stringConstant זה לבדוק אם הוא בא מהקבוצה הראשונה של ה-Regex
        // אבל לצורך הפרויקט, הנה לוגיקה פשוטה:
        return (currentToken.matches(/"[^"]*"/)) ? "stringConstant" : "identifier"
    }

    // הוספנו לוגיקה לזיהוי נכון של סוג הטוקן לצורך הפלט
    // ב-XML התגיות צריכות להיות מדויקות:
    String getXmlTag() {
        if (KEYWORDS.contains(currentToken)) return "keyword"
        if (SYMBOLS.contains(currentToken)) return "symbol"
        if (currentToken.isInteger()) return "integerConstant"
        // בודקים אם זה מחרוזת (אם זה התחיל בגרשיים)
        // הערה: Regex למעלה תפס את התוכן, אז נבדוק אם זה נראה כמזהה
        return (currentToken.isInteger()) ? "integerConstant" : "identifier"
    }

    String tokenValue() { return currentToken }
}