# groovyCOMP

**A compiler for the Jack programming language, written from scratch in Groovy.**

![Groovy 5](https://img.shields.io/badge/Groovy-5.0-4298B8?logo=apachegroovy&logoColor=white)
![Source language: Jack](https://img.shields.io/badge/source-Jack-2E7D32)
![Target: Hack assembly](https://img.shields.io/badge/target-Hack%20assembly-444)

groovyCOMP takes an object-oriented program written in Jack and translates it, step by step, down to assembly for the Hack computer. Jack and Hack come from the [Nand to Tetris](https://www.nand2tetris.org/) course. There are no parser generators or compiler libraries here: the tokenizer, parser, symbol table and code generators are all handwritten.

```mermaid
flowchart LR
    A["Jack source<br/>.jack"] --> B["Tokenizer"]
    B --> C["Recursive-descent<br/>parser"]
    C --> D["VM code<br/>.vm"]
    D --> E["VM translator"]
    E --> F["Hack assembly<br/>.asm"]
    B -.-> G["Tokens<br/>.xml"]
    C -.-> H["Parse tree<br/>.xml"]
```

## See it work

Follow one line of Jack through the whole compiler:

```java
let i = i + 1;
```

**1. The compiler (`EX5`) turns it into stack operations.** `i` is the first local variable, so the symbol table maps it to `local 0`:

```text
push local 0
push constant 1
add
pop local 0
```

**2. The VM translator (`EX2`) turns each operation into Hack assembly.** This is `add` on its own:

```asm
@SP
AM=M-1    // move the stack pointer down to the top value
D=M       // D = top value
A=A-1     // point at the value below it
M=M+D     // replace it with the sum
```

## Quick start

You need a JDK (11 or later) and [Groovy 5](https://groovy.apache.org/download.html).

```bash
git clone https://github.com/RutK100/groovyCOMP.git
cd groovyCOMP

# Jack -> VM code (also writes the token and parse-tree XML files)
groovy -cp EX5 EX5/Main.groovy EX3

# VM code -> Hack assembly
groovy EX2/Main.groovy EX3
```

`-cp EX5` lets Groovy find the compiler's other classes. Output is written next to the source files. For `EX3/Main.jack` you get:

| File | Contents |
|---|---|
| `MainT1.xml` | The list of tokens |
| `Main1.xml` | The parse tree |
| `Main.vm` | VM code |
| `EX3.asm` | Hack assembly for the whole folder |

To run the program, load the folder of `.vm` files into the VM Emulator from the [Nand to Tetris software suite](https://www.nand2tetris.org/software). It supplies the Jack OS classes the program calls, such as `Screen` and `Keyboard`.

## The demo app

`EX3` is an interactive drawing program written in Jack. Pick a shape, then move, rotate and resize it with the keyboard. When you quit, it shows how many moves and transformations you made.

![A flower and a traffic light, the two shapes in the demo app](docs/shapes.svg)

| Key | Action |
|---|---|
| `A` / `B` | Choose the flower or the traffic light |
| Arrow keys | Move |
| `R` | Rotate by 90° |
| `E` / `S` | Enlarge / shrink |
| `Q` | Quit and show the summary |

## How the project grew

Each folder is one stage of the build, from a first Groovy script to the full compiler.

| Folder | What it does |
|---|---|
| [`EX0`](EX0) | Groovy warm-up: reads files of buy and sell records and totals them |
| [`EX1`](EX1) | VM translator, part 1: arithmetic, logic and memory access |
| [`EX2`](EX2) | VM translator, part 2: adds branching, function calls and startup code |
| [`EX3`](EX3) | The demo app, written in Jack |
| [`EX4`](EX4) | Jack front end: tokenizer and parser, with XML output |
| [`EX5`](EX5) | Full Jack compiler: adds a symbol table and VM code generation |

## Inside the compiler

| File in `EX5` | Role |
|---|---|
| [`Main.groovy`](EX5/Main.groovy) | Finds the `.jack` files and compiles each one |
| [`JackTokenizer.groovy`](EX5/JackTokenizer.groovy) | Splits source text into tokens and skips comments |
| [`Tokenizer.groovy`](EX5/Tokenizer.groovy) | Despite its name, the parser and code generator: one method per grammar rule |
| [`SymbolTable.groovy`](EX5/SymbolTable.groovy) | Tracks the type, kind and index of every variable, in class and subroutine scopes |
| [`VMWriter.groovy`](EX5/VMWriter.groovy) | Writes the VM commands |

A few details worth reading the code for:

- **Parsing and code generation happen in one pass.** The parser emits VM code as it recognises each rule, without building a tree in memory.
- **Objects become plain memory.** A constructor asks `Memory.alloc` for one word per field, and a method receives its object as a hidden first argument.
- **Function calls are built by hand.** `call` saves the caller's return address and four segment pointers on the stack, and `return` restores them.

## Known limitations

- Operators are evaluated left to right with no precedence, as in standard Jack. Use parentheses: `a + (b * c)`.
- `abs_sub`, an extra VM command added to `EX1` and `EX2`, does not yet return the absolute difference.
- The demo app's assembly nearly fills Hack's 32K instruction memory before any OS code is added, so run it from its `.vm` files.

## Authors

**Rut Kalimi** and **Isca Sagron**
