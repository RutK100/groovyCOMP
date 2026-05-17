// Rut Kalimi 326081148
// Isca Sagron 324091214
// class number - 150060.3.5786

import groovy.transform.Field

enum command { PUSH, POP, ADD, SUB, NEG, EQ, GT, LT, AND, OR, NOT, UNKNOWN, ABS_SUB,
LABEL, GOTO, IF_GOTO, FUNCTION,RETURN,CALL }

@Field static File outputFile = null
@Field static int labelCounter = 0
@Field static String currentFileName = ""

static def HandleAdd()
{
    outputFile << "@SP\n" //A=SP
    outputFile << "AM=M-1\n" //M,A= SP-1
    outputFile << "D=M\n" //d=sp-1
    outputFile << "A=A-1\n"//A=sp-2
    outputFile << "M=M+D\n"//אני שמה בראמ במקום הA שזה SP-2 את החיבור של M (SP-2) ואת D )SP-1)
}

static def HandleSub()
{
    outputFile << "@SP\n"
    outputFile << "AM=M-1\n"
    outputFile << "D=M\n"
    outputFile << "A=A-1\n"
    outputFile << "M=M-D\n"
}

static def HandleNeg()
{
    outputFile << "@SP\n" //a=0 כי בראמ במקום האפס יש את הכתובת שעליה מצביע הסטאק פויינטר
    outputFile << "A=M-1\n" //ראם במקום הכתובת פחות 1 מביא אותנו לערך הכי עליון שנמצא במחסנית
    outputFile << "M=-M\n"
}

static def HandleAnd()
{
    outputFile << "@SP\n"
    outputFile << "AM=M-1\n"
    outputFile << "D=M\n"
    outputFile << "A=A-1\n"
    outputFile << "M=M&D\n"
}

static def HandleOr()
{
    outputFile << "@SP\n"
    outputFile << "AM=M-1\n"
    outputFile << "D=M\n"
    outputFile << "A=A-1\n"
    outputFile << "M=M|D\n"
}

static def HandleNot()
{
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
    outputFile << "M=!M\n"
}

static def HandleEq()
{
    def labelTrue = "EQ_TRUE${labelCounter}"
    def labelEnd = "EQ_END${labelCounter}"
    labelCounter++

    outputFile << "@SP\n"
    outputFile << "AM=M-1\n"
    outputFile << "D=M\n"
    outputFile << "A=A-1\n"
    outputFile << "D=M-D\n"   // D = x-y
    outputFile << "@${labelTrue}\n"
    outputFile << "D;JEQ\n"
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
    outputFile << "M=0\n"
    outputFile << "@${labelEnd}\n"
    outputFile << "0;JMP\n"

    outputFile << "(${labelTrue})\n"
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
    outputFile << "M=-1\n"
    outputFile << "(${labelEnd})\n"
}

static def HandleGt()
{
    def labelTrue = "GT_TRUE${labelCounter}"
    def labelEnd = "GT_END${labelCounter}"
    labelCounter++

    outputFile << "@SP\n"
    outputFile << "AM=M-1\n"
    outputFile << "D=M\n"
    outputFile << "A=A-1\n"
    outputFile << "D=M-D\n"
    outputFile << "@${labelTrue}\n"
    outputFile << "D;JGT\n"
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
    outputFile << "M=0\n"
    outputFile << "@${labelEnd}\n"
    outputFile << "0;JMP\n"
    outputFile << "(${labelTrue})\n"
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
    outputFile << "M=-1\n"
    outputFile << "(${labelEnd})\n"
}

static def HandleLt()
{
    def labelTrue = "LT_TRUE${labelCounter}"
    def labelEnd = "LT_END${labelCounter}"
    labelCounter++

    outputFile << "@SP\n"
    outputFile << "AM=M-1\n"
    outputFile << "D=M\n"
    outputFile << "A=A-1\n"
    outputFile << "D=M-D\n"
    outputFile << "@${labelTrue}\n"
    outputFile << "D;JLT\n"
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
    outputFile << "M=0\n"
    outputFile << "@${labelEnd}\n"
    outputFile << "0;JMP\n"
    outputFile << "(${labelTrue})\n"
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
    outputFile << "M=-1\n"
    outputFile << "(${labelEnd})\n"
}

static def PushDToStack()
{
    outputFile << "@SP\n"
    outputFile << "A=M\n"
    outputFile << "M=D\n"
    outputFile << "@SP\n"
    outputFile << "M=M+1\n"
}

//בחינה על תרגיל 1
static def HandleAbs_sub()
{
    def labelPos = "ABS_SUB_POS${labelCounter}"
    def labelEnd = "ABS_SUB_END${labelCounter}"
    labelCounter++

    outputFile << "@SP\n"
    outputFile << "AM=M-1\n"
    outputFile << "D=M\n"
    outputFile << "A=A-1\n"
    outputFile << "M=M-D\n"

    outputFile << "@${labelPos}\n"
    outputFile << "D;JGE\n"
    outputFile << "D=-D\n"
    outputFile << "(${labelPos})\n"
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
    outputFile << "M=D\n"
    outputFile << "(${labelEnd})\n"
}

static def nextcode_PUSH(String baseSymbol, int index)
{
    outputFile << "@${baseSymbol}\n"
    outputFile << "D=M\n"
    outputFile << "@${index}\n"
    outputFile << "A=D+A\n"
    outputFile << "D=M\n"
    PushDToStack()
}

static def nextcode_POP(String baseSymbol, int index)
{
    outputFile << "@${baseSymbol}\n"
    outputFile << "D=M\n"
    outputFile << "@${index}\n"
    outputFile << "D=D+A\n"
    outputFile << "@R13\n"
    outputFile << "M=D\n"
    outputFile << "@SP\n"
    outputFile << "AM=M-1\n"
    outputFile << "D=M\n"
    outputFile << "@R13\n"
    outputFile << "A=M\n"
    outputFile << "M=D\n"
}

static def HandlePush(String segment, int index)
{
    switch (segment)
    {
        case "constant":
            outputFile << "@${index}\n"
            outputFile << "D=A\n"
            PushDToStack()
            break

        case "local":
            nextcode_PUSH("LCL", index)
            break

        case "argument":
            nextcode_PUSH("ARG", index)
            break

        case "this":
            nextcode_PUSH("THIS", index)
            break

        case "that":
            nextcode_PUSH("THAT", index)
            break

        case "temp":
            outputFile << "@${5 + index}\n"
            outputFile << "D=M\n"
            PushDToStack()
            break

        case "pointer":
            if (index == 0)
                outputFile << "@THIS\n"
            else if (index == 1)
                outputFile << "@THAT\n"
            else
                throw new RuntimeException("pointer index must be 0 or 1")

            outputFile << "D=M\n"
            PushDToStack()
            break

        case "static":
            outputFile << "@${currentFileName}.${index}\n"
            outputFile << "D=M\n"
            PushDToStack()
            break

        default:
            throw new RuntimeException("Unknown push segment: ${segment}")
    }
}

static def HandlePop(String segment, int index)
{
    switch (segment)
    {
        case "local":
            nextcode_POP("LCL", index)
            break

        case "argument":
            nextcode_POP("ARG", index)
            break

        case "this":
            nextcode_POP("THIS", index)
            break

        case "that":
            nextcode_POP("THAT", index)
            break

        case "temp":
            outputFile << "@SP\n"
            outputFile << "AM=M-1\n"
            outputFile << "D=M\n"
            outputFile << "@${5 + index}\n"
            outputFile << "M=D\n"
            break

        case "pointer":
            outputFile << "@SP\n"
            outputFile << "AM=M-1\n"
            outputFile << "D=M\n"

            if (index == 0)
                outputFile << "@THIS\n"
            else if (index == 1)
                outputFile << "@THAT\n"
            else
                throw new RuntimeException("pointer index must be 0 or 1")

            outputFile << "M=D\n"
            break

        case "static":
            outputFile << "@SP\n"
            outputFile << "AM=M-1\n"
            outputFile << "D=M\n"
            outputFile << "@${currentFileName}.${index}\n"
            outputFile << "M=D\n"
            break

        case "constant":
            throw new RuntimeException("Cannot pop to constant segment")

        default:
            throw new RuntimeException("Unknown pop segment: ${segment}")
    }
}

//-------------------------------------------תרגיל 2 ----------------
static def HandleLabel(String namefile, String a)
{
    String totalLabelName = "$namefile.$a"
    outputFile << "($totalLabelName)\n"
}

static def HandleGoto(String namefile, String a)
{
    String totalLabelName = "$namefile.$a"
    outputFile << "@${totalLabelName}\n"
    outputFile << "0;JMP\n"

}
static def HandleIF_GOTO(String namefile, String label)
{
    String totalLabelName = "$namefile.$label"
    outputFile << "@SP\n"
    outputFile << "AM=M-1\n" // הורדת SP ושליפת הכתובת
    outputFile << "D=M\n"    // קבלת הערך מראש המחסנית
    outputFile << "@${totalLabelName}\n"
    outputFile << "D;JNE\n"   // קפיצה אם D != 0

}

static def HandleFUNCTION(String namefile, String funcName, int k)
{      // 1. הגדרת התווית של הפונקציה
    outputFile << "(${funcName})\n"

    // 2. אתחול k משתנים מקומיים ל-0
    k.times {HandlePush("constant", 0)}
}
static def HandleRETURN()
{
    // R13 = FRAME = LCL
    outputFile << "@LCL\nD=M\n@R13\nM=D\n"

    // R14 = RET = *(FRAME - 5)
    outputFile << "@5\nA=D-A\nD=M\n@R14\nM=D\n"

    // *ARG = pop() - העברת ערך ההחזרה למקום של הארגומנט הראשון
    outputFile << "@SP\nAM=M-1\nD=M\n@ARG\nA=M\nM=D\n"

    // SP = ARG + 1
    outputFile << "@ARG\nD=M+1\n@SP\nM=D\n"

    // שחזור סגמנטים (בסדר הפוך מהדחיפה)
    def segments = ["THAT", "THIS", "ARG", "LCL"]
    segments.eachWithIndex { seg, i -> outputFile << "@R13\nD=M\n@${i + 1}\nA=D-A\nD=M\n@${seg}\nM=D\n"}

    // goto RET
    outputFile << "@R14\nA=M\n0;JMP\n"
}
static def HandleCall(String funcName, int n)
{
    String returnAddress = "${funcName}.ReturnAddress${labelCounter}"
    labelCounter++

    // 1. push returnAddress
    outputFile << "@${returnAddress}\n"
    outputFile << "D=A\n"
    PushDToStack()

    // 2. push LCL, ARG, THIS, THAT
    def segmentsToSave = ["LCL", "ARG", "THIS", "THAT"]
    segmentsToSave.each { seg ->
        outputFile << "@${seg}\n"
        outputFile << "D=M\n"
        PushDToStack()
    }

    // 3. ARG = SP - n - 5
    outputFile << "@SP\n"
    outputFile << "D=M\n"
    outputFile << "@${n}\n"
    outputFile << "D=D-A\n"
    outputFile << "@5\n"
    outputFile << "D=D-A\n"
    outputFile << "@ARG\n"
    outputFile << "M=D\n"

    // 4. LCL = SP
    outputFile << "@SP\n"
    outputFile << "D=M\n"
    outputFile << "@LCL\n"
    outputFile << "M=D\n"

    // 5. goto f (הפונקציה f)
    outputFile << "@${funcName}\n"
    outputFile << "0;JMP\n"

    // 6. (returnAddress)
    outputFile << "(${returnAddress})\n"
}

//--------------------------------------------------------------------

static def func(File inputFile, String namefile)
{
    currentFileName = inputFile.name[0..inputFile.name.lastIndexOf('.') - 1]
    outputFile << "// ${inputFile.name}\n"

    inputFile.eachLine { line ->

        line = line.split("//")[0].trim()
        if(line == "")
            return

        def parts = line.split()
        def cmd = parts[0]
        def a = parts.size() > 1 ? parts[1] : null
        def b = parts.size() > 2 ? parts[2] : null

        command cmdreal = command.valueOf(cmd.toUpperCase().replace("-", "_"))

        switch (cmdreal)
        {

//---------- תר 1 -------------------
            case command.PUSH:
                HandlePush(a, b as int)
                break

            case command.POP:
                HandlePop(a, b as int)
                break

            case command.ADD:
                HandleAdd()
                break

            case command.SUB:
                HandleSub()
                break

            case command.NEG:
                HandleNeg()
                break

            case command.EQ:
                HandleEq()
                break

            case command.GT:
                HandleGt()
                break

            case command.LT:
                HandleLt()
                break

            case command.AND:
                HandleAnd()
                break

            case command.OR:
                HandleOr()
                break

            case command.NOT:
                HandleNot()
                break
//----------הגנה תר 1 -------------------
            case command.ABS_SUB:
                HandleAbs_sub()
                break

//---------- תר 2 -------------------

            case command.LABEL:
                HandleLabel(namefile, a)
                break

            case command.GOTO:
                HandleGoto(namefile, a)
                break

            case command.IF_GOTO:
                HandleIF_GOTO(namefile, a)
                break

            case command.FUNCTION:
                HandleFUNCTION(namefile, a, b as int)
                break

            case command.CALL:
                HandleCall(a, b as int)
                break

            case command.RETURN:
                HandleRETURN()
                break

            default:
                println "Unknown command: $cmd"
                break

        }
    }
}




if (args.length == 0)
{
    println "No folder path was given"
    return
}

String pathString = args[0]
File myFolder = new File(pathString)

println "Input folder: ${myFolder.absolutePath}"

if (!myFolder.exists() || !myFolder.isDirectory())
{
    println "ERROR: path is not a folder"
    return
}

def vmFiles = myFolder.listFiles().findAll { file ->
    file.name.endsWith(".vm")
}

println "VM files found: ${vmFiles.size()}"
vmFiles.each { file ->
    println "Found: ${file.name}"
}

if (vmFiles.size() == 0)
{
    println "ERROR: no .vm files in this folder"
    return
}

outputFile = new File(myFolder, "${myFolder.name}.asm")
outputFile.text = ""

boolean needBootstrap = vmFiles.any { it.name == "Sys.vm" }

if (needBootstrap) {
    writeBootstrap()
}


vmFiles.each { file ->
    outputFile << "\n// --- Translation of ${file.name} ---\n"
    String namef = file.name.replace(".vm", "")
    func(file, namef)
}

println "Created asm file: ${outputFile.absolutePath}"
println "Output size: ${outputFile.length()} bytes"
static void writeBootstrap() {
    // אתחול ה-SP ל-256
    outputFile << """
@256
D=A
@SP
M=D
""".stripIndent()

    // קריאה ל-Sys.init
    HandleCall("Sys.init", 0)
}