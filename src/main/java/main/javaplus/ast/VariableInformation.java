package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ToString
public class VariableInformation extends Expression{

    private String name;
    private Type type;
    private List<NumberInformation> dimension = new ArrayList<>();

    public VariableInformation(Location location, String name, Type type) {
        super(location);
        this.name = name;
        this.type = type;
    }


    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("name",()->{
            pp.terminal(String.valueOf(name));
        });

    }

    public String getName() {
        return name;
    }

    public Type getReturnType() {
        return type;
    }
}
