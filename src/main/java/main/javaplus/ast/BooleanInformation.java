package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BooleanInformation extends Expression{

    private String value;
    private BooleanType type;

    public BooleanInformation(Location location, String value, BooleanType type) {
        super(location);
        this.value = value;
        this.type = type;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("LogicValue",()->{
            pp.terminal(String.valueOf(value));
        });
    }

    public BooleanType getType() {
        return type;
    }

    public void setType(BooleanType type) {
        this.type = type;
    }

}
