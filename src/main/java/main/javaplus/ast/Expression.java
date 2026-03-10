package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

@Getter
@Setter
public class Expression extends Tree {

    private Operation operation;
    private Expression lhs;
    private Expression rhs;

    private Type returnType;

    public Expression(Location location, Operation operation, Expression lhs, Expression rhs) {
        super(location);
        if (operation == Operation.VALUE) {
            throw new IllegalArgumentException("Incorrect operation");
        }
        this.operation = operation;
        this.lhs = Objects.requireNonNull(lhs);
        this.rhs = Objects.requireNonNull(rhs);
//        this.returnType = Objects.requireNonNull(returnType); TODO: maybe not required?
    }

    protected Expression(Location location)
    {
        super(location);
        this.operation = Operation.VALUE;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node(operation.label,
                () -> {
                    if(lhs!=null)
                        lhs.prettyPrint(pp);
                    if(rhs!=null)
                        rhs.prettyPrint(pp);
                    if(returnType!=null)
                        pp.node("type:", ()-> pp.terminal(returnType.userReadableName()));
                });
    }

    public Type getReturnType() {
        return returnType;
    }

    public void setReturnType(Type returnType) {
        this.returnType = returnType;
    }
}

