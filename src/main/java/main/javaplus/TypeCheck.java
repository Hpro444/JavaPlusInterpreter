package main.java.main.javaplus;


import main.javaplus.ast.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TypeCheck {
    private JavaPlus javaPlus;
    private FunctionDeclaration currentFunction;
    private List<FunctionDeclaration> functions = new ArrayList<>();
    private List<VariableInformation> environments = new ArrayList<>();     // Lista trenutnih vidljivih promenljivih (u trenutnom opsegu)

    public TypeCheck(JavaPlus javaPlus) {
        this.javaPlus = javaPlus;
    }

    private void pushDeclarationOnStack(VariableInformation name) {
        environments.add(name);
    }


    /**
     * Tries to find a declaration in any scope parent to this one.
     */
    private Optional<VariableInformation> lookup(Location loc, String name) {
        /* Walk through the scope, starting at the top one, ... */
        for (var variableInformation : environments.reversed()) {
            if (variableInformation.getName().equals(name)) {
                return Optional.of(variableInformation);
            }
        }

        /* ... otherwise, we fell through and found nothing.  Diagnose and
           continue.  */
        javaPlus.error(loc, "Failed to find variable '%s' in current scope!", name);
        return Optional.empty();
    }

    public void typecheck(StatementList statementList) {
        /* Typecheck all statements.  */
        statementList.getStatements().forEach(this::typecheck);
    }

    private void typecheck(Statement statement_) {
        switch (statement_) {
            case PrintStatement stmt -> {
                /* Prints can print anything, so all are okay.  */
                stmt.getExpressions().forEach(this::typecheck);
            }

            case FunctionDeclaration functionDeclaration -> {
                FunctionDeclaration oldFunctionDeclaration = currentFunction;
                functions.add(functionDeclaration);

                try {
                    currentFunction = functionDeclaration;  // new f
                    for (var variableInformation : functionDeclaration.getParameters()) {
                        variableInformation.setReturnType(variableInformation.getReturnType()); // TODO : OR getType
                        pushDeclarationOnStack(variableInformation);
                    }
                    if (functionDeclaration.getBody() != null) {
                        typecheck(functionDeclaration.getBody());
                        typecheck(functionDeclaration.getReturnStatement());
                    }
                } finally {
                    if (oldFunctionDeclaration != null) {
                        currentFunction = oldFunctionDeclaration;
                    }
                }
            }

            case VarDeclaration varDeclaration -> {
                pushDeclarationOnStack(varDeclaration.getVariable());
            }
            case Assignment assignment -> {
                var value = typecheck(assignment.getValue());
                if (assignment.getVariableInformation() instanceof Expression expression) {
                    var variableInf = typecheck(expression);
                    if (!variableInf.getReturnType().equals(value.getReturnType()))
                        javaPlus.error(assignment.getLocation(), "Left side should be the same type as the right side of the assignment statement.");
                } else {
                    typecheck((Statement) assignment.getVariableInformation());
                    if (!((VarDeclaration) assignment.getVariableInformation()).getVariable().getType().equals(value.getReturnType()))
                        javaPlus.error(assignment.getLocation(), "Left side should be the same type as the right side of the assignment statement.");

                }
            }
            case IfStatement ifStatement -> {
                var condition = typecheck(ifStatement.getCondition());
                if (!condition.getReturnType().equals(javaPlus.getBooleanType()))
                    javaPlus.error(ifStatement.getLocation(), "The condition inside an if statement should evaluate to a boolean value, not a non-boolean expression.");
                typecheck(ifStatement.getIfStatements());
                if (ifStatement.getElseStatements().getStatements() != null)
                    typecheck(ifStatement.getElseStatements());
            }

            case ForLoop forLoop -> {
                var condition = typecheck(forLoop.getCondition());
                if (!condition.getReturnType().equals(javaPlus.getBooleanType()))
                    javaPlus.error(forLoop.getLocation(), "The condition inside an for loop should evaluate to a boolean value, not a non-boolean expression.");

                typecheck(forLoop.getBody());

            }

            case WhileLoop whileLoop -> {
                var condition = typecheck(whileLoop.getCondition());
                if (!condition.getReturnType().equals(javaPlus.getBooleanType()))
                    javaPlus.error(whileLoop.getLocation(), "The condition inside an while loop should evaluate to a boolean value, not a non-boolean expression.");

                typecheck(whileLoop.getBody());
            }
            case DoWhileLoop doWhileLoop -> {
                var condition = typecheck(doWhileLoop.getCondition());
                if (!condition.getReturnType().equals(javaPlus.getBooleanType()))
                    javaPlus.error(doWhileLoop.getLocation(), "The condition inside an doWhile loop should evaluate to a boolean value, not a non-boolean expression.");

                typecheck(doWhileLoop.getBody());
            }
            case ReturnStatement returnStatement -> {
                var retType = typecheck(returnStatement.getExpression());
                if (!retType.getReturnType().equals(currentFunction.getReturnType()))
                    javaPlus.error(returnStatement.getLocation(), "Wrong return type for the return statement.");

            }


            default -> {
//                "Just lazy implementation"
            }
        }


    }

    private Expression typecheck(Expression expr_) {
        switch (expr_) {
            case ErrorExpr errorExpr -> {
                errorExpr.setReturnType(javaPlus.getNumberType());
                return errorExpr;
            }
            case VariableInformation variableInformation -> {
                return variableInformation; // TODO :MAYBE SHOULD CHECK SCOPE
            }
            case NumberInformation numberInformation -> {
                numberInformation.setReturnType(javaPlus.getNumberType());
                return numberInformation;
            }
            case BooleanInformation booleanInformation -> {
                booleanInformation.setReturnType(javaPlus.getBooleanType());
                return booleanInformation;
            }
            case FunctionCall functionCall -> {
                FunctionDeclaration functionDeclaration = null;
                for (var function : functions) {
                    if (function.getVariableInformation().getName().equals(functionCall.getFunctionName().getName())) {
                        functionDeclaration = function;
                        break;
                    }
                }
                if (functionDeclaration == null) {
                    javaPlus.error(functionCall.getLocation(), "The function call does not exist.");
                }

                FunctionDeclaration declaration = functionDeclaration;
                List<VariableInformation> params = declaration.getParameters();
                List<Expression> args = functionCall.getArguments();

                if (params.size() != args.size()) {
                    javaPlus.error(functionCall.getLocation(),
                            "Wrong number of arguments. Expected %d but got %d",
                            params.size(), args.size());
                    return functionCall;
                }

                // Typecheck each argument
                for (int i = 0; i < args.size(); i++) {
                    Expression arg = typecheck(args.get(i));
                    Type paramType = params.get(i).getType();
                    Type argType = arg.getReturnType();

                    if (!argType.equals(paramType)) {
                        javaPlus.error(arg.getLocation(),
                                "Argument type mismatch. Expected %s but got %s",
                                paramType.userReadableName(),
                                argType.userReadableName());
                    }
                }

                functionCall.setReturnType(functionDeclaration.getVariableInformation().getType());
                return functionCall;
            }
            case ArrayExpression arrayExpression -> {
                arrayExpression.setReturnType(arrayExpression.getVariableInformation().getType());

//                System.out.println(arrayExpression.getIndices());
//                System.out.println(arrayExpression.getVariableInformation().getDimension().size());

                if (arrayExpression.getIndices().size() != arrayExpression.getVariableInformation().getDimension().size()) {
                    javaPlus.error(arrayExpression.getLocation(), "Wrong number of arguments for the array expression.");
                }
                for (Expression expression : arrayExpression.getIndices()) {
                    if (expression.getReturnType().equals(javaPlus.getBooleanType())) {
                        javaPlus.error(arrayExpression.getLocation(), "Cannot access an array with a boolean!");
                    }
                }
                return arrayExpression;
            }
            default -> {

            }
        }
        switch (expr_.getOperation()) {
            case PLUS, DIVIDE, MULTIPLY, MOD, EXP, MINUS -> {
                Expression expression = typecheck(expr_.getLhs());
                expr_.setLhs(expression);
                expr_.setRhs(typecheck(expr_.getRhs()));

                expr_.setLhs(tryAndConvert(javaPlus.getNumberType(), expr_.getLhs()));
                expr_.setRhs(tryAndConvert(javaPlus.getNumberType(), expr_.getRhs()));

                expr_.setReturnType(javaPlus.getNumberType());
                return expr_;
            }
            case OR, AND, NOT -> {
                expr_.setLhs(typecheck(expr_.getLhs()));
                expr_.setRhs(typecheck(expr_.getRhs()));

                expr_.setLhs(tryAndConvert(javaPlus.getBooleanType(), expr_.getLhs()));
                expr_.setRhs(tryAndConvert(javaPlus.getBooleanType(), expr_.getRhs()));

                expr_.setReturnType(javaPlus.getBooleanType());
                return expr_;
            }
            case EQUALS, NOT_EQUALS -> {
                expr_.setLhs(typecheck(expr_.getLhs()));
                expr_.setRhs(typecheck(expr_.getRhs()));

                if (!(expr_.getLhs().getReturnType().equals(expr_.getRhs().getReturnType()))) {
                    javaPlus.error(expr_.getLocation(), "Wrong types mate");
                }

                expr_.setReturnType(javaPlus.getBooleanType());
                return expr_;
            }
            case LESS, LESS_OR_EQUALS, GREATER, GREAT_OR_EQUALS -> {
                Expression expression = typecheck(expr_.getLhs());
                expr_.setLhs(expression);
                expr_.setRhs(typecheck(expr_.getRhs()));

                expr_.setLhs(tryAndConvert(javaPlus.getNumberType(), expr_.getLhs()));
                expr_.setRhs(tryAndConvert(javaPlus.getNumberType(), expr_.getRhs()));

                expr_.setReturnType(javaPlus.getBooleanType());
                return expr_;
            }
            default -> {
                throw new IllegalStateException("IDK what had happened here");
            }

        }

    }

    private Expression tryAndConvert(Type expectedType, Expression expr) {
        // Try to convert the expression to the expected type
        if (expr.getReturnType().equals(expectedType)) {
            return expr;
        } else {
            // If conversion isn't possible, report an error
            javaPlus.error(expr.getLocation(),
                    "Cannot convert expression of type '%s' to expected type '%s'.",
                    expr.getReturnType().userReadableName(), expectedType.userReadableName());
            return expr;
        }
    }
}


