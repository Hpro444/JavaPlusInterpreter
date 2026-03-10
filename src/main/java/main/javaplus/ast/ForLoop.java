package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ForLoop extends Statement {

    private final Statement initialization;
    private final Expression condition;
    private final Statement update;
    private final StatementList body;

    public ForLoop(Location location, Statement initialization, Expression condition, Statement update, StatementList body) {
        super(location);
        this.initialization = initialization;
        this.condition = condition;
        this.update = update;
        this.body = body;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("ForLoop", () -> {
            // Print the initialization part of the loop
            if (initialization != null) {
                pp.node("Initialization", () -> initialization.prettyPrint(pp));
            } else {
                pp.terminal("Initialization: null");
            }

            // Print the condition of the loop
            if (condition != null) {
                pp.node("Condition", () -> condition.prettyPrint(pp));
            } else {
                pp.terminal("Condition: null");
            }

            // Print the update part of the loop
            if (update != null) {
                pp.node("Update", () -> update.prettyPrint(pp));
            } else {
                pp.terminal("Update: null");
            }

            // Print the body of the loop
            pp.node("Body", () ->body.prettyPrint(pp));
        });
    }

    @Override
    public String toString() {
        return "ForLoop{" +
                "location=" + getLocation() +
                ", initialization=" + initialization +
                ", condition=" + condition +
                ", update=" + update +
                ", body=" + body +
                '}';
    }
}
