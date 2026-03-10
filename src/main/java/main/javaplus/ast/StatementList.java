package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class StatementList extends Statement {
    private List<Statement> statements;

    public StatementList(Location location, List<Statement> statements) {
        super(location);
        this.statements = statements;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("statements", () -> statements.forEach (x -> x.prettyPrint(pp)));
    }
}