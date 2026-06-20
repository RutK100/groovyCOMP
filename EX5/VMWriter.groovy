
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

    void writeLabel(String label) {
        writer.write("label ${label}")
        writer.newLine()
    }

    void writeGoto(String label) {
        writer.write("goto ${label}")
        writer.newLine()
    }

    void writeIf(String label) {
        writer.write("if-goto ${label}")
        writer.newLine()
    }

    void writeCall(String name, int numberOfArguments) {
        writer.write("call ${name} ${numberOfArguments}")
        writer.newLine()
    }

    void writeFunction(String name, int numberOfLocals) {
        writer.write("function ${name} ${numberOfLocals}")
        writer.newLine()
    }

    void writeReturn() {
        writer.write("return")
        writer.newLine()
    }

    void close() {
        writer.close()
    }
}
