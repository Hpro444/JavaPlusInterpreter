package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
// num andrija[5][5][i+6]
public class ArrayDeclaration extends Tree {

    // TODO, maybe a bit stupid
    private final List<Expression> dimensions;
    private final int numberOfDimensions;

    public ArrayDeclaration(Location location, List<Expression> dimensions) {
        super(location);
        this.dimensions = dimensions;
        this.numberOfDimensions = dimensions.size();
    }

    public List<Expression> getDimensions() {
        return dimensions;
    }

    public int getNumberOfDimensions() {
        return numberOfDimensions;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("ArrayDeclaration", () -> {
            pp.terminal("Number of Dimensions: " + numberOfDimensions);
            pp.node("Dimensions", () -> {
                for (Expression dim : dimensions) {
                    dim.prettyPrint(pp);
                }
            });
        });
    }

    @Override
    public String toString() {
        return "ArrayDeclaration{" +
                "dimensions=" + dimensions +
                ", numberOfDimensions=" + numberOfDimensions +
                ", location=" + getLocation() +
                '}';
    }
}
