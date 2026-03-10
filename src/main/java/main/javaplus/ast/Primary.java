package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Primary extends Expression {

    // Fields to store different types of primary expressions
    private final Object value;

    // Constructor for primary expressions with a value (like variables, numbers, booleans, etc.)
    public Primary(Location location, Object value) {
        super(location);
        this.value = value;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("Primary", () -> {
            if (value instanceof String) {
                pp.terminal((String) value); // Variable name or string
            } else if (value instanceof NumberInformation) {
                pp.terminal(value.toString()); // Number
            } else if (value instanceof Boolean) {
                pp.terminal(value.toString()); // Boolean values (true/false)
            } else if (value instanceof Expression) {
                ((Expression) value).prettyPrint(pp); // Nested expressions inside parentheses
            }
        });
    }

    @Override
    public String toString() {
        return "Primary{" +
                "value=" + value +
                '}';
    }

    public Object getValue() {
        return value;
    }
}
