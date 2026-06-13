class VMWriter {

    private BufferedWriter writer

    VMWriter(File outputFile) {
        writer = outputFile.newWriter()
    }

    void writePush(String segment, int index) {
        writer.write("push ${segment} ${index}")
        writer.newLine()
    }

    void writePop(String segment, int index) {
        writer.write("pop ${segment} ${index}")
        writer.newLine()
    }

    void writeArithmetic(String command) {
        writer.write(command)
        writer.newLine()
    }

    void close() {
        writer.close()
    }
}