package main.java.main;

import JavaPlus.parser.JavaPlusParser;
import main.compiler.Compiler;
import main.javaplus.JavaPlus;
import main.javaplus.Parser;
import main.javaplus.Scanner;
import main.javaplus.TypeCheck;
import main.javaplus.ast.ASTPrettyPrinter;
import main.javaplus.ast.CSTtoASTConverter;
import main.javaplus.ast.StatementList;
import main.vm.VM;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Lexer;
import main.utils.ParseTreePrinter;

import java.io.*;

public class Main {
    private static final JavaPlus javaPlus = new JavaPlus();
    static boolean hadError = false;
    static boolean hadRuntimeError = false;
    private static final Compiler compiler = new Compiler(javaPlus);
    private static final VM vm = new VM(javaPlus);

    public static void main(String[] args) throws IOException {
//        java.util.Scanner scanner = new java.util.Scanner(System.in);

//        System.out.println("Enter 1 to read from standard input or 2 to read from a file:");
//        int choice = scanner.nextInt();
//        scanner.nextLine(); // Consume the newline character
//        if(choice == 1){
//            runPrompt();
//        }
//        else{
//            System.out.println("Enter the file path:");
//            String filePath = scanner.nextLine();
//        runFile("src/main/java/main/testing/testcode1.txt");
//        runFile("src/main/java/main/testing/testcode2.txt");
//        runFile("src/main/java/main/testing/testcode3.txt");
//        runFile("src/main/java/main/testing/testcode4.txt");
//        runFile("src/main/java/main/testing/testcode5.txt");
//        runFile("src/main/java/main/testing/testcode6.txt");
//        runFile("src/main/java/main/testing/testcode7.txt");
//        runFile("src/main/java/main/testing/testcode8.txt");
//        runFile("src/main/java/main/testing/testcode9.txt");
//        runFile("src/main/java/main/testing/testcode10.txt");
        runFile("src/main/java/main/testing/testcode11.txt");


//            runFile("C:\\Users\\Windows11\\Desktop\\raf\\Semestar 5\\Programski prevodioci\\projekat_prevodioci\\src\\main\\java\\testcode.txt");
//        }
    }

    private static void runFile(String path) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append(System.lineSeparator()).append('\n');
            }
            run(CharStreams.fromString(content.toString()));
        }

        if (hadError) System.exit(65);
        if (hadRuntimeError) System.exit(70);
    }

    private static void runPrompt() throws IOException {
        InputStreamReader input = new InputStreamReader(System.in);
        BufferedReader reader = new BufferedReader(input);

        while (true) {
            System.out.print("> ");
            String line = reader.readLine();

            if (line == null || line.equalsIgnoreCase("exit")) {
                break;
            }

            run(CharStreams.fromString(line));
            hadError = false;
        }
    }

    // ANTLR generise JavaPlusLexer && JavaPlusParser

    public static void run(CharStream source) {
        /// 1) Leksicka analiza, analizira string koji sam poslao (stream char)
        // Napravili smo niz tokena pomocu lexera (antlerovog)
        Scanner scanner = new Scanner(javaPlus);
        Lexer tokens = scanner.getTokens(source);
        if (javaPlus.hadError()) return;


        ///  2) Parser stage, produce CST
        // Ovde se sad desava sintaksna analiza, prvo startujemo JavaPlusParser,
        // a onda mu prosledimo tokene napravljene tokom leksicke analize, da bi napravio CST
        // START CONTEXT je koren cvor CST-a
        Parser parser = new Parser(javaPlus);     // parser
        JavaPlusParser.StartContext tree = parser.getSyntaxTree(tokens);
        if (javaPlus.hadError()) return;
        System.out.println("\nCST Syntax tree: " + ParseTreePrinter.print(tree, parser));


        ///  3) Converst CST -> AST
        var program = (StatementList) tree.accept(new CSTtoASTConverter(javaPlus));
        if (javaPlus.hadError()) return;

        // opcionalno printam AST
        var pp = new ASTPrettyPrinter(System.out);
        program.prettyPrint(pp);



        ///  4) Typecheck AST
        TypeCheck typeCheck = new TypeCheck(javaPlus);
        System.out.println("tAST:");
        typeCheck.typecheck(program);
        program.prettyPrint(pp);
        if (javaPlus.hadError()) return;


        ///  5) Compile: AST -> Bytecode (Blob)
        var bytecode = compiler.compileInput(program);
        javaPlus.dumpNewAssembly(System.out, bytecode);  // (optional) instructions to text form
        assert !javaPlus.hadError();    // The compiler cannot emit errors.


        ///  6) Run Bytecode on the VM
        vm.run(bytecode);
    }

}
