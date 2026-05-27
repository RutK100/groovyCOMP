static void main(String[] args)
{
        if (args.length == 0) {
            println "Usage: groovy Main.groovy <path_to_directory_or_file>"
            return
        }

        File target = new File(args[0])

        if (target.isDirectory()) {
            // אם זו תיקייה - נעבור על כל קבצי ה-jack
            target.eachFileMatch(~/.*\.jack/) { processFile(it) }
        } else if (target.isFile() && target.name.endsWith(".jack")) {
            // אם זה קובץ בודד
            processFile(target)
        } else {
            println "Error: Invalid file or directory"
        }
    }

    static void processFile(File file)
    {
        // יוצרים נתיב לקובץ ה-XML החדש באותה תיקייה
        String xmlPath = file.absolutePath.replace(".jack", "T1.xml")
        File outputFile = new File(xmlPath)

        println "Translating: ${file.name} -> ${outputFile.name}"

        // כאן נפעיל את ה-Tokenizer שלנו
        Tokenizer tokenizer = new Tokenizer(file, outputFile)
        tokenizer.tokenize()
    }
