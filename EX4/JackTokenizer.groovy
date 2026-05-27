class JackTokenizer
{
    static final Set<String> KEYWORDS = [
            "class", "constructor", "function", "method", "field", "static",
            "var", "int", "char", "boolean", "void", "true", "false",
            "null", "this", "let", "do", "if", "else", "while", "return"
    ] as Set

    static final Set<String> SYMBOLS = [
            "{", "}", "(", ")", "[", "]", ".", ",", ";",
            "+", "-", "*", "/", "&", "|", "<", ">", "=", "~"
    ] as Set

    private List<Map<String, String>> tokens = []
    private int cursor = 0
    private Map<String, String> currentToken

    JackTokenizer(File sourceFile)
    {
        String content = sourceFile.getText("UTF-8")
        tokenizeContent(content)
    }

    private void tokenizeContent(String content)
    {
        int i = 0

        while (i < content.length())
        {
            char rawChar = content.charAt(i)
            String current = String.valueOf(rawChar)

            if (Character.isWhitespace(rawChar))
            {
                i++
                continue
            }

            if (current == "/" && i + 1 < content.length())
            {
                String next = String.valueOf(content.charAt(i + 1))

                if (next == "/")
                {
                    i += 2
                    while (i < content.length()
                            && content.charAt(i) != '\n'
                            && content.charAt(i) != '\r') {
                        i++
                    }
                    continue
                }

                if (next == "*") {
                    i += 2

                    while (i + 1 < content.length()
                            && !(content.charAt(i) == '*' && content.charAt(i + 1) == '/')) {
                        i++
                    }

                    if (i + 1 < content.length()) {
                        i += 2
                    }

                    continue
                }
            }

            if (current == "\"") {
                i++
                StringBuilder value = new StringBuilder()

                while (i < content.length() && content.charAt(i) != '"') {
                    value.append(content.charAt(i))
                    i++
                }

                i++

                tokens.add([
                        type : "stringConstant",
                        value: value.toString()
                ])

                continue
            }

            // סימבול
            if (SYMBOLS.contains(current)) {
                tokens.add([
                        type : "symbol",
                        value: current
                ])

                i++
                continue
            }

            // מספר שלם
            if (Character.isDigit(rawChar)) {
                StringBuilder value = new StringBuilder()

                while (i < content.length() && Character.isDigit(content.charAt(i))) {
                    value.append(content.charAt(i))
                    i++
                }

                tokens.add([
                        type : "integerConstant",
                        value: value.toString()
                ])

                continue
            }

            // keyword או identifier
            if (Character.isLetter(rawChar) || current == "_") {
                StringBuilder value = new StringBuilder()

                while (i < content.length()) {
                    char ch = content.charAt(i)

                    if (!(Character.isLetterOrDigit(ch) || ch == '_')) {
                        break
                    }

                    value.append(ch)
                    i++
                }

                String word = value.toString()

                tokens.add([
                        type : KEYWORDS.contains(word) ? "keyword" : "identifier",
                        value: word
                ])

                continue
            }

            throw new RuntimeException("Unexpected character: '${current}'")
        }
    }

    boolean hasMoreTokens() {
        return cursor < tokens.size()
    }

    void advance() {
        if (hasMoreTokens()) {
            currentToken = tokens[cursor]
            cursor++
        }
    }

    String tokenType() {
        return currentToken.type
    }

    String tokenValue() {
        return currentToken.value
    }
}