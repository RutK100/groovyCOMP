class Tokenizer {





    private File sourceFile
    private File outputFile
    private BufferedWriter writer

    // עדכון הקונסטרקטור לקבל שני פרמטרים
    Tokenizer(File sourceFile, File outputFile) {
        this.sourceFile = sourceFile
        this.outputFile = outputFile
        // פותחים BufferedWriter כדי לכתוב לקובץ XML ביעילות
        this.writer = new BufferedWriter(new FileWriter(outputFile))
    }

    void tokenize() {
        println "Starting to tokenize: ${sourceFile.name}"

        // כאן תכתבי את הלוגיקה של הקריאה מהקובץ והכתיבה ל-writer
        // אל תשכחי לסגור את ה-writer בסוף:
        // writer.close()
    }
}
