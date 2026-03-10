package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScanStatement extends Statement{

    private VariableInformation variableInformation;

    public ScanStatement(Location location, VariableInformation variableInformation) {
        super(location);
        this.variableInformation = variableInformation;
    }

    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("ScanStatement", () -> {
            pp.node("Variable: ",() -> variableInformation.prettyPrint(pp));
        });
    }
}
