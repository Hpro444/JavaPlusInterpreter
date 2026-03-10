package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Init extends Statement {
    private final Statement statement; //  VarDeclaration or Assignment !!!

    public Init(Location location, Statement statement) {
        super(location);
        this.statement = statement;
    }

    public Statement getStatement() {
        return statement;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("Init", () -> {
            statement.prettyPrint(pp);
        });
    }

    @Override
    public String toString() {
        return "Init{" +
                "statement=" + statement +
                ", location=" + getLocation() +
                '}';
    }
}
