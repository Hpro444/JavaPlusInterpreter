package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Assignment extends Statement {

    private final Tree variableInformation; // Name of the variable being assigned a value
    private final Expression value; // The value being assigned to the variable
    private boolean declare_now;

    public Assignment(Location location, Tree variableInformation, Expression value, boolean declare_now) {
        super(location);
        this.variableInformation = variableInformation;
        this.value = value;
        this.declare_now = declare_now;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("Assignment", () -> {
            pp.node("Variable: ", () -> variableInformation.prettyPrint(pp)); // Print variable name
            pp.terminal("Value: ");
            value.prettyPrint(pp); // Print the value being assigned
        });
    }

    @Override
    public String toString() {
        return "Assignment{" +
                "location=" + getLocation() +
                ", variableInformation='" + variableInformation + '\'' +
                ", value=" + value +
                '}';
    }
}
