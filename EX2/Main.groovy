// Rut Kalimi 326081148
// Isca Sagron 324091214
// class number - 150060.3.5786

import groovy.transform.Field

enum command { PUSH, POP, ADD, SUB, NEG, EQ, GT, LT, AND, OR, NOT, UNKNOWN, ABS_SUB,LABEL, GOTO, IF_GOTO, FUNCTION,RETURN,CALL }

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
    outputFile << "@SP\n"
    outputFile << "A=M-1\n"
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

static def HandleIF_GOTO()
{
    outputFile << "@SP\n"
    outputFile << "AM=M-1"
    outputFile << "D=M"
    outputFile << "D;JME"
}

static def HandleFUNCTION(String namefile,String a, int size)
{
    HandleLabel(namefile, a)
    for (int i=size; i>0; size--)
        HandlePush("constant",0)
}

static def HandleRETURN()
{

    """
1. לקחת את הערך שהפונקציה מחזירה.
2. לשים אותו במקום של argument 0 של הפונקציה הנוכחית.
3. להזיז את SP למקום הנכון.
4. לשחזר THAT, THIS, ARG, LCL.
5. לקפוץ ל־return address.
"""
    outputFile << "pop argument 0\n"
    outputFile << "@SP\n"
    for (int i=size; i>0; size--)
        HandlePush("constant",0)
    outputFile <<




}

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

        command cmdreal = command.valueOf(cmd.toUpperCase())

        switch (cmdreal)
        {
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

            case command.ABS_SUB:
                HandleAbs_sub()
                break
            default:
                println "Unknown command: $cmd"
                break
            case command.LABEL:
                HandleLabel(namefile,a)

        }
    }
}

static public void main(String[] args)
{
    if (args.length == 0) return
    String pathString = args[0]

    def myFolder = new File(pathString)
    boolean flag=false

    myFolder.eachFile { file ->
        if (file.name.endsWith(".vm"))
        {
            if(!flag)
                {
                    outputFile.text = writeBootstrap()
                    //בפעם הראשונה יצירת קובץ היעד
                    outputFile = new File(pathString, "$myFolder.name"+".asm")
                }
            flag=true
            outputFile.append("\n// --- Translation of ${file.name} ---\n")
            String namef = file.name.replace(".vm","")
            outputFile.append(func(file,namef))
        }
    }
}

static String writeBootstrap() {
    // אתחול ה-SP
    String asm = """
        @256
        D=A
        @SP
        M=D
    """.stripIndent()

    // הוספת האסמבלי של הקריאה ל-Sys.init על ידי שימוש בפונקציה הקיימת שלך
    asm += writeCall("Sys.init", 0)

    return asm
}