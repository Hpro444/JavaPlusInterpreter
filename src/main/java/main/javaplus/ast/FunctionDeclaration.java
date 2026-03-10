package main.java.main.javaplus.ast;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class FunctionDeclaration extends Statement {

    private final VariableInformation variableInformation;
    private final List<VariableInformation> parameters;
    private final StatementList body;
    private final ReturnStatement returnStatement;
    private final Type returnType;

    public FunctionDeclaration(Location location, Type returnType, VariableInformation variableInformation, List<VariableInformation>parameters ,
                               StatementList body, ReturnStatement returnStatement) {
        super(location);
        this.variableInformation = variableInformation;
        this.parameters = parameters;
        this.body = body;
        this.returnStatement = returnStatement;
        this.returnType = returnType;
    }


    @Override
    public void prettyPrint(ASTPrettyPrinter pp) {
        pp.node("FunctionDeclaration", () -> {
            // Print the return type and function variableInformation
            pp.terminal("ReturnType: " + returnType);
            pp.terminal("FunctionvariableInformation: " + variableInformation);

            // Print the parameters of the function
            pp.node("Parameters", () -> {
                for (VariableInformation parameter : parameters) {
                    parameter.prettyPrint(pp);
                }
            });

            // Print the body of the function
            pp.node("Body", () -> body.prettyPrint(pp));
            pp.node("ReturnStatement", () -> returnStatement.prettyPrint(pp));

        });
    }

    @Override
    public String toString() {
        return "FunctionDeclaration{" +
                "location=" + getLocation() +
                ", returnType='" + returnType + '\'' +
                ", variableInformation='" + variableInformation + '\'' +
                ", parameters=" + parameters +
                ", body=" + body +
                '}';
    }

    public String getNameInformation() {
        return variableInformation.getName();
    }
}
