// Main class responsible for receiving the input path and starting the translation process.
class Main {

    // Program entry point.
    static void main(String[] args) {
        if (args.length == 0) {
            println "Usage: groovy Main1.groovy <path_to_directory_or_file>"
            return
        }

        File target = new File(args[0])

        if (target.isDirectory()) {
            def jackFiles = target.listFiles()
                    .findAll { it.isFile() && it.name.endsWith(".jack") }
                    .sort { it.name }

            if (jackFiles.isEmpty()) {
                println "No .jack files found in: ${target.absolutePath}"
                return
            }

            jackFiles.each { processFile(it) }

        } else if (target.isFile() && target.name.endsWith(".jack")) {
            processFile(target)

        } else {
            println "Error: Invalid file or directory"
        }
    }

    // Creates output file names and runs tokenization and parsing for one Jack file.
    static void processFile(File file) {
        String baseName = file.name.substring(0, file.name.length() - ".jack".length())

        File tokenOutputFile = new File(file.parentFile, baseName + "T1.xml")
        File parsedOutputFile = new File(file.parentFile, baseName + "1.xml")
        File vmOutputFile = new File(file.parentFile, baseName + ".vm")

        println "Translating: ${file.name} -> ${tokenOutputFile.name}, ${parsedOutputFile.name}, ${vmOutputFile.name}"

        Tokenizer tokenizer = new Tokenizer(file, tokenOutputFile, parsedOutputFile, vmOutputFile)

        tokenizer.tokenize()
        tokenizer.parse()
    }
}
