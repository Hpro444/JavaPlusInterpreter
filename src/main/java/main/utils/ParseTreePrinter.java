package main.java.main.utils;

import main.javaplus.Parser;
import JavaPlus.parser.JavaPlusParser.StartContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;
import org.antlr.v4.runtime.ParserRuleContext;

//  prikazuje CST CST CST CST CST CST CST CST CST CST CST CST
public class ParseTreePrinter {

    public static String print(StartContext tree, Parser parser) {
        StringBuilder builder = new StringBuilder();
        print(tree, parser, builder, 0);
        return builder.toString();
    }

    private static void print(ParseTree tree, Parser parser, StringBuilder builder, int level) {
        // Add indentation based on the level in the tree
        for (int i = 0; i < level; i++) {
            builder.append("  ");
        }

        if (tree instanceof TerminalNode) {
            // Handle terminal nodes (tokens)
            TerminalNode terminal = (TerminalNode) tree;
            builder.append("TerminalNode(")
                    .append(terminal.getText())
                    .append(")\n");
        } else if (tree instanceof ParserRuleContext) {
            // Handle non-terminal nodes (rules)
            ParserRuleContext context = (ParserRuleContext) tree;
            int ruleIndex = context.getRuleIndex();

            if (ruleIndex >= 0 && ruleIndex < parser.getRuleNames().length) {
                // Get the rule name from the parser's rule names
                String ruleName = parser.getRuleNames()[ruleIndex];
                builder.append(ruleName)
                        .append(" -> ")
                        .append(tree.getText())
                        .append("\n");
            } else {
                builder.append("UnknownRule -> ")
                        .append(tree.getText())
                        .append("\n");
            }
        } else {
            builder.append("UnknownNodeType -> ")
                    .append(tree.getText())
                    .append("\n");
        }

        // Recursively print each child node with increased indentation
        for (int i = 0; i < tree.getChildCount(); i++) {
            print(tree.getChild(i), parser, builder, level + 1);
        }
    }
}
