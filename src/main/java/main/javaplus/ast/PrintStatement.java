package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class PrintStatement extends Statement{
    private List<Expression> expressions;

    public PrintStatement(Location location, List<Expression> expressions) {
        super(location);
        this.expressions = expressions;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("PrintStatement", () -> {
            pp.node("Expressions", () -> {
                for (int i = 0; i < expressions.size(); i++) {
                    int finalI = i;
                    pp.node("Expression " + (i + 1), () -> {
                        expressions.get(finalI).prettyPrint(pp); // Pretty print each expression
                    });
                }
            });
        });
    }

}
