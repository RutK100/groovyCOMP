class Tokenizer {
    private File sourceFile
    private File outputFile
    private BufferedWriter writer

    Tokenizer(File sourceFile, File outputFile) {
        this.sourceFile = sourceFile
        this.outputFile = outputFile
        this.writer = new BufferedWriter(new FileWriter(outputFile))
    }

    void tokenize() {
        JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)

        writer.write("<tokens>")
        writer.newLine()

        while (jackTokenizer.hasMoreTokens()) {
            jackTokenizer.advance()
            String type = jackTokenizer.tokenType()
            String value = jackTokenizer.tokenValue()

            // טיפול בתווים מיוחדים ל-XML
            String escapedValue = escapeXml(value)

            writer.write("<${type}> ${escapedValue} </${type}>")
            writer.newLine()
        }

        writer.write("</tokens>")
        writer.close()
    }

    private String escapeXml(String input) {
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
    }
}