package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;


@Getter
@Setter
public class DoWhileLoop extends Statement {

    private final Expression condition;
    private final StatementList body;

    public DoWhileLoop(Location location, Expression condition, StatementList body) {
        super(location);
        this.condition = condition;
        this.body = body;
    }


    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("DoWhileLoop", () -> {
            // Print the body of the do-while loop
            pp.node("Body", () -> body.prettyPrint(pp));

            // Print the condition of the do-while loop
            if (condition != null) {
                pp.node("Condition", () -> condition.prettyPrint(pp));
            } else {
                pp.terminal("Condition: null");
            }
        });
    }

    @Override
    public String toString() {
        return "DoWhileLoop{" +
                "location=" + getLocation() +
                ", condition=" + condition +
                ", body=" + body +
                '}';
    }
}
