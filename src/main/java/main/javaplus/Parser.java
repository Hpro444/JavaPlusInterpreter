package main.java.main.javaplus;

import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Lexer;
import JavaPlus.parser.JavaPlusParser;
import JavaPlus.parser.JavaPlusParser.StartContext;
import org.antlr.v4.runtime.*;

public class Parser {
    private final JavaPlus compiler;
    private JavaPlusParser javaPlusParser;

    public Parser(JavaPlus compiler) {
        this.compiler = compiler;
    }

    public StartContext getSyntaxTree(Lexer tokens) {
        CommonTokenStream tokenStream = new CommonTokenStream(tokens);
        javaPlusParser = new JavaPlusParser(tokenStream);
        javaPlusParser.removeErrorListeners();
        javaPlusParser.addErrorListener(compiler.errorListener());
        return javaPlusParser.start();
    }

    // Method to expose the rule names from JavaPlusParser
    public String[] getRuleNames() {
        return javaPlusParser.getRuleNames();
    }
}
