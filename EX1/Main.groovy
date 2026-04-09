// Rut Kalimi 326081148
// Isca Sagron 324091214
// class number - 150060.3.5786

import groovy.transform.Field

enum command { PUSH, POP, ADD, SUB, NEG, EQ, GT, LT, AND, OR, NOT, UNKNOWN }

@Field static File outputFile = null
@Field static int labelCounter = 0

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
    outputFile << "D=M-D\n"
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

static def func(File inputFile)
{
    outputFile << inputFile.name << "\n"

    inputFile.eachLine { line ->

        line = line.trim()
        if(line == "" || line.startsWith("//"))
            return

        def parts = line.split()
        def cmd = parts[0]
        def a = parts.size() > 1 ? parts[1] : null
        def b = parts.size() > 2 ? parts[2] : null

        command cmdreal = command.valueOf(cmd.toUpperCase())

        switch (cmdreal)
        {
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

            default:
                println "Unknown command: $cmd"
                break
        }
    }
}

static public void main(String[] args)
{
    String pathString = args[0]
    outputFile = new File(pathString, "Tar1.asm")
    def myFolder = new File(pathString)

    myFolder.eachFile { file ->
        if (file.name.endsWith(".vm"))
            func(file)
    }
}