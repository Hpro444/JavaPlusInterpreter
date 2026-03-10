# JavaPlus Interpreter Suite

A compact compiler toolchain for the JavaPlus language, spanning lexing, parsing, type checking, bytecode generation, and a small stack-based VM. The project uses an ANTLR4 grammar (`JavaPlus.g4`) to synthesize the CST, hand-translates it into an AST, verifies types, then emits `Blob`s that the embedded VM executes.

## Highlights

- **ANTLR-powered front-end**: `scanner`, `parser`, and `JavaPlusParser.StartContext` handle tokenizing and CST generation.
- **AST pipeline**: `CSTtoASTConverter`, `ASTPrettyPrinter`, and `TypeCheck` give you a human-readable tree plus static guarantees.
- **Custom compiler and VM**: `Compiler` lowers ASTs into `Blob` bytecode, which `VM` executes while tracking functions, upvalues, and runtime values.
- **Example programs**: `src/main/java/main/testing/testcode*.txt` showcase language constructs, control flow, and printing.

## Getting started

1. Install Java 22 (JDK) and Maven 3.6+.
2. Clone this repository and build the project to generate sources and compile everything.

```powershell
mvn clean package
```

### Running the interpreter

After building, run the `main.Main` entry point with the generated classes and dependency libs. The project currently reads the bundled test program (`testcode11.txt`) by default.

```powershell
java -cp "target/classes;target/libs/*" main.Main
```

If you want to try other inputs, update `Main.runFile(...)` to point to any valid `testing/*.txt` file or wire in a CLI prompt via `runPrompt()`.

## Project structure

- `src/main/antlr4/JavaPlus/JavaPlus.g4`: ANTLR grammar that defines JavaPlus syntax.
- `src/main/java/main/javaplus`: Scanner, parser adapter, type checker, and AST helper classes.
- `src/main/java/main/compiler`: Compiler that translates ASTs into `Blob`s.
- `src/main/java/main/vm`: Stack-based VM, instruction set, and runtime values.
- `src/main/java/main/testing`: Sample programs you can execute straight from `Main`.

## Testing ideas

- Extend or tweak `testing/testcode*.txt`, rebuild, and run via the interpreter to verify parser/VM behavior.
- Use `ASTPrettyPrinter` output to sanity-check the conversion from CST to AST after modifying the grammar.

## Next steps

1. Add CLI argument parsing to `Main` for selecting mode/files.
2. Introduce automated tests (unit or integration) that compare expected output for each sample program.
3. Expand the VM with tracing/logging helpers, then capture those logs in CI to guard regressions.

