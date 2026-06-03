// Main class responsible for receiving the input path and starting the translation process.
class Main {
    // Program entry point.
    static void main(String[] args) {
        // Check if the user provided a file or directory path.
        if (args.length == 0) {
            println "Usage: groovy Main.groovy <path_to_directory_or_file>"
            return
        }

        // Create a File object from the first command-line argument.
        File target = new File(args[0])

        // If the target is a directory, process all .jack files inside it.
        if (target.isDirectory()) {
            // Collect only regular files that end with ".jack", then sort them by name.
            def jackFiles = target.listFiles()
                    .findAll { it.isFile() && it.name.endsWith(".jack") }
                    .sort { it.name }

            // Stop if the directory does not contain any .jack files.
            if (jackFiles.isEmpty()) {
                println "No .jack files found in: ${target.absolutePath}"
                return
            }

            // Process each .jack file in the directory.
            jackFiles.each { processFile(it) }

            // If the target is a single .jack file, process only that file.
        } else if (target.isFile() && target.name.endsWith(".jack")) {
            processFile(target)

            // Handle invalid input paths.
        } else {
            println "Error: Invalid file or directory"
        }
    }

    // Creates output file names and runs tokenization and parsing for one Jack file.
    static void processFile(File file) {
        // Remove the ".jack" extension from the file name.
        String baseName = file.name.substring(0, file.name.length() - ".jack".length())

        // Create the token XML output file name.
        File tokenOutputFile = new File(file.parentFile, baseName + "T1.xml")

        // Create the parsed XML output file name.
        File parsedOutputFile = new File(file.parentFile, baseName + "1.xml")

        // Print the translation status.
        println "Translating: ${file.name} -> ${tokenOutputFile.name}, ${parsedOutputFile.name}"

        // Create a Tokenizer object for this file and its outputs.
        Tokenizer tokenizer = new Tokenizer(file, tokenOutputFile, parsedOutputFile)

        // Generate the token XML file.
        tokenizer.tokenize()

        // Generate the parsed XML file.
        tokenizer.parse()
    }
}