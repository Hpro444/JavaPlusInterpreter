package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VarDeclaration extends Statement {

    private VariableInformation variable;
    private ArrayDeclaration arrayDeclaration; // Array dimensions (if it's an array)

    private Expression initializer;

    public VarDeclaration(Location location, VariableInformation variable, ArrayDeclaration arrayDeclaration) {
        super(location);
        this.variable = variable;
        this.arrayDeclaration = arrayDeclaration;
        if(arrayDeclaration != null)
            variable.setDimension(arrayDeclaration.getDimensions().stream().map(expression -> (NumberInformation)expression).toList());
    }


    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("VariableDeclaration", () -> {
            if (arrayDeclaration != null) {
                pp.node("ArrayDeclaration", () -> arrayDeclaration.prettyPrint(pp));
            }
            if (initializer != null) {
                pp.node("Initializer", () -> initializer.prettyPrint(pp));
            }
        });
    }

    @Override
    public String toString() {
        return "VarDeclaration{" +
                "variable='" + variable + '\'' +
                ", arrayDeclaration=" + arrayDeclaration +
                ", initializer=" + initializer +
                ", location=" + getLocation() +
                '}';
    }
}


/*
Example print:

VariableDeclaration {
    Type: num;
    Name: x;
    Initializer {
        Addition {
            Number: 5;
            Number: 3;
        }
    }
}
 */