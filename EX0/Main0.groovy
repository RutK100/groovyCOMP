// Rut Kalimi 326081148
// Isca Sagron 324091214
// class number - 150060.3.5786

import groovy.transform.Field

@Field static float countSELL = 0
@Field static float countBUY = 0
@Field static File outputFile = null


static def func(File inputFile )
{
    outputFile << inputFile.name << "\n"
    inputFile.eachLine {line ->
                        def (cmd,a,b,c)=line.split()
                             if (cmd == "buy")
                                    {HandleBuy(a,b as int,c as float)}
                             else if (cmd == "cell")
                                    {HandleSell(a, b as int, c as float) }
                        }

}

static def HandleBuy(String ProductName, int Amount, float Price)
{
    outputFile << "### BUY " << ProductName << "###" << "\n"
    outputFile << Amount*Price << "\n"
    countBUY += Amount*Price
}

static def HandleSell(String ProductName, int Amount, float Price)
{
    outputFile << '$$$ SELL ' << ProductName << '$$$' << "\n"
    outputFile << Amount*Price << "\n"
    countSELL += Amount*Price
}

static public void main(String[] args)
{
    String pathString = args[0]
    outputFile = new File(pathString, "Tar0.asm")
    def myFolder = new File(pathString)

    myFolder.eachFile { file ->  if (file.name[-3..-1] == ".vm") func(file)}

    outputFile << "TOTAL BUY: " << countBUY << "\n"
    outputFile << "TOTAL SELL: " << countSELL << "\n"

    println "TOTAL BUY: $countBUY"
    println "TOTAL SELL: $countSELL"


}
