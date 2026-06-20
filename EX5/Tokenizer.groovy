// יוצרת קובצי Tokens, עץ תחביר וקוד VM.
class Tokenizer {

    // קובץ המקור בשפת Jack.
    private File sourceFile

    // קובץ רשימת ה־Tokens.
    private File tokenOutputFile

    // קובץ עץ התחביר.
    private File parsedOutputFile

    // קובץ הפלט בשפת VM.
    private File vmOutputFile

    // טבלת המשתנים של המחלקה והפונקציה.
    private SymbolTable symbolTable

    // כותב פקודות VM.
    private VMWriter vmWriter

    // שם המחלקה הנוכחית.
    private String className

    // שם הפונקציה הנוכחית.
    private String subroutineName

    // סוג הפונקציה: method, function או constructor.
    private String subroutineKind

    // מונים לתוויות if ו־while.
    private int ifCounter = 0
    private int whileCounter = 0

    // רשימת ה־Tokens.
    private List<Map<String, String>> tokens = []

    // המיקום הנוכחי ברשימת ה־Tokens.
    private int pos = 0

    // רמת ההזחה בקובץ ה־XML.
    private int indent = 0

    // כותב קובץ עץ התחביר.
    private BufferedWriter writer

    private static final Set<String> CLASS_VAR_DEC_START = ["static", "field"] as Set
    private static final Set<String> SUBROUTINE_DEC_START = ["constructor", "function", "method"] as Set
    private static final Set<String> STATEMENT_START = ["let", "if", "while", "do", "return"] as Set
    private static final Set<String> TYPE_KEYWORDS = ["int", "char", "boolean"] as Set
    private static final Set<String> KEYWORD_CONSTANTS = ["true", "false", "null", "this"] as Set
    private static final Set<String> OPS = ["+", "-", "*", "/", "&", "|", "<", ">", "="] as Set
    private static final Set<String> UNARY_OPS = ["-", "~"] as Set

    // מקבלת את קובץ המקור ואת קובצי הפלט.
    Tokenizer(File sourceFile, File tokenOutputFile, File parsedOutputFile, File vmOutputFile) {
        this.sourceFile = sourceFile
        this.tokenOutputFile = tokenOutputFile
        this.parsedOutputFile = parsedOutputFile
        this.vmOutputFile = vmOutputFile
        this.symbolTable = new SymbolTable()
    }

    // מפרקת את קובץ ה־Jack ל־Tokens.
    void tokenize() {
        JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)
        this.tokens = jackTokenizer.getTokens()

        tokenOutputFile.withWriter("UTF-8") { outputWriter ->
            outputWriter.write("<tokens>")
            outputWriter.newLine()

            tokens.each { token ->
                outputWriter.write("<${token.type}> ${escapeXml(token.value)} </${token.type}>")
                outputWriter.newLine()
            }

            outputWriter.write("</tokens>")
            outputWriter.newLine()
        }
    }

    // יוצרת עץ תחביר וקובץ VM.
    void parse() {
        if (tokens == null || tokens.isEmpty()) {
            JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)
            this.tokens = jackTokenizer.getTokens()
        }

        this.pos = 0
        this.indent = 0

        this.writer = new BufferedWriter(
                new OutputStreamWriter(
                        new FileOutputStream(parsedOutputFile),
                        "UTF-8"
                )
        )

        this.vmWriter = new VMWriter(vmOutputFile)

        try {
            compileClass()
        } finally {
            writer.close()
            vmWriter.close()
        }
    }

    // --------------------------------------------------
    // פונקציות Parsing ותרגום VM
    // --------------------------------------------------

    // מנתחת מחלקה שלמה.
    private void compileClass() {
        openTag("class")

        eat("class")
        this.className = eatType("identifier").value
        eat("{")

        while (CLASS_VAR_DEC_START.contains(peekValue())) {
            compileClassVarDec()
        }

        while (SUBROUTINE_DEC_START.contains(peekValue())) {
            compileSubroutineDec()
        }

        eat("}")

        closeTag("class")
    }

    // מנתחת משתני static ו־field.
    private void compileClassVarDec() {
        openTag("classVarDec")

        String kind = eat().value
        String type = peekValue()
        compileType()

        String name = eatType("identifier").value
        symbolTable.define(name, type, kind)

        while (peekValue() == ",") {
            eat(",")
            name = eatType("identifier").value
            symbolTable.define(name, type, kind)
        }

        eat(";")
        closeTag("classVarDec")
    }

    // מנתחת הגדרת פונקציה.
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

    // מנתחת ושומרת את הפרמטרים.
    private void compileParameterList() {
        openTag("parameterList")

        if (isType(peek())) {
            String type = peekValue()
            compileType()
            String name = eatType("identifier").value
            symbolTable.define(name, type, "ARG")

            while (peekValue() == ",") {
                eat(",")
                type = peekValue()
                compileType()
                name = eatType("identifier").value
                symbolTable.define(name, type, "ARG")
            }
        }

        closeTag("parameterList")
    }

    // מנתחת גוף פונקציה וכותבת את תחילתה ל־VM.
    private void compileSubroutineBody() {
        openTag("subroutineBody")

        eat("{")

        while (peekValue() == "var") {
            compileVarDec()
        }

        String fullName = "${className}.${subroutineName}"
        int numberOfLocals = symbolTable.varCount("VAR")
        vmWriter.writeFunction(fullName, numberOfLocals)

        if (subroutineKind == "method") {
            vmWriter.writePush("argument", 0)
            vmWriter.writePop("pointer", 0)
        }

        if (subroutineKind == "constructor") {
            int numberOfFields = symbolTable.varCount("FIELD")
            vmWriter.writePush("constant", numberOfFields)
            vmWriter.writeCall("Memory.alloc", 1)
            vmWriter.writePop("pointer", 0)
        }

        compileStatements()

        eat("}")
        closeTag("subroutineBody")
    }

    // מנתחת ושומרת משתנים מקומיים.
    private void compileVarDec() {
        openTag("varDec")

        eat("var")
        String type = peekValue()
        compileType()

        String name = eatType("identifier").value
        symbolTable.define(name, type, "VAR")

        while (peekValue() == ",") {
            eat(",")
            name = eatType("identifier").value
            symbolTable.define(name, type, "VAR")
        }

        eat(";")
        closeTag("varDec")
    }

    // מנתחת רצף פקודות.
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
        String name = eatType("identifier").value
        boolean isArray = false

        if (peekValue() == "[") {
            isArray = true
            vmWriter.writePush(segmentOf(name), symbolTable.indexOf(name))
            eat("[")
            compileExpression()
            eat("]")
            vmWriter.writeArithmetic("add")
        }

        eat("=")
        compileExpression()
        eat(";")

        if (isArray) {
            vmWriter.writePop("temp", 0)
            vmWriter.writePop("pointer", 1)
            vmWriter.writePush("temp", 0)
            vmWriter.writePop("that", 0)
        } else {
            vmWriter.writePop(segmentOf(name), symbolTable.indexOf(name))
        }

        closeTag("letStatement")
    }

    // מנתחת פקודת if.
    private void compileIfStatement() {
        openTag("ifStatement")

        int index = ifCounter++
        String trueLabel = "IF_TRUE${index}"
        String falseLabel = "IF_FALSE${index}"
        String endLabel = "IF_END${index}"

        eat("if")
        eat("(")
        compileExpression()
        eat(")")

        vmWriter.writeIf(trueLabel)
        vmWriter.writeGoto(falseLabel)
        vmWriter.writeLabel(trueLabel)

        eat("{")
        compileStatements()
        eat("}")

        if (peekValue() == "else") {
            vmWriter.writeGoto(endLabel)
            vmWriter.writeLabel(falseLabel)

            eat("else")
            eat("{")
            compileStatements()
            eat("}")

            vmWriter.writeLabel(endLabel)
        } else {
            vmWriter.writeLabel(falseLabel)
        }

        closeTag("ifStatement")
    }

    // מנתחת פקודת while.
    private void compileWhileStatement() {
        openTag("whileStatement")

        int index = whileCounter++
        String startLabel = "WHILE_EXP${index}"
        String endLabel = "WHILE_END${index}"

        vmWriter.writeLabel(startLabel)

        eat("while")
        eat("(")
        compileExpression()
        eat(")")

        vmWriter.writeArithmetic("not")
        vmWriter.writeIf(endLabel)

        eat("{")
        compileStatements()
        eat("}")

        vmWriter.writeGoto(startLabel)
        vmWriter.writeLabel(endLabel)

        closeTag("whileStatement")
    }

    // מנתחת פקודת do.
    private void compileDoStatement() {
        openTag("doStatement")

        eat("do")
        compileSubroutineCall()
        eat(";")

        vmWriter.writePop("temp", 0)

        closeTag("doStatement")
    }

    // מנתחת פקודת return.
    private void compileReturnStatement() {
        openTag("returnStatement")

        eat("return")

        if (peekValue() != ";") {
            compileExpression()
        } else {
            vmWriter.writePush("constant", 0)
        }

        eat(";")
        vmWriter.writeReturn()

        closeTag("returnStatement")
    }

    // מנתחת ביטוי.
    private void compileExpression() {
        openTag("expression")

        compileTerm()

        while (isOp(peek())) {
            String operator = eat().value
            compileTerm()
            writeOperator(operator)
        }

        closeTag("expression")
    }

    // מנתחת term.
    private void compileTerm() {
        openTag("term")

        Map<String, String> token = peek()

        if (token == null) {
            throw new RuntimeException("Unexpected end of input inside term")
        }

        if (token.type == "integerConstant") {
            int value = Integer.parseInt(eat().value)
            vmWriter.writePush("constant", value)

        } else if (token.type == "stringConstant") {
            String value = eat().value
            vmWriter.writePush("constant", value.length())
            vmWriter.writeCall("String.new", 1)

            for (char character : value.toCharArray()) {
                vmWriter.writePush("constant", (int) character)
                vmWriter.writeCall("String.appendChar", 2)
            }

        } else if (token.type == "keyword" && KEYWORD_CONSTANTS.contains(token.value)) {
            String keyword = eat().value

            if (keyword == "true") {
                vmWriter.writePush("constant", 0)
                vmWriter.writeArithmetic("not")
            } else if (keyword == "false" || keyword == "null") {
                vmWriter.writePush("constant", 0)
            } else if (keyword == "this") {
                vmWriter.writePush("pointer", 0)
            }

        } else if (token.value == "(") {
            eat("(")
            compileExpression()
            eat(")")

        } else if (UNARY_OPS.contains(token.value)) {
            String operator = eat().value
            compileTerm()

            if (operator == "-") {
                vmWriter.writeArithmetic("neg")
            } else {
                vmWriter.writeArithmetic("not")
            }

        } else if (token.type == "identifier") {
            String name = token.value

            if (peekValue(1) == "[") {
                eatType("identifier")
                vmWriter.writePush(segmentOf(name), symbolTable.indexOf(name))
                eat("[")
                compileExpression()
                eat("]")
                vmWriter.writeArithmetic("add")
                vmWriter.writePop("pointer", 1)
                vmWriter.writePush("that", 0)

            } else if (peekValue(1) == "(" || peekValue(1) == ".") {
                compileSubroutineCall()

            } else {
                eatType("identifier")
                vmWriter.writePush(segmentOf(name), symbolTable.indexOf(name))
            }

        } else {
            throw new RuntimeException("Invalid term near token ${pos}: ${token}")
        }

        closeTag("term")
    }

    // מנתחת קריאה לפונקציה.
    private void compileSubroutineCall() {
        String firstName = eatType("identifier").value
        String fullName
        int numberOfArguments = 0

        if (peekValue() == ".") {
            eat(".")
            String secondName = eatType("identifier").value

            if (symbolTable.kindOf(firstName) != null) {
                vmWriter.writePush(segmentOf(firstName), symbolTable.indexOf(firstName))
                fullName = "${symbolTable.typeOf(firstName)}.${secondName}"
                numberOfArguments = 1
            } else {
                fullName = "${firstName}.${secondName}"
            }
        } else {
            vmWriter.writePush("pointer", 0)
            fullName = "${className}.${firstName}"
            numberOfArguments = 1
        }

        eat("(")
        numberOfArguments += compileExpressionList()
        eat(")")

        vmWriter.writeCall(fullName, numberOfArguments)
    }

    // מנתחת רשימת ביטויים ומחזירה כמה ארגומנטים יש.
    private int compileExpressionList() {
        openTag("expressionList")

        int count = 0

        if (peekValue() != ")") {
            compileExpression()
            count++

            while (peekValue() == ",") {
                eat(",")
                compileExpression()
                count++
            }
        }

        closeTag("expressionList")
        return count
    }

    // מנתחת טיפוס בסיסי או שם מחלקה.
    private void compileType() {
        Map<String, String> token = peek()

        if (token == null) {
            throw new RuntimeException("Expected type but got end of input")
        }

        if (token.type == "keyword" && TYPE_KEYWORDS.contains(token.value)) {
            eat()
        } else {
            eatType("identifier")
        }
    }

    // כותבת את פקודת ה־VM שמתאימה לאופרטור.
    private void writeOperator(String operator) {
        if (operator == "+") {
            vmWriter.writeArithmetic("add")
        } else if (operator == "-") {
            vmWriter.writeArithmetic("sub")
        } else if (operator == "*") {
            vmWriter.writeCall("Math.multiply", 2)
        } else if (operator == "/") {
            vmWriter.writeCall("Math.divide", 2)
        } else if (operator == "&") {
            vmWriter.writeArithmetic("and")
        } else if (operator == "|") {
            vmWriter.writeArithmetic("or")
        } else if (operator == "<") {
            vmWriter.writeArithmetic("lt")
        } else if (operator == ">") {
            vmWriter.writeArithmetic("gt")
        } else if (operator == "=") {
            vmWriter.writeArithmetic("eq")
        }
    }

    // ממירה סוג משתנה לסגמנט VM.
    private String segmentOf(String name) {
        String kind = symbolTable.kindOf(name)

        if (kind == "STATIC") {
            return "static"
        }
        if (kind == "FIELD") {
            return "this"
        }
        if (kind == "ARG") {
            return "argument"
        }
        if (kind == "VAR") {
            return "local"
        }

        throw new RuntimeException("Unknown variable: ${name}")
    }

    // --------------------------------------------------
    // פונקציות עזר ל־Tokens
    // --------------------------------------------------

    private Map<String, String> peek(int offset = 0) {
        int index = pos + offset

        if (index >= tokens.size()) {
            return null
        }

        return tokens[index]
    }

    private String peekValue(int offset = 0) {
        Map<String, String> token = peek(offset)
        return token == null ? null : token.value
    }

    private Map<String, String> advance() {
        if (pos >= tokens.size()) {
            throw new RuntimeException("Unexpected end of tokens")
        }

        Map<String, String> token = tokens[pos]
        pos++

        return token
    }

    private Map<String, String> eat(String expectedValue = null) {
        Map<String, String> token = advance()

        if (expectedValue != null && token.value != expectedValue) {
            throw new RuntimeException(
                    "Expected '${expectedValue}' but got '${token.value}' at token index ${pos - 1}"
            )
        }

        writeToken(token)
        return token
    }

    private Map<String, String> eatType(String expectedType) {
        Map<String, String> token = advance()

        if (token.type != expectedType) {
            throw new RuntimeException(
                    "Expected token type '${expectedType}' but got '${token.type}' with value '${token.value}' at token index ${pos - 1}"
            )
        }

        writeToken(token)
        return token
    }

    private boolean isType(Map<String, String> token) {
        if (token == null) {
            return false
        }

        return (token.type == "keyword" && TYPE_KEYWORDS.contains(token.value)) ||
                token.type == "identifier"
    }

    private boolean isOp(Map<String, String> token) {
        return token != null && token.type == "symbol" && OPS.contains(token.value)
    }

    // --------------------------------------------------
    // כתיבת XML
    // --------------------------------------------------

    private void openTag(String tag) {
        writeLine("<${tag}>")
        indent++
    }

    private void closeTag(String tag) {
        indent--
        writeLine("</${tag}>")
    }

    private void writeToken(Map<String, String> token) {
        writeLine("<${token.type}> ${escapeXml(token.value)} </${token.type}>")
    }

    private void writeLine(String line) {
        writer.write(("  " * indent) + line)
        writer.newLine()
    }

    private String escapeXml(String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
    }
}
