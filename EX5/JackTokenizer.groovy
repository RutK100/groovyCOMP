// JackTokenizer converts Jack source code text into a list of tokens.
class JackTokenizer {
    // All reserved keywords in the Jack language.
    static final Set<String> KEYWORDS = [
            "class", "constructor", "function", "method", "field", "static",
            "var", "int", "char", "boolean", "void", "true", "false",
            "null", "this", "let", "do", "if", "else", "while", "return"
    ] as Set

    // All single-character symbols in the Jack language.
    static final Set<String> SYMBOLS = [
            "{", "}", "(", ")", "[", "]", ".", ",", ";",
            "+", "-", "*", "/", "&", "|", "<", ">", "=", "~"
    ] as Set

    // Stores all tokens extracted from the source file.
    private List<Map<String, String>> tokens = []

    // Points to the next token to be advanced to.
    private int cursor = 0

    // Stores the current token after advance() is called.
    private Map<String, String> currentToken

    // Reads the source file and immediately tokenizes its content.
    JackTokenizer(File sourceFile) {
        String content = sourceFile.getText("UTF-8")
        tokenizeContent(content)
    }

    // Scans the source code character by character and creates token objects.
    private void tokenizeContent(String content) {
        int i = 0

        // Continue scanning until the end of the source content.
        while (i < content.length()) {
            char rawChar = content.charAt(i)
            String current = String.valueOf(rawChar)

            // Skip whitespace characters.
            if (Character.isWhitespace(rawChar)) {
                i++
                continue
            }

            // Detect comments or the division symbol.
            if (current == "/" && i + 1 < content.length()) {
                String next = String.valueOf(content.charAt(i + 1))

                // Skip single-line comments.
                if (next == "/") {
                    i += 2
                    while (i < content.length()
                            && content.charAt(i) != '\n'
                            && content.charAt(i) != '\r') {
                        i++
                    }
                    continue
                }

                // Skip multi-line comments.
                if (next == "*") {
                    i += 2
                    while (i + 1 < content.length()
                            && !(content.charAt(i) == '*' && content.charAt(i + 1) == '/')) {
                        i++
                    }

                    // Move past the closing comment marker if it exists.
                    if (i + 1 < content.length()) {
                        i += 2
                    }

                    continue
                }
            }

            // Detect and collect string constants.
            if (current == "\"") {
                i++
                StringBuilder value = new StringBuilder()

                // Read all characters until the closing quote.
                while (i < content.length() && content.charAt(i) != '"') {
                    value.append(content.charAt(i))
                    i++
                }

                i++

                // Add the string constant token.
                tokens.add([
                        type : "stringConstant",
                        value: value.toString()
                ])

                continue
            }

            // Detect and add symbol tokens.
            if (SYMBOLS.contains(current)) {
                tokens.add([
                        type : "symbol",
                        value: current
                ])

                i++
                continue
            }

            // Detect and collect integer constants.
            if (Character.isDigit(rawChar)) {
                StringBuilder value = new StringBuilder()

                // Read a full sequence of digits.
                while (i < content.length() && Character.isDigit(content.charAt(i))) {
                    value.append(content.charAt(i))
                    i++
                }

                // Add the integer constant token.
                tokens.add([
                        type : "integerConstant",
                        value: value.toString()
                ])

                continue
            }

            // Detect identifiers and keywords.
            if (Character.isLetter(rawChar) || current == "_") {
                StringBuilder value = new StringBuilder()

                // Read a full identifier-like word.
                while (i < content.length()) {
                    char ch = content.charAt(i)

                    if (!(Character.isLetterOrDigit(ch) || ch == '_')) {
                        break
                    }

                    value.append(ch)
                    i++
                }

                String word = value.toString()

                // Add either a keyword token or an identifier token.
                tokens.add([
                        type : KEYWORDS.contains(word) ? "keyword" : "identifier",
                        value: word
                ])

                continue
            }

            // Fail when an unsupported character is found.
            throw new RuntimeException("Unexpected character: '${current}'")
        }
    }

    // Returns true if there are still tokens left to read.
    boolean hasMoreTokens() {
        return cursor < tokens.size()
    }

    // Moves to the next token and stores it as the current token.
    void advance() {
        if (hasMoreTokens()) {
            currentToken = tokens[cursor]
            cursor++
        }
    }

    // Returns the type of the current token.
    String tokenType() {
        return currentToken.type
    }

    // Returns the value of the current token.
    String tokenValue() {
        return currentToken.value
    }

    // Returns the full list of tokens.
    List<Map<String, String>> getTokens() {
        return tokens
    }
}