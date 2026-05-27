class Main {
    static void main(String[] args) {
        if (args.length == 0) {
            println "Usage: groovy Main.groovy <path_to_directory_or_file>"
            return
        }

        File target = new File(args[0])

        if (target.isDirectory()) {
            target.eachFileMatch(~/.*\.jack/) { processFile(it) }
        } else if (target.isFile() && target.name.endsWith(".jack")) {
            processFile(target)
        } else {
            println "Error: Invalid file or directory"
        }
    }

    static void processFile(File file) {
        // תיקון שם הקובץ ל-xxxT.xml לפי ההנחיות
        String xmlPath = file.absolutePath.replace(".jack", "T1.xml")
        File outputFile = new File(xmlPath)

        println "Translating: ${file.name} -> ${outputFile.name}"

        // יצירת Tokenizer והרצה
        Tokenizer tokenizer = new Tokenizer(file, outputFile)
        tokenizer.tokenize()
    }
}