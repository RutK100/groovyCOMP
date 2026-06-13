// Tokenizer writes token XML output and parsed XML output for Jack source code.
class Tokenizer {
    // The original Jack source file.
    private File sourceFile

    // The XML file that stores the token list.
    private File tokenOutputFile

    // The XML file that stores the parsed syntax tree.
    private File parsedOutputFile

    // Stores all tokens produced by JackTokenizer.
    private List<Map<String, String>> tokens = []

    // Current position in the token list during parsing.
    private int pos = 0

    // Current XML indentation level.
    private int indent = 0

    // Writer used for the parsed XML output file.
    private BufferedWriter writer

    // Keywords that can start a class-level variable declaration.
    private static final Set<String> CLASS_VAR_DEC_START = ["static", "field"] as Set

    // Keywords that can start a subroutine declaration.
    private static final Set<String> SUBROUTINE_DEC_START = ["constructor", "function", "method"] as Set

    // Keywords that can start a statement.
    private static final Set<String> STATEMENT_START = ["let", "if", "while", "do", "return"] as Set

    // Built-in Jack type keywords.
    private static final Set<String> TYPE_KEYWORDS = ["int", "char", "boolean"] as Set

    // Keyword constants allowed inside terms.
    private static final Set<String> KEYWORD_CONSTANTS = ["true", "false", "null", "this"] as Set

    // Binary operators supported in expressions.
    private static final Set<String> OPS = ["+", "-", "*", "/", "&", "|", "<", ">", "="] as Set

    // Unary operators supported in terms.
    private static final Set<String> UNARY_OPS = ["-", "~"] as Set

    // Stores the input and output files used by this tokenizer/parser.
    Tokenizer(File sourceFile, File tokenOutputFile, File parsedOutputFile) {
        this.sourceFile = sourceFile
        this.tokenOutputFile = tokenOutputFile
        this.parsedOutputFile = parsedOutputFile
    }

    // Tokenizes the source file and writes the token XML file.
    void tokenize() {
        JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)
        this.tokens = jackTokenizer.getTokens()

        tokenOutputFile.withWriter("UTF-8") { writer ->
            writer.write("<tokens>")
            writer.newLine()

            // Write each token as an XML element.
            tokens.each { token ->
                writer.write("<${token.type}> ${escapeXml(token.value)} </${token.type}>")
                writer.newLine()
            }

            writer.write("</tokens>")
            writer.newLine()
        }
    }

    // Parses the token list and writes the structured XML parse tree.
    void parse() {
        // Tokenize first if tokens were not already created.
        if (tokens == null || tokens.isEmpty()) {
            JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)
            this.tokens = jackTokenizer.getTokens()
        }

        // Reset parser state before parsing.
        this.pos = 0
        this.indent = 0
        this.writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(parsedOutputFile), "UTF-8"))

        // Start parsing from the top-level class rule.
        compileClass()

        writer.close()
    }

    // -----------------------------
    // Parsing functions
    // -----------------------------

    // Parses a complete Jack class.
    private void compileClass() {
        openTag("class")

        eat("class")
        eatType("identifier")
        eat("{")

        // Parse all class variable declarations.
        while (CLASS_VAR_DEC_START.contains(peekValue())) {
            compileClassVarDec()
        }

        // Parse all subroutine declarations.
        while (SUBROUTINE_DEC_START.contains(peekValue())) {
            compileSubroutineDec()
        }

        eat("}")

        closeTag("class")
    }

    // Parses a static or field variable declaration.
    private void compileClassVarDec() {
        openTag("classVarDec")

        eat() // static | field
        compileType()
        eatType("identifier")

        // Parse additional variable names separated by commas.
        while (peekValue() == ",") {
            eat(",")
            eatType("identifier")
        }

        eat(";")

        closeTag("classVarDec")
    }

    // Parses a constructor, function, or method declaration.
    private void compileSubroutineDec() {
        openTag("subroutineDec")

        eat() // constructor | function | method

        // Parse either void or a return type.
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

    // Parses a comma-separated parameter list.
    private void compileParameterList() {
        openTag("parameterList")

        // Only parse parameters if the next token is a valid type.
        if (isType(peek())) {
            compileType()
            eatType("identifier")

            // Parse additional parameters.
            while (peekValue() == ",") {
                eat(",")
                compileType()
                eatType("identifier")
            }
        }

        closeTag("parameterList")
    }

    // Parses the body of a subroutine.
    private void compileSubroutineBody() {
        openTag("subroutineBody")

        eat("{")

        // Parse all local variable declarations.
        while (peekValue() == "var") {
            compileVarDec()
        }

        // Parse the statements inside the subroutine body.
        compileStatements()

        eat("}")

        closeTag("subroutineBody")
    }

    // Parses a local variable declaration.
    private void compileVarDec() {
        openTag("varDec")

        eat("var")
        compileType()
        eatType("identifier")

        // Parse additional local variable names.
        while (peekValue() == ",") {
            eat(",")
            eatType("identifier")
        }

        eat(";")

        closeTag("varDec")
    }

    // Parses a sequence of statements.
    private void compileStatements() {
        openTag("statements")

        // Continue parsing while the next token starts a statement.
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

    // Parses a let statement.
    private void compileLetStatement() {
        openTag("letStatement")

        eat("let")
        eatType("identifier")

        // Parse array indexing if present.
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

    // Parses an if statement, including an optional else block.
    private void compileIfStatement() {
        openTag("ifStatement")

        eat("if")
        eat("(")
        compileExpression()
        eat(")")
        eat("{")
        compileStatements()
        eat("}")

        // Parse optional else block.
        if (peekValue() == "else") {
            eat("else")
            eat("{")
            compileStatements()
            eat("}")
        }

        closeTag("ifStatement")
    }

    // Parses a while statement.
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

    // Parses a do statement.
    private void compileDoStatement() {
        openTag("doStatement")

        eat("do")
        compileSubroutineCall()
        eat(";")

        closeTag("doStatement")
    }

    // Parses a return statement.
    private void compileReturnStatement() {
        openTag("returnStatement")

        eat("return")

        // Parse a return expression only if one exists.
        if (peekValue() != ";") {
            compileExpression()
        }

        eat(";")

        closeTag("returnStatement")
    }

    // Parses an expression made of terms and binary operators.
    private void compileExpression() {
        openTag("expression")

        compileTerm()

        // Parse additional operator-term pairs.
        while (isOp(peek())) {
            eat()
            compileTerm()
        }

        closeTag("expression")
    }

    // Parses a single term.
    private void compileTerm() {
        openTag("term")

        Map<String, String> token = peek()

        // A term cannot be parsed if the token stream has ended.
        if (token == null) {
            throw new RuntimeException("Unexpected end of input inside term")
        }

        // Parse integer and string constants.
        if (token.type == "integerConstant" || token.type == "stringConstant") {
            eat()

            // Parse keyword constants.
        } else if (token.type == "keyword" && KEYWORD_CONSTANTS.contains(token.value)) {
            eat()

            // Parse parenthesized expressions.
        } else if (token.value == "(") {
            eat("(")
            compileExpression()
            eat(")")

            // Parse unary operator terms.
        } else if (UNARY_OPS.contains(token.value)) {
            eat()
            compileTerm()

            // Parse identifiers, array access, or subroutine calls.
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

    // Parses a subroutine call.
    private void compileSubroutineCall() {
        eatType("identifier")

        // Parse class/object prefix if this is a qualified call.
        if (peekValue() == ".") {
            eat(".")
            eatType("identifier")
        }

        eat("(")
        compileExpressionList()
        eat(")")
    }

    // Parses a comma-separated list of expressions.
    private void compileExpressionList() {
        openTag("expressionList")

        // Parse expressions only if the list is not empty.
        if (peekValue() != ")") {
            compileExpression()

            // Parse additional expressions separated by commas.
            while (peekValue() == ",") {
                eat(",")
                compileExpression()
            }
        }

        closeTag("expressionList")
    }

    // Parses a type, which can be a keyword type or a class name.
    private void compileType() {
        Map<String, String> token = peek()

        // A type is required at this point.
        if (token == null) {
            throw new RuntimeException("Expected type but got end of input")
        }

        // Accept built-in keyword types or user-defined class names.
        if (token.type == "keyword" && TYPE_KEYWORDS.contains(token.value)) {
            eat()
        } else {
            eatType("identifier")
        }
    }

    // -----------------------------
    // Token helpers
    // -----------------------------

    // Returns a token at the current position plus an optional offset.
    private Map<String, String> peek(int offset = 0) {
        int index = pos + offset
        if (index >= tokens.size()) {
            return null
        }
        return tokens[index]
    }

    // Returns the value of a token at the current position plus an optional offset.
    private String peekValue(int offset = 0) {
        Map<String, String> token = peek(offset)
        return token == null ? null : token.value
    }

    // Consumes and returns the current token.
    private Map<String, String> advance() {
        if (pos >= tokens.size()) {
            throw new RuntimeException("Unexpected end of tokens")
        }

        Map<String, String> token = tokens[pos]
        pos++
        return token
    }

    // Consumes a token and optionally checks its expected value.
    private Map<String, String> eat(String expectedValue = null) {
        Map<String, String> token = advance()

        // Validate the token value if an expected value was provided.
        if (expectedValue != null && token.value != expectedValue) {
            throw new RuntimeException("Expected '${expectedValue}' but got '${token.value}' at token index ${pos - 1}")
        }

        writeToken(token)
        return token
    }

    // Consumes a token and checks that it has the expected type.
    private Map<String, String> eatType(String expectedType) {
        Map<String, String> token = advance()

        // Validate the token type.
        if (token.type != expectedType) {
            throw new RuntimeException("Expected token type '${expectedType}' but got '${token.type}' with value '${token.value}' at token index ${pos - 1}")
        }

        writeToken(token)
        return token
    }

    // Checks whether a token can represent a Jack type.
    private boolean isType(Map<String, String> token) {
        if (token == null) {
            return false
        }

        return (token.type == "keyword" && TYPE_KEYWORDS.contains(token.value)) ||
                token.type == "identifier"
    }

    // Checks whether a token is a binary operator.
    private boolean isOp(Map<String, String> token) {
        return token != null &&
                token.type == "symbol" &&
                OPS.contains(token.value)
    }

    // -----------------------------
    // XML writing helpers
    // -----------------------------

    // Writes an opening XML tag and increases indentation.
    private void openTag(String tag) {
        writeLine("<${tag}>")
        indent++
    }

    // Decreases indentation and writes a closing XML tag.
    private void closeTag(String tag) {
        indent--
        writeLine("</${tag}>")
    }

    // Writes a token as an XML element.
    private void writeToken(Map<String, String> token) {
        writeLine("<${token.type}> ${escapeXml(token.value)} </${token.type}>")
    }

    // Writes one indented line to the parsed XML output.
    private void writeLine(String line) {
        writer.write(("  " * indent) + line)
        writer.newLine()
    }

    // Escapes XML special characters in token values.
    private String escapeXml(String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
    }
}