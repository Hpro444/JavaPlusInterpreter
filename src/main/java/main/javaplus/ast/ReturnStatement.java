package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReturnStatement extends Statement {

    private final Expression expression; // The expression to be returned, can be null for void functions.

    public ReturnStatement(Location location, Expression expression) {
        super(location);
        this.expression = expression;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("ReturnStatement", () -> {
            if (expression != null) {
                pp.node("Expression", () -> expression.prettyPrint(pp)); // Print the expression to return
            } else {
                pp.terminal("No expression (void return)"); // Handle void return (no expression)
            }
        });
    }

    @Override
    public String toString() {
        return "ReturnStatement{" +
                "location=" + getLocation() +
                ", expression=" + expression +
                '}';
    }
}
