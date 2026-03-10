package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class IfStatement extends Statement {
    private Expression condition;               // Main if condition
    private StatementList ifStatements;       // Main if block statements
    private StatementList elseStatements;     // else block statements

    public IfStatement(Location location, Expression condition,StatementList ifStatements, StatementList elseStatements) {
        super(location);
        this.condition = condition;
        this.ifStatements = ifStatements;
        this.elseStatements = elseStatements;
    }

    public void prettyPrint(ASTPrettyPrinter astpp){
        astpp.node("ifStatement", () -> {
            astpp.node("Condition", () -> condition.prettyPrint(astpp));
            astpp.node("If branch", () -> ifStatements.prettyPrint(astpp));
            if (elseStatements.getStatements() != null)
                astpp.node("Else branch", () -> elseStatements.prettyPrint(astpp));
        });
    }

}
