package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
@Getter
@Setter
public class WhileLoop extends Statement {

    private final Expression condition;
    private final StatementList body;

    public WhileLoop(Location location, Expression condition, StatementList body) {
        super(location);
        this.condition = condition;
        this.body = body;
    }


    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("WhileLoop", () -> {
            // Print the condition of the while loop
            if (condition != null) {
                pp.node("Condition", () -> condition.prettyPrint(pp));
            } else {
                pp.terminal("Condition: null");
            }

            // Print the body of the while loop
            pp.node("Body", () -> body.prettyPrint(pp));
        });
    }

    @Override
    public String toString() {
        return "WhileLoop{" +
                "location=" + getLocation() +
                ", condition=" + condition +
                ", body=" + body +
                '}';
    }
}
