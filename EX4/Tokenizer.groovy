class Tokenizer {
    private File sourceFile
    private File outputFile

    Tokenizer(File sourceFile, File outputFile) {
        this.sourceFile = sourceFile
        this.outputFile = outputFile
    }

    void tokenize() {
        JackTokenizer jackTokenizer = new JackTokenizer(sourceFile)

        outputFile.withWriter("UTF-8") { writer ->
            writer.write("<tokens>")
            writer.newLine()

            while (jackTokenizer.hasMoreTokens()) {
                jackTokenizer.advance()

                String type = jackTokenizer.tokenType()
                String value = jackTokenizer.tokenValue()
                String escapedValue = escapeXml(value)

                writer.write("<${type}> ${escapedValue} </${type}>")
                writer.newLine()
            }

            writer.write("</tokens>")
            writer.newLine()
        }
    }

    private String escapeXml(String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
    }
}