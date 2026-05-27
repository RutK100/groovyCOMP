    static void main(String[] args) {
        if (args.length == 0) {
            println "Usage: groovy Main.groovy <path_to_directory_or_file>"
            return
        }

        File target = new File(args[0])

        if (target.isDirectory()) {
            target.listFiles()
                    .findAll { it.isFile() && it.name.endsWith(".jack") }
                    .sort { it.name }
                    .each { processFile(it) }

        } else if (target.isFile() && target.name.endsWith(".jack")) {
            processFile(target)

        } else {
            println "Error: Invalid file or directory"
        }
    }

    static void processFile(File file) {
        String baseName = file.name.substring(0, file.name.length() - ".jack".length())
        File outputFile = new File(file.parentFile, baseName + "T1.xml")

        println "Translating: ${file.name} -> ${outputFile.name}"

        Tokenizer tokenizer = new Tokenizer(file, outputFile)
        tokenizer.tokenize()
    }
