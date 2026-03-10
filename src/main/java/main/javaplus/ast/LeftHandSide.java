package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class LeftHandSide extends Tree{
    //TODO:NEEDS CHANGING
    // TODO: actually, we dont even use this anymore?? we dont even need it, this is MEDIATOR class, we do everything in 'visit LeftHandSide'
    private String variableName;
    private List<Expression> arrayDimensions;

    public LeftHandSide(Location location, String variableName, List<Expression> arrayDimensions) {
        super(location);
        this.variableName = variableName;
        this.arrayDimensions = arrayDimensions;
    }

    // Check if it is an array
    public boolean isArray() {
        return arrayDimensions != null;
    }

    // Getter for variable name
    public String getVariableName() {
        return variableName;
    }

    // Getter for array dimensions
    public List<Expression> getArrayDimensions() {
        return arrayDimensions;
    }

    @Override
    public String toString() {
        if (isArray()) {
            return "Array: " + variableName + " Dimensions: " + arrayDimensions;
        } else {
            return "Variable: " + variableName;
        }
    }

    public void setVariableName(String variableName) {
        this.variableName = variableName;
    }

    public void setArrayDimensions(List<Expression> arrayDimensions) {
        this.arrayDimensions = arrayDimensions;
    }

//    @Override
//    public void prettyPrint(ASTPrettyPrinter pp) {
//    // TODO: implement prints
//    }

    // added this for control point 2
    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("LeftHandSide", () -> {
            pp.terminal("Variable: " + variableName);
            if (isArray()) {
                pp.node("ArrayDimensions", () -> {
                    for (Expression dim : arrayDimensions) {
                        dim.prettyPrint(pp);
                    }
                });
            }
        });
    }
}
