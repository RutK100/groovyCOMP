class Tokenizer {
    private File sourceFile
    private File tokenOutputFile
    private File parsedOutputFile

    private List<Map<String, String>> tokens = []
    private int pos = 0
    private int indent = 0
    private BufferedWriter writer

    private static final Set<String> CLASS_VAR_DEC_START = ["static", "field"] as Set
    private static final Set<String> SUBROUTINE_DEC_START = ["constructor", "function", "method"] as Set
    private static final Set<String> STATEMENT_START = ["let", "if", "while", "do", "return"] as Set
    private static final Set<String> TYPE_KEYWORDS = ["int", "char", "boolean"] as Set
    private static final Set<String> KEYWORD_CONSTANTS = ["true", "false", "null", "this"] as Set
    private static final Set<String> OPS = ["+", "-", "*", "/", "&", "|", "<", ">", "="] as Set
    private static final Set<String> UNARY_OPS = ["-", "~"] as Set

    Tokenizer(File sourceFile, File tokenOutputFile, File parsedOutputFile) {
        this.sourceFile = sourceFile
        this.tokenOutputFile = tokenOutputFile
        this.parsedOutputFile = parsedOutputFile
    }

    void tokenize() {
        JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)
        this.tokens = jackTokenizer.getTokens()

        tokenOutputFile.withWriter("UTF-8") { writer ->
            writer.write("<tokens>")
            writer.newLine()

            tokens.each { token ->
                writer.write("<${token.type}> ${escapeXml(token.value)} </${token.type}>")
                writer.newLine()
            }

            writer.write("</tokens>")
            writer.newLine()
        }
    }

    void parse() {
        if (tokens == null || tokens.isEmpty()) {
            JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)
            this.tokens = jackTokenizer.getTokens()
        }

        this.pos = 0
        this.indent = 0
        this.writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(parsedOutputFile), "UTF-8"))

        compileClass()

        writer.close()
    }

    // -----------------------------
    // Parsing functions
    // -----------------------------

    private void compileClass() {
        openTag("class")

        eat("class")
        eatType("identifier")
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

    private void compileClassVarDec() {
        openTag("classVarDec")

        eat() // static | field
        compileType()
        eatType("identifier")

        while (peekValue() == ",") {
            eat(",")
            eatType("identifier")
        }

        eat(";")

        closeTag("classVarDec")
    }

    private void compileSubroutineDec() {
        openTag("subroutineDec")

        eat() // constructor | function | method

        if (peekValue() == "void") {
            eat("void")
        } else {
            compileType()
        }

        eatType("identifier")
        eat("(")
        compileParameterList()
        eat(")")
        compileSubroutineBody()

        closeTag("subroutineDec")
    }

    private void compileParameterList() {
        openTag("parameterList")

        if (isType(peek())) {
            compileType()
            eatType("identifier")

            while (peekValue() == ",") {
                eat(",")
                compileType()
                eatType("identifier")
            }
        }

        closeTag("parameterList")
    }

    private void compileSubroutineBody() {
        openTag("subroutineBody")

        eat("{")

        while (peekValue() == "var") {
            compileVarDec()
        }

        compileStatements()

        eat("}")

        closeTag("subroutineBody")
    }

    private void compileVarDec() {
        openTag("varDec")

        eat("var")
        compileType()
        eatType("identifier")

        while (peekValue() == ",") {
            eat(",")
            eatType("identifier")
        }

        eat(";")

        closeTag("varDec")
    }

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

    private void compileLetStatement() {
        openTag("letStatement")

        eat("let")
        eatType("identifier")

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

    private void compileIfStatement() {
        openTag("ifStatement")

        eat("if")
        eat("(")
        compileExpression()
        eat(")")
        eat("{")
        compileStatements()
        eat("}")

        if (peekValue() == "else") {
            eat("else")
            eat("{")
            compileStatements()
            eat("}")
        }

        closeTag("ifStatement")
    }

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

    private void compileDoStatement() {
        openTag("doStatement")

        eat("do")
        compileSubroutineCall()
        eat(";")

        closeTag("doStatement")
    }

    private void compileReturnStatement() {
        openTag("returnStatement")

        eat("return")

        if (peekValue() != ";") {
            compileExpression()
        }

        eat(";")

        closeTag("returnStatement")
    }

    private void compileExpression() {
        openTag("expression")

        compileTerm()

        while (isOp(peek())) {
            eat()
            compileTerm()
        }

        closeTag("expression")
    }

    private void compileTerm() {
        openTag("term")

        Map<String, String> token = peek()

        if (token == null) {
            throw new RuntimeException("Unexpected end of input inside term")
        }

        if (token.type == "integerConstant" || token.type == "stringConstant") {
            eat()

        } else if (token.type == "keyword" && KEYWORD_CONSTANTS.contains(token.value)) {
            eat()

        } else if (token.value == "(") {
            eat("(")
            compileExpression()
            eat(")")

        } else if (UNARY_OPS.contains(token.value)) {
            eat()
            compileTerm()

        } else if (token.type == "identifier") {
            if (peekValue(1) == "[") {
                eatType("identifier")
                eat("[")
                compileExpression()
                eat("]")

            } else if (peekValue(1) == "(" || peekValue(1) == ".") {
                compileSubroutineCall()

            } else {
                eatType("identifier")
            }

        } else {
            throw new RuntimeException("Invalid term near token ${pos}: ${token}")
        }

        closeTag("term")
    }

    private void compileSubroutineCall() {
        eatType("identifier")

        if (peekValue() == ".") {
            eat(".")
            eatType("identifier")
        }

        eat("(")
        compileExpressionList()
        eat(")")
    }

    private void compileExpressionList() {
        openTag("expressionList")

        if (peekValue() != ")") {
            compileExpression()

            while (peekValue() == ",") {
                eat(",")
                compileExpression()
            }
        }

        closeTag("expressionList")
    }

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

    // -----------------------------
    // Token helpers
    // -----------------------------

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
            throw new RuntimeException("Expected '${expectedValue}' but got '${token.value}' at token index ${pos - 1}")
        }

        writeToken(token)
        return token
    }

    private Map<String, String> eatType(String expectedType) {
        Map<String, String> token = advance()

        if (token.type != expectedType) {
            throw new RuntimeException("Expected token type '${expectedType}' but got '${token.type}' with value '${token.value}' at token index ${pos - 1}")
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
        return token != null &&
                token.type == "symbol" &&
                OPS.contains(token.value)
    }

    // -----------------------------
    // XML writing helpers
    // -----------------------------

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