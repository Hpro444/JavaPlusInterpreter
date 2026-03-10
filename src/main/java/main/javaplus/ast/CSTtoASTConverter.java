package main.java.main.javaplus.ast;

import JavaPlus.parser.JavaPlusVisitor;
import JavaPlus.parser.JavaPlusParser;
import main.javaplus.JavaPlus;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.*;

public class CSTtoASTConverter extends AbstractParseTreeVisitor<Tree> implements JavaPlusVisitor<Tree> {

    private JavaPlus javaPlus;

    private List<Set<VariableInformation>> environmentsDeclaration = new ArrayList();
    private List<Map<String, FunctionDeclaration>> environmentsFunction = new ArrayList();

    public CSTtoASTConverter(JavaPlus javaPlus) {
        this.javaPlus = javaPlus;
        openBlock();
    }

    private void openBlock() {
        environmentsDeclaration.add(new HashSet<>());
        environmentsFunction.add(new HashMap<>());
    }

    private void closeBlock() {
        environmentsDeclaration.removeLast();
        environmentsFunction.removeLast();
    }

    private void pushDeclarationOnStack(VariableInformation name) {
        var oldDeclaration = environmentsDeclaration.getLast().add(name);
        if (!oldDeclaration) {
            javaPlus.error(name.getLocation(), "Variable name already exists in defined scope!");
        }
    }

    private void pushFunctionOnStack(String name, FunctionDeclaration functionDeclaration) {
        var oldDeclaration = environmentsFunction.getLast().put(name, functionDeclaration);
        if (oldDeclaration != null) {
            javaPlus.error(functionDeclaration.getLocation(), "There already is function in this scope!");
        }
    }


    /**
     * Tries to find a declaration in any scope parent to this one.
     */
    private Optional<VariableInformation> lookup(Location loc, String name) {
        /* Walk through the scope, starting at the top one, ... */
        for (var block : environmentsDeclaration.reversed()) {
            for (var variable : block) {
                if (variable.getName().equals(name)) {
                    /* ... and if it is found, return it....  */
                    return Optional.of(variable);
                }
            }
        }

        /* ... otherwise, we fell through and found nothing.  Diagnose and
           continue.  */
        javaPlus.error(loc, "Failed to find variable '%s' in current scope!", name);
        return Optional.empty();
    }

    private Optional<VariableInformation> lookup2(Location loc, String name) {
        /* Walk through the scope, starting at the top one, ... */
        for (var block : environmentsDeclaration.reversed()) {
            for (var variable : block) {
                if (variable.getName().equals(name)) {
                    /* ... and if it is found, return it....  */
                    return Optional.of(variable);
                }
            }
        }

        return Optional.empty();
    }

    private Optional<FunctionDeclaration> lookupFunctionCall(Location loc, String name) {
        for (var block : environmentsFunction.reversed()) {
            var functionDeclaration = block.get(name);
            if (functionDeclaration != null) {
                return Optional.of(functionDeclaration);
            }
        }
        javaPlus.error(loc, "Failed to find the function '%s' in current scope", name);
        return Optional.empty();
    }


    @Override
    public Tree visitStart(JavaPlusParser.StartContext ctx) {
        var stmts = ctx.statement()
                .stream()
                .map(this::visit)
                .map(x -> (Statement) x)
                .toList();
        return new StatementList(getLocation(ctx), stmts);
    }

    @Override
    public Tree visitStatement(JavaPlusParser.StatementContext ctx) {
        var substatement = visit(ctx.getChild(0));
        return (Statement) substatement;
    }

    @Override
    public Tree visitExpression(JavaPlusParser.ExpressionContext ctx) {
        if (ctx.logicalExpression() != null) {
            return visit(ctx.logicalExpression());
        }
        return new ErrorExpr(getLocation(ctx), "Wtf not working" + ctx.getText());
    }


    @Override
    public Tree visitLogicalExpression(JavaPlusParser.LogicalExpressionContext ctx) {
        // Visit the first relational expression
        Expression lhs = (Expression) visit(ctx.init);
        assert ctx.op.size() == ctx.rest.size();

        for (int i = 0; i < ctx.op.size(); i++) {
            var op = ctx.op.get(i);
            var rest = (Expression) visit(ctx.rest.get(i));
            var operation = mapLogicalOperator(op.getText());
            var location = lhs.getLocation().span(rest.getLocation());

            lhs = new Expression(location, operation, lhs, rest);
        }
        return lhs;
    }


    @Override
    public Tree visitRelationalExpression(JavaPlusParser.RelationalExpressionContext ctx) {
        // Visit the first additive expression
        Expression lhs = (Expression) visit(ctx.init);
        assert ctx.op.size() == ctx.rest.size();

        for (int i = 0; i < ctx.op.size(); i++) {
            var op = ctx.op.get(i);
            var rest = (Expression) visit(ctx.rest.get(i));
            var operation = mapRelationalOperator(op.getText());
            var location = lhs.getLocation().span(rest.getLocation());
            lhs = new Expression(location, operation, lhs, rest);
        }
        return lhs;
    }


    @Override
    public Tree visitAdditiveExpression(JavaPlusParser.AdditiveExpressionContext ctx) {
        // Visit the first multiplicative expression (the left operand)
        Expression left = (Expression) visit(ctx.init);
        assert ctx.op.size() == ctx.rest.size();

        for (int i = 0; i < ctx.rest.size(); i++) {
            var op = ctx.op.get(i);
            var rest = (Expression) visit(ctx.rest.get(i));
            var operation = mapAdditiveOperator(op.getText());
            var location = left.getLocation().span(rest.getLocation());

            left = new Expression(location, operation, left, rest); // Update left to combine with right
        }
        return left; // Return the root of the expression tree
    }

    @Override
    public Tree visitMultiplicativeExpression(JavaPlusParser.MultiplicativeExpressionContext ctx) {
        Expression left = (Expression) visit(ctx.init);
        assert ctx.op.size() == ctx.rest.size();

        for (int i = 0; i < ctx.rest.size(); i++) {
            var op = ctx.op.get(i);
            var rest = (Expression) visit(ctx.rest.get(i));
            var operation = mapMultiplicativeOperator(op.getText());
            var location = left.getLocation().span(rest.getLocation());

            left = new Expression(location, operation, left, rest);
        }
        return left;
    }


    @Override
    public Tree visitVarDeclaration(JavaPlusParser.VarDeclarationContext ctx) {
        Type type = returnTypeForGivenText(ctx.type.getText());
        String name = ctx.VARIABLE_NAME().getText();
        var check = lookup2(getLocation(ctx), name);
        if (check.isPresent()) {
            throw new RuntimeException("You cant do that");
        }
        var variableInformation = new VariableInformation(getLocation(ctx.VARIABLE_NAME()), name, type);
        pushDeclarationOnStack(variableInformation);

        ArrayDeclaration arrayDeclaration = null;
        if (ctx.arrayDeclaration() != null) {
            arrayDeclaration = (ArrayDeclaration) visit(ctx.arrayDeclaration());
        }

//        Expression initializer = null;
//        if (ctx.expression() != null) {
//            initializer = (Expression) visit(ctx.expression());
//        }

        Location location = getLocation(ctx);
        return new VarDeclaration(location, variableInformation, arrayDeclaration);
    }


    @Override
    public Tree visitAssignment(JavaPlusParser.AssignmentContext ctx) {
        //TODO : MAYBE WRONG
        var left = visit(ctx.leftHandSide());
        var rhs = (Expression) visit(ctx.expression());

        if (left instanceof VariableInformation variableInformation) {
            return new Assignment(getLocation(ctx), variableInformation, rhs, false);
        } else if (left instanceof ArrayExpression arrayExpr) {
            // Handle array assignment differently !!! (if needed)
            return new Assignment(getLocation(ctx), arrayExpr, rhs, false);
        } else if (left instanceof VarDeclaration varDecl) {
            // Convert VarDeclaration to VariableReference
            var variableInformation = lookup(varDecl.getLocation(), varDecl.getVariable().getName()).orElseThrow(() -> new IllegalStateException("Variable '" + varDecl.getVariable().getName() + "' not found"));
            varDecl.setVariable(variableInformation);
            return new Assignment(getLocation(ctx), varDecl, rhs, true);
        }

        return new ErrorExpr(getLocation(ctx), "Invalid left-hand side in assignment: " + left.getClass());
    }

    @Override
    public Tree visitLeftHandSide(JavaPlusParser.LeftHandSideContext ctx) {
        // 1 of these 3 must be. IF we find only name, ok it's just a = 5, check here with lookup.
        // If is one of the other 2, visit them and check the variableInformation THERE
        if (ctx.VARIABLE_NAME() != null) {
            return lookup(getLocation(ctx), ctx.getText())
                    .orElseThrow(() -> new IllegalStateException("Variable not found"));
        } else if (ctx.arrayExpression() != null) {
            return visit(ctx.arrayExpression());
        } else if (ctx.varDeclaration() != null) {
            return visit(ctx.varDeclaration());
        }

        return new ErrorExpr(getLocation(ctx), "Invalid left hand side");
    }

    @Override
    public Tree visitArrayDeclaration(JavaPlusParser.ArrayDeclarationContext ctx) {
        // Collect all dimension expressions (example [i+1] we collect i+1)
        List<Expression> dimensions = ctx.inside_array.stream()
                .map(exprCtx -> (Expression) visit(exprCtx))
                .toList();

        return new ArrayDeclaration(getLocation(ctx), dimensions);
    }

    @Override
    public Tree visitIfStatement(JavaPlusParser.IfStatementContext ctx) {
        Expression condition = (Expression) visit(ctx.condition);

        openBlock();
        List<Statement> ifStatements = new ArrayList<>();
        for (JavaPlusParser.StatementContext statementCtx : ctx.statements_for_if) {
            ifStatements.add((Statement) visit(statementCtx));
        }
        closeBlock();

        StatementList if_stmt = new StatementList(getLocation(ctx), ifStatements);
        List<Statement> else_statements = new ArrayList<>();

        if (ctx.statements_for_else != null) {
            openBlock();
            for (JavaPlusParser.StatementContext statementCtx : ctx.statements_for_else) {
                else_statements.add((Statement) visit(statementCtx));
            }
            closeBlock();
        }
        StatementList else_stmt = new StatementList(getLocation(ctx), else_statements.isEmpty() ? null : else_statements);

        return new IfStatement(getLocation(ctx), condition, if_stmt, else_stmt);
    }


    @Override
    public Tree visitDoWhileLoop(JavaPlusParser.DoWhileLoopContext ctx) {
        Expression condition = (Expression) visit(ctx.expression());
        openBlock();
        List<Statement> body = new ArrayList<>();

        for (JavaPlusParser.StatementContext statementCtx : ctx.content_inside_do) {
            body.add((Statement) visit(statementCtx));  // no need for stream as we dont want to perform any transformation inside, we just want to iterate over the content
        }
        closeBlock();

        return new DoWhileLoop(getLocation(ctx), condition, new StatementList(getLocation(ctx), body));
    }


    @Override
    public Tree visitWhileLoop(JavaPlusParser.WhileLoopContext ctx) {
        Expression condition = null;
        if (ctx.condition != null) {
            condition = (Expression) visit(ctx.condition);
        }

        openBlock();
        List<Statement> body = new ArrayList<>();
        for (JavaPlusParser.StatementContext statementCtx : ctx.content_inside_while) {
            body.add((Statement) visit(statementCtx));
        }
        closeBlock();

        return new WhileLoop(getLocation(ctx), condition, new StatementList(getLocation(ctx), body));
    }


    @Override
    public Tree visitForLoop(JavaPlusParser.ForLoopContext ctx) {
        Statement initialization = null;
        if (ctx.init != null) {
            initialization = (Statement) visit(ctx.init);
        }

        Expression condition = null;
        if (ctx.condition != null) {
            condition = (Expression) visit(ctx.condition);
        }

        Statement update = null;
        if (ctx.update_rule != null) {
            update = (Statement) visit(ctx.update_rule);
        }

        openBlock();
        List<Statement> body = new ArrayList<>();
        for (JavaPlusParser.StatementContext statementCtx : ctx.content_inside_for) {
            body.add((Statement) visit(statementCtx));
        }
        closeBlock();

        return new ForLoop(getLocation(ctx), initialization, condition, update, new StatementList(getLocation(ctx), body));
    }

//    @Override
//    public Tree visitInitRule(JavaPlusParser.InitRuleContext ctx) {
//        // Either varDeclaration or assignment
//        if (ctx.varDeclaration() != null) {
//            var varDecl = (VarDeclaration) visit(ctx.varDeclaration());
//            return new Init(getLocation(ctx), varDecl);
//        }
//
//        if (ctx.assignment() != null) {
//            var assignment = (Assignment) visit(ctx.assignment());
//            return new Init(getLocation(ctx), assignment);
//        }
//
//        throw new IllegalStateException("Invalid initRule: both varDeclaration and assignment are null");
//    }

    @Override
    public Tree visitFunctionDeclaration(JavaPlusParser.FunctionDeclarationContext ctx) {
        Type functionReturnType = returnTypeForGivenText(ctx.type.getText());
        String functionName = ctx.function_name.getText();
        VariableInformation functionInformation = new VariableInformation(getLocation(ctx), functionName, functionReturnType);  // same as VariableInformation, but for a function (just to distinguish)

        List<VariableInformation> parameters = new ArrayList<>();

        // Check if we have any parameters at all
        if (ctx.paramTypes != null && ctx.paramNames != null) {
            // Make sure we have matching numbers of types and names !!
            if (ctx.paramTypes.size() != ctx.paramNames.size()) {
                javaPlus.error(getLocation(ctx), "Mismatched the number of parameters (types and names)");
            }

            // Process each parameter
            for (int i = 0; i < ctx.paramTypes.size(); i++) {
                // Get type token and name token
                var typeToken = ctx.paramTypes.get(i);
                var nameToken = ctx.paramNames.get(i);

                // Skip if either is null (handles optional parameters in grammar)
                if (typeToken == null || nameToken == null) {
                    continue;
                }

                // Create info about the parameters...
                Type paramType = returnTypeForGivenText(typeToken.getText());
                String paramName = nameToken.getText();
                Location paramLocation = getLocation(nameToken);

                VariableInformation paramInfo = new VariableInformation(paramLocation, paramName, paramType);
                parameters.add(paramInfo);
            }
        }

        // Opening function scope here...
        openBlock();

        for (var param : parameters) {
            pushDeclarationOnStack(param);
        }

        ReturnStatement returnStmt = null;
        if (ctx.returnStatement() != null) {
            returnStmt = (ReturnStatement) visit(ctx.returnStatement());
        }

        List<Statement> body = new ArrayList<>();
        for (JavaPlusParser.StatementContext statementCtx : ctx.statement()) {
            body.add((Statement) visit(statementCtx));
        }

        StatementList statementList = new StatementList(getLocation(ctx), body);


        // Closing function scope...
        closeBlock();

        var functionDeclaration = new FunctionDeclaration(getLocation(ctx), functionReturnType, functionInformation, parameters, statementList, (ReturnStatement) returnStmt);

        pushFunctionOnStack(functionName, functionDeclaration);
        return functionDeclaration;
    }


//    @Override
//    public Tree visitParameter(JavaPlusParser.ParameterContext ctx) {
//        String type = ctx.type().getText();
//        String name = ctx.VARIABLE_NAME().getText();
//
//        return new Parameter(getLocation(ctx), type, name);
//    }

    @Override
    public Tree visitFunctionCall(JavaPlusParser.FunctionCallContext ctx) {
        String functionName = ctx.VARIABLE_NAME().getText();

        List<Expression> arguments = new ArrayList<>();

        if (ctx.expression() != null) {
            for (JavaPlusParser.ExpressionContext exprCtx : ctx.expression()) {
                Expression arg = (Expression) visit(exprCtx);
                arguments.add(arg);
            }
        }
        var id = lookupFunctionCall(getLocation(ctx), functionName).map(functionDeclaration -> new FunctionCall(getLocation(ctx), functionDeclaration.getVariableInformation(), arguments));

        if (id.isPresent())
            return id.get();

        return new ErrorExpr(getLocation(ctx), "Could not find function call " + functionName);
    }


    @Override
    public Tree visitReturnStatement(JavaPlusParser.ReturnStatementContext ctx) {
        if (ctx.expression() != null) {
            Expression expression = (Expression) visit(ctx.expression());

            return new ReturnStatement(getLocation(ctx), expression);
        }
        return new ReturnStatement(getLocation(ctx), null);
    }


    @Override
    public Tree visitPrintStatement(JavaPlusParser.PrintStatementContext ctx) {
        // Collect all expressions in the print statement
        List<Expression> expressions = ctx.expression().stream()
                .map(expr -> (Expression) visit(expr))
                .toList();

        return new PrintStatement(getLocation(ctx), expressions);
    }

    @Override
    public Tree visitScanStatement(JavaPlusParser.ScanStatementContext ctx) {

        var id = lookup(getLocation(ctx), ctx.VARIABLE_NAME().getText());
        if (id.isPresent())
            return new ScanStatement(getLocation(ctx), id.get());

        return new ErrorExpr(getLocation(ctx), "Can't find variable " + ctx.VARIABLE_NAME().getText());
    }

    // for part 2
    @Override
    public Tree visitBlock(JavaPlusParser.BlockContext ctx) {
        openBlock();
        List<Statement> statements = ctx.statement().stream()
                .map(stmt -> (Statement) visit(stmt))
                .toList();
        closeBlock();
        return new StatementList(getLocation(ctx), statements);
    }

    @Override
    public Tree visitAtoms(JavaPlusParser.AtomsContext ctx) {
        if (ctx.primary() != null) {
            return visit(ctx.primary());
        } else if (ctx.functionCall() != null) {
            return visit(ctx.functionCall());
        } else if (ctx.arrayExpression() != null) {
            return visit(ctx.arrayExpression());
        }
        return new ErrorExpr(getLocation(ctx), "Unexpected state in visitAtoms: neither primary nor functionCall found.");
    }

    // ADDED THIS for control point 2
    @Override
    public Tree visitArrayExpression(JavaPlusParser.ArrayExpressionContext ctx) {
        var id = lookup(getLocation(ctx), ctx.VARIABLE_NAME().getText()).orElseThrow(() -> new RuntimeException("No such variable"));
        List<Expression> indices = ctx.expression().stream()
                .map(exprCtx -> (Expression) visit(exprCtx))
                .toList();

        return new ArrayExpression(getLocation(ctx), id, indices);
    }


    @Override
    public Tree visitVariableInformation(JavaPlusParser.VariableInformationContext ctx) {
        var location = getLocation(ctx);
        var id = lookup(location, ctx.getText());
        if (id.isPresent())
            return id.get();
        else
            return new ErrorExpr(getLocation(ctx), "Variable not found: " + ctx.getText());
    }

    @Override
    public Tree visitNumberInformation(JavaPlusParser.NumberInformationContext ctx) {
        NumberInformation numberInformation = new NumberInformation(getLocation(ctx), Double.parseDouble(ctx.getText()), new NumberType());
        numberInformation.setType(new NumberType());
        numberInformation.setReturnType(new NumberType());

        return numberInformation;
    }

    @Override
    public Tree visitLogicalInformation(JavaPlusParser.LogicalInformationContext ctx) {
        BooleanInformation booleanInformation = new BooleanInformation(getLocation(ctx), ctx.getText(), new BooleanType());
        booleanInformation.setType(new BooleanType());
        booleanInformation.setReturnType(new BooleanType());

        return booleanInformation;
    }

    @Override
    public Tree visitOpen_Close(JavaPlusParser.Open_CloseContext ctx) {
        return visit(ctx.expression());
    }

    public Type returnTypeForGivenText(String type) {
        if (type.equals("num")) {
            return new NumberType();
        }
        if (type.equals("bool")) {
            return new BooleanType();
        } else throw new AssertionError("Unexpected return type: " + type);
    }

//    @Override
//    public Tree visitType(JavaPlusParser.TypeContext ctx) {
//        String name = ctx.getText();
//        Location location = getLocation(ctx);
//
//        return new Type(name, location);
//    }

    /* Helpers.  */

    /**
     * Returns the range that this subtree is in.
     */
    private static Location getLocation(ParserRuleContext context) {
        return getLocation(context.getStart())
                .span(getLocation(context.getStop()));
    }

    /**
     * Returns the location this terminal is in.
     */
    private static Location getLocation(TerminalNode term) {
        return getLocation(term.getSymbol());
    }

    /**
     * Returns the location this token is in.
     */
    private static Location getLocation(Token token) {
        /* The token starts at the position ANTLR provides us.  */
        var start = new Position(token.getLine(), token.getCharPositionInLine());

        /* But it does not provide a convenient way to get where it ends, so we
           have to calculate it based on length.  */
        assert !token.getText().contains("\n")
                : "CSTtoASTConverter assumes single-line tokens";
        var length = token.getText().length();
        assert length > 0;

        /* And then put it together.  */
        var end = new Position(start.line(), start.column() + length - 1);
        return new Location(start, end);
    }

    private Operation mapLogicalOperator(String operator) {
        switch (operator) {
            case "and":
                return Operation.AND;
            case "or":
                return Operation.OR;
            default:
                throw new IllegalArgumentException("Unknown logical operator: " + operator);
        }
    }

    private Operation mapRelationalOperator(String operator) {
        return switch (operator) {
            case "<" -> Operation.LESS;
            case "<=" -> Operation.LESS_OR_EQUALS;
            case "==" -> Operation.EQUALS;
            case "!=" -> Operation.NOT_EQUALS;
            case ">" -> Operation.GREATER;
            case ">=" -> Operation.GREAT_OR_EQUALS;
            default -> throw new IllegalArgumentException("Unknown relational operator: " + operator);
        };
    }

    private Operation mapAdditiveOperator(String operator) {
        return switch (operator) {
            case "+" -> Operation.PLUS;
            case "-" -> Operation.MINUS;
            default -> throw new IllegalArgumentException("Unknown additive operator: " + operator);
        };
    }

    private Operation mapMultiplicativeOperator(String operator) {
        return switch (operator) {
            case "*" -> Operation.MULTIPLY;
            case "/" -> Operation.DIVIDE;
            case "%" -> Operation.MOD;
            case "^" -> Operation.EXP; // Assuming EXP for exponentiation
            default -> throw new IllegalArgumentException("Unknown multiplicative operator: " + operator);
        };
    }


}
