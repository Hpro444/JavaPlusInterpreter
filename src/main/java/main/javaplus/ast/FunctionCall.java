package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class FunctionCall extends Expression {
    private final VariableInformation functionName; // Name of the function being called
    private final List<Expression> arguments; // List of arguments passed to the function

    public FunctionCall(Location location, VariableInformation functionName, List<Expression> arguments) {
        super(location);
        this.functionName = functionName;
        this.arguments = arguments;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("FunctionCall", () -> {
            pp.node("FunctionName: " ,() -> functionName.prettyPrint(pp)); // Print function name
            pp.node("Arguments", () -> {
                for (Expression arg : arguments) {
                    arg.prettyPrint(pp); // Print each argument
                }
            });
        });
    }

    @Override
    public String toString() {
        return "FunctionCall{" +
                "location=" + getLocation() +
                ", functionName='" + functionName + '\'' +
                ", arguments=" + arguments +
                '}';
    }
}
