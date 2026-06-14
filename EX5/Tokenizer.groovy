// אחראית על יצירת קובצי ה־Tokens, עץ התחביר וקובץ ה־VM.
class Tokenizer {

    // קובץ המקור בשפת Jack.
    private File sourceFile

    // קובץ ה־XML של רשימת ה־Tokens.
    private File tokenOutputFile

    // קובץ ה־XML של עץ התחביר.
    private File parsedOutputFile

    // קובץ הפלט בשפת VM.
    private File vmOutputFile

    // שומרת מידע על משתני המחלקה והפונקציה.
    private SymbolTable symbolTable

    // כותבת פקודות לקובץ ה־VM.
    private VMWriter vmWriter

    // שם המחלקה המתורגמת כרגע.
    private String className


    private String subroutineName
    private String subroutineKind


    // כל ה־Tokens שקיבלנו מה־JackTokenizer.
    private List<Map<String, String>> tokens = []

    // המיקום הנוכחי ברשימת ה־Tokens.
    private int pos = 0

    // רמת ההזחה בקובץ ה־XML.
    private int indent = 0

    // כותב קובץ עץ התחביר.
    private BufferedWriter writer

    // מילים שפותחות הגדרת משתנה של מחלקה.
    private static final Set<String> CLASS_VAR_DEC_START =
            ["static", "field"] as Set

    // מילים שפותחות הגדרת פונקציה.
    private static final Set<String> SUBROUTINE_DEC_START =
            ["constructor", "function", "method"] as Set

    // מילים שפותחות פקודה.
    private static final Set<String> STATEMENT_START =
            ["let", "if", "while", "do", "return"] as Set

    // טיפוסים בסיסיים בשפת Jack.
    private static final Set<String> TYPE_KEYWORDS =
            ["int", "char", "boolean"] as Set

    // קבועים מיוחדים שיכולים להופיע בביטוי.
    private static final Set<String> KEYWORD_CONSTANTS =
            ["true", "false", "null", "this"] as Set

    // אופרטורים בינאריים.
    private static final Set<String> OPS =
            ["+", "-", "*", "/", "&", "|", "<", ">", "="] as Set

    // אופרטורים אונריים.
    private static final Set<String> UNARY_OPS =
            ["-", "~"] as Set

    // מקבלת את קובץ המקור ואת כל קובצי הפלט.
    Tokenizer(
            File sourceFile,
            File tokenOutputFile,
            File parsedOutputFile,
            File vmOutputFile
    ) {
        this.sourceFile = sourceFile
        this.tokenOutputFile = tokenOutputFile
        this.parsedOutputFile = parsedOutputFile
        this.vmOutputFile = vmOutputFile

        // לכל מחלקת Jack נוצרת טבלת סימבולים חדשה.
        this.symbolTable = new SymbolTable()
    }

    // מפרקת את קובץ ה־Jack ל־Tokens וכותבת אותם ל־XML.
    void tokenize() {
        JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)
        this.tokens = jackTokenizer.getTokens()

        tokenOutputFile.withWriter("UTF-8") { outputWriter ->
            outputWriter.write("<tokens>")
            outputWriter.newLine()

            tokens.each { token ->
                outputWriter.write(
                        "<${token.type}> ${escapeXml(token.value)} </${token.type}>"
                )
                outputWriter.newLine()
            }

            outputWriter.write("</tokens>")
            outputWriter.newLine()
        }
    }

    // מנתחת את ה־Tokens וכותבת את עץ התחביר ואת קובץ ה־VM.
    void parse() {
        // יוצרת Tokens אם tokenize עדיין לא הופעלה.
        if (tokens == null || tokens.isEmpty()) {
            JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)
            this.tokens = jackTokenizer.getTokens()
        }

        // מאפסת את מצב ה־Parser.
        this.pos = 0
        this.indent = 0

        // פותחת את קובץ עץ התחביר.
        this.writer = new BufferedWriter(
                new OutputStreamWriter(
                        new FileOutputStream(parsedOutputFile),
                        "UTF-8"
                )
        )

        // פותחת את קובץ ה־VM.
        this.vmWriter = new VMWriter(vmOutputFile)

        try {
            // מתחילה מכלל הדקדוק העליון: class.
            compileClass()
        } finally {
            // סוגרת את שני קובצי הפלט גם במקרה של שגיאה.
            writer.close()
            vmWriter.close()
        }
    }

    // --------------------------------------------------
    // פונקציות Parsing
    // --------------------------------------------------

    // מנתחת מחלקת Jack שלמה.
    private void compileClass() {
        openTag("class")

        eat("class")

        // שומרת את שם המחלקה לשימוש בשמות פונקציות וקריאות.
        Map<String, String> classNameToken = eatType("identifier")
        this.className = classNameToken.value

        eat("{")

        // הגדרות static ו־field.
        while (CLASS_VAR_DEC_START.contains(peekValue())) {
            compileClassVarDec()
        }

        // הגדרות constructor, function ו־method.
        while (SUBROUTINE_DEC_START.contains(peekValue())) {
            compileSubroutineDec()
        }

        eat("}")

        closeTag("class")
    }

    // מנתחת הגדרת static או field ושומרת את המשתנים בטבלה.
    private void compileClassVarDec() {
        openTag("classVarDec")

        // שומרת אם מדובר ב־static או ב־field.
        String kind = eat().value

        // שומרת את הטיפוס לפני ש־compileType צורכת אותו.
        String type = peekValue()
        compileType()

        // המשתנה הראשון בהגדרה.
        String name = eatType("identifier").value
        symbolTable.define(name, type, kind)

        // משתנים נוספים שמופרדים בפסיקים.
        while (peekValue() == ",") {
            eat(",")

            name = eatType("identifier").value
            symbolTable.define(name, type, kind)
        }

        eat(";")

        closeTag("classVarDec")
    }

    private void compileSubroutineDec() {
        openTag("subroutineDec")

        symbolTable.startSubroutine()

        subroutineKind = eat().value

        if (subroutineKind == "method") {
            symbolTable.define("this", className, "ARG")
        }

        if (peekValue() == "void") {
            eat("void")
        } else {
            compileType()
        }

        subroutineName = eatType("identifier").value

        eat("(")
        compileParameterList()
        eat(")")

        compileSubroutineBody()

        closeTag("subroutineDec")
    }

    // מנתחת רשימת פרמטרים.
    private void compileParameterList() {
        openTag("parameterList")

        if (isType(peek())) {
            compileType()
            eatType("identifier")

            // פרמטרים נוספים שמופרדים בפסיקים.
            while (peekValue() == ",") {
                eat(",")
                compileType()
                eatType("identifier")
            }
        }

        closeTag("parameterList")
    }

    // מנתחת גוף של פונקציה.
    private void compileSubroutineBody() {
        openTag("subroutineBody")

        eat("{")

        // הגדרות משתנים מקומיים.
        while (peekValue() == "var") {
            compileVarDec()
        }

        compileStatements()

        eat("}")

        closeTag("subroutineBody")
    }

    // מנתחת הגדרת משתנים מקומיים.
    private void compileVarDec() {
        openTag("varDec")

        eat("var")
        compileType()
        eatType("identifier")

        // משתנים נוספים שמופרדים בפסיקים.
        while (peekValue() == ",") {
            eat(",")
            eatType("identifier")
        }

        eat(";")

        closeTag("varDec")
    }

    // מנתחת רצף של פקודות.
    private void compileStatements() {
        openTag("statements")

        while (STATEMENT_START.contains(peekValue())) {
            if (peekValue() == "let") {
                compileLetStatement()
            } else if (peekValue() == "if") {
                compileIfStatement()
            } else if (peekValue() == "while") {
                compileWhileStatement()
            } else if (peekValue() == "do") {
                compileDoStatement()
            } else if (peekValue() == "return") {
                compileReturnStatement()
            }
        }

        closeTag("statements")
    }

    // מנתחת פקודת let.
    private void compileLetStatement() {
        openTag("letStatement")

        eat("let")
        eatType("identifier")

        // גישה לתא במערך.
        if (peekValue() == "[") {
            eat("[")
            compileExpression()
            eat("]")
        }

        eat("=")
        compileExpression()
        eat(";")

        closeTag("letStatement")
    }

    // מנתחת פקודת if ו־else אפשרי.
    private void compileIfStatement() {
        openTag("ifStatement")

        eat("if")
        eat("(")
        compileExpression()
        eat(")")
        eat("{")
        compileStatements()
        eat("}")

        // else הוא חלק אפשרי ולא חובה.
        if (peekValue() == "else") {
            eat("else")
            eat("{")
            compileStatements()
            eat("}")
        }

        closeTag("ifStatement")
    }

    // מנתחת פקודת while.
    private void compileWhileStatement() {
        openTag("whileStatement")

        eat("while")
        eat("(")
        compileExpression()
        eat(")")
        eat("{")
        compileStatements()
        eat("}")

        closeTag("whileStatement")
    }

    // מנתחת פקודת do.
    private void compileDoStatement() {
        openTag("doStatement")

        eat("do")
        compileSubroutineCall()
        eat(";")

        closeTag("doStatement")
    }

    // מנתחת פקודת return.
    private void compileReturnStatement() {
        openTag("returnStatement")

        eat("return")

        // ביטוי ההחזרה אינו חובה בפונקציית void.
        if (peekValue() != ";") {
            compileExpression()
        }

        eat(";")

        closeTag("returnStatement")
    }

    // מנתחת ביטוי שמורכב מ־terms ואופרטורים.
    private void compileExpression() {
        openTag("expression")

        compileTerm()

        // קוראת זוגות נוספים של אופרטור ו־term.
        while (isOp(peek())) {
            eat()
            compileTerm()
        }

        closeTag("expression")
    }

    // מנתחת term יחיד.
    private void compileTerm() {
        openTag("term")

        Map<String, String> token = peek()

        if (token == null) {
            throw new RuntimeException(
                    "Unexpected end of input inside term"
            )
        }

        // מספר או מחרוזת.
        if (token.type == "integerConstant" ||
                token.type == "stringConstant") {
            eat()

            // true, false, null או this.
        } else if (token.type == "keyword" &&
                KEYWORD_CONSTANTS.contains(token.value)) {
            eat()

            // ביטוי בתוך סוגריים.
        } else if (token.value == "(") {
            eat("(")
            compileExpression()
            eat(")")

            // אופרטור אונרי.
        } else if (UNARY_OPS.contains(token.value)) {
            eat()
            compileTerm()

            // משתנה, מערך או קריאה לפונקציה.
        } else if (token.type == "identifier") {
            if (peekValue(1) == "[") {
                eatType("identifier")
                eat("[")
                compileExpression()
                eat("]")

            } else if (peekValue(1) == "(" ||
                    peekValue(1) == ".") {
                compileSubroutineCall()

            } else {
                eatType("identifier")
            }

        } else {
            throw new RuntimeException(
                    "Invalid term near token ${pos}: ${token}"
            )
        }

        closeTag("term")
    }

    // מנתחת קריאה לפונקציה או למתודה.
    private void compileSubroutineCall() {
        eatType("identifier")

        // שם מחלקה או אובייקט לפני הנקודה.
        if (peekValue() == ".") {
            eat(".")
            eatType("identifier")
        }

        eat("(")
        compileExpressionList()
        eat(")")
    }

    // מנתחת רשימת ביטויים.
    private void compileExpressionList() {
        openTag("expressionList")

        if (peekValue() != ")") {
            compileExpression()

            // ביטויים נוספים שמופרדים בפסיקים.
            while (peekValue() == ",") {
                eat(",")
                compileExpression()
            }
        }

        closeTag("expressionList")
    }

    // מנתחת טיפוס בסיסי או שם מחלקה.
    private void compileType() {
        Map<String, String> token = peek()

        if (token == null) {
            throw new RuntimeException(
                    "Expected type but got end of input"
            )
        }

        if (token.type == "keyword" &&
                TYPE_KEYWORDS.contains(token.value)) {
            eat()
        } else {
            eatType("identifier")
        }
    }

    // --------------------------------------------------
    // פונקציות עזר ל־Tokens
    // --------------------------------------------------

    // מחזירה Token לפי המיקום הנוכחי והיסט אפשרי.
    private Map<String, String> peek(int offset = 0) {
        int index = pos + offset

        if (index >= tokens.size()) {
            return null
        }

        return tokens[index]
    }

    // מחזירה רק את הערך של ה־Token.
    private String peekValue(int offset = 0) {
        Map<String, String> token = peek(offset)
        return token == null ? null : token.value
    }

    // מתקדמת ל־Token הבא ומחזירה את הנוכחי.
    private Map<String, String> advance() {
        if (pos >= tokens.size()) {
            throw new RuntimeException(
                    "Unexpected end of tokens"
            )
        }

        Map<String, String> token = tokens[pos]
        pos++

        return token
    }

    // צורכת Token ובודקת את הערך שלו במקרה הצורך.
    private Map<String, String> eat(String expectedValue = null) {
        Map<String, String> token = advance()

        if (expectedValue != null &&
                token.value != expectedValue) {
            throw new RuntimeException(
                    "Expected '${expectedValue}' but got " +
                            "'${token.value}' at token index ${pos - 1}"
            )
        }

        writeToken(token)
        return token
    }

    // צורכת Token ובודקת את הסוג שלו.
    private Map<String, String> eatType(String expectedType) {
        Map<String, String> token = advance()

        if (token.type != expectedType) {
            throw new RuntimeException(
                    "Expected token type '${expectedType}' but got " +
                            "'${token.type}' with value '${token.value}' " +
                            "at token index ${pos - 1}"
            )
        }

        writeToken(token)
        return token
    }

    // בודקת אם Token יכול להיות טיפוס.
    private boolean isType(Map<String, String> token) {
        if (token == null) {
            return false
        }

        return (token.type == "keyword" &&
                TYPE_KEYWORDS.contains(token.value)) ||
                token.type == "identifier"
    }

    // בודקת אם Token הוא אופרטור בינארי.
    private boolean isOp(Map<String, String> token) {
        return token != null &&
                token.type == "symbol" &&
                OPS.contains(token.value)
    }

    // --------------------------------------------------
    // פונקציות עזר לכתיבת XML
    // --------------------------------------------------

    // כותבת תג פתיחה ומגדילה הזחה.
    private void openTag(String tag) {
        writeLine("<${tag}>")
        indent++
    }

    // מקטינה הזחה וכותבת תג סגירה.
    private void closeTag(String tag) {
        indent--
        writeLine("</${tag}>")
    }

    // כותבת Token כתג XML.
    private void writeToken(Map<String, String> token) {
        writeLine(
                "<${token.type}> " +
                        "${escapeXml(token.value)} " +
                        "</${token.type}>"
        )
    }

    // כותבת שורה אחת עם הזחה.
    private void writeLine(String line) {
        writer.write(("  " * indent) + line)
        writer.newLine()
    }

    // מחליפה תווים מיוחדים בייצוג XML חוקי.
    private String escapeXml(String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
    }
}
