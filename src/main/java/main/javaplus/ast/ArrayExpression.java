package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Setter
@Getter
public class ArrayExpression extends Expression {

    private final VariableInformation variableInformation;
    private final List<Expression> indices;

    public ArrayExpression(Location location, VariableInformation variableInformation, List<Expression> indices) {
        super(location);
        this.variableInformation = variableInformation;
        this.indices = indices;
    }



    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("ArrayAccess", () -> {
            pp.node("variableInformation: ", () -> variableInformation.prettyPrint(pp));
            pp.node("Indices", () -> {
                for (Expression index : indices) {
                    index.prettyPrint(pp);
                }
            });
        });
    }

    @Override
    public String toString() {
        return "ArrayAccess{" +
                "variableInformation='" + variableInformation + '\'' +
                ", indices=" + indices +
                ", location=" + getLocation() +
                '}';
    }


    public VariableInformation getVariableInformation() {
        return variableInformation;
    }
}
