package main.java.main.compiler;

import lombok.RequiredArgsConstructor;
import main.javaplus.JavaPlus;
import main.javaplus.ast.*;
import main.compiler.InTranslationBlob.UpvalSlotInfo;
import main.vm.*;

import java.util.IdentityHashMap;
import java.util.List;

import static main.vm.Instruction.Code.*;

/**
 * The ---Compiler--- calls methods like "compileInput" and "compileBlock" to process AST nodes.
 * Uses ---emit--- to add instructions to Blobs.
 * <p>
 * <p>
 * Turns ASTs into {@link Blob "blobs"}, populating the {@link JavaPlus}
 * function table as it does so.
 *
 * <p> The compiler is given an AST node representing the code in the global
 * scope, compiles it into a blob and returns that blob.  The blob it returns
 * is special in that it does not represent a function body, and, ergo, lacks
 * locals and upvalues.  It is called the toplevel or global blob.
 *
 * <p> While translating code, in-progress blobs are organized in a stack - as
 * such, each blob has a preceding (or parent) blob.  The parent of blob
 * {@code B} is the blob that <i>was</i> being translated before we had to
 * start translating {@code B} instead.
 *
 * <p> While translating this AST node, the compiler might encounter function
 * definitions.  When it does so, it creates a new {@link InTranslationBlob
 * context} for the function it's about to start translating, and saves the
 * function into the function table.  After it finishes compiling the
 * function, it generates a {@link Instruction.Code#BUILD_CLOSURE
 * <code>BUILD_CLOSURE</code>} instruction that will, when executed by the VM,
 * read the function table and generate a {@link Value.Closure}.  It is then
 * saved as a global or local depending on context using {@link
 * Instruction.Code#SET_GLOBAL <code>SET_GLOBAL</code>} or {@link
 * Instruction.Code#SET_LOCAL <code>SET_LOCAL</code>}.
 *
 * <p> Variables in the toplevel blob are global.  Their values are accessed
 * using {@link Instruction.Code#GET_GLOBAL <code>GET_GLOBAL</code>} and
 * modified using {@link Instruction.Code#SET_GLOBAL <code>SET_GLOBAL</code>}.
 * Function slots are allocated using {@link
 * JavaPlus declareGlobal(Declaration)}.
 *
 * <p> While translating a function, if a declaration is translated that is
 * neither in the blobs table of local values nor in the table of global
 * values, it is considered an "upvalue".  Upvalues are values stored in the
 * closure, populated at time of closure creation.  As upvalues may be in an
 * outer or parent blob, searching for them works like so:
 *
 * <ol>
 *
 * <li>First, check the local table of this function.  If this declaration
 * is local, return a reference to it.</li>
 *
 * <li>Otherwise, it is an upvalue of some sort.  Check the upvalue table of
 * the current function.  If this declaration is present in it, return a
 * reference to it.</li>
 *
 * <li>Otherwise, this is a new upvalue.  Recurse into the parent blob.
 * This recursion will return a reference to a local variable or an upvalue
 * in the parent.</li>
 *
 * <li>Allocate a new upvalue slot for this new upvalue.  Set its mapping to
 * the reference returned in the previous step.</li>
 *
 * <li>Return a reference to this new upvalue slot.</li>
 *
 * </ol>
 * <p>
 * ** This algorithm is implemented in {
 * findLocalInsn(InTranslationBlob, Declaration)}.
 * <p>
 * It is called <code>findLocal<b>Insn</b></code> because i
 * actually returns one of {@code GET_LOCAL n} or {@code GET_UPVALUE n}, where
 * {@code n} is in the slot in the appropriate table, and the opcode is {@code
 * GET_LOCAL} if the reference is to a local, otherwise {@code GET_UPVALUE}.
 */
@RequiredArgsConstructor
public class Compiler {
    /* This class should not emit errors.  */
    private final JavaPlus javaPlus;

    /**
     * A "sphagetti-stack" of blobs of code.  Each blob of code, except for
     * the outermost one, is related to a function, and hence has a table of
     * local values, as well as a table of "upvalues", which are variables
     * copied from the outer scope.
     */
    private InTranslationBlob blob = null;

    /**
     * Emit a zero argument instruction with opcode {@code opcode} into the
     * current top in-translation blob.
     *
     * @param opcode Opcode of the new instruction.
     * @return The IP of the new instruction.
     */
    private int emit(Instruction.Code opcode) {
        return emit(new Instruction(opcode));
    }

    /**
     * Emit a single argument instruction with opcode {@code opcode} into the
     * current top in-translation blob.
     *
     * @param opcode Opcode of the new instruction.
     * @param arg1   Argument of the new instruction.
     * @return The IP of the new instruction.
     */
    private int emit(Instruction.Code opcode, int arg1) {
        return emit(new Instruction(opcode, arg1));
    }

    /**
     * Emit an arbitrary instruction {@code insn} into the current top
     * in-translation blob.
     *
     * @param insn The new instruction.
     * @return The IP of the new instruction.
     */
    private int emit(Instruction insn) {
        return blob.getCode().addInsn(insn);
    }


    /**
     * Compiles a single global scope statement list and produces a blob of
     * code for it that the VM can interpret immediately.  Populates the
     * function table if a function is declared within {@code input}.
     *
     * @param input Root of the newly-loaded AST.
     * @return A blob that should be executed immediately, representing the
     * code in the global scope of the program.
     */
    public Blob compileInput(StatementList input) {
        assert !(javaPlus.hadError() || javaPlus.hadRuntimeError());
        /* This function should only be called for the global scope.  */
        assert blob == null;
        var outerBlob = new InTranslationBlob(new Blob(),
                null,
                null,
                blob);
        /* Push.  */
        blob = outerBlob;

        compileBlock(input);
        /* Used as a signal to our VM that we're done with the blob.  */
        emit(FINISH_OUTER);

        /* We must've come back down to the bottom of the stack.  */
        assert blob == outerBlob;
        blob = null;

        /* There can't possibly be any locals here.  */
        assert outerBlob.getMaxLocalDepth() == 0;
        return outerBlob.getCode();
    }


    /**
     * Compile a block AST node.  Blocks introduce a new scope.  For two
     * sibling scopes (i.e. scopes that have the same direct parent),
     * variables in the first scope are necessarily not available in the
     * second scope.  Variables in each scope are also not available in the
     * parent.  As a result, we can overwrite variables we used in a scope
     * after we exit from the scope.
     *
     * <p> This function translates a block, emitting its code, and also
     * restores the local variable depth after its done.
     *
     * @param input AST node to translate.
     */
    private void compileBlock(StatementList input) {
        var currentBlob = blob;
        var oldLocalDepth = currentBlob.getLocalDepth();

        for (var statement : input.getStatements()) {
            compileStatement(statement);
        }

        blob.setLocalDepth(oldLocalDepth);
        assert currentBlob == blob;
    }


    /**
     * Allocate a slot for a variable, either a local or a global one, and
     * return an instruction that sets the top of the stack into that slot.
     * <p>
     * VariableInformation variableInformation to assign a slot to
     *
     * @return An instruction that pops the top of the stack into the
     * newly-allocated slot.
     */
    private Instruction declareVariable(VariableInformation variableInformation) {
        if (blob.getPreviousBlob() == null) {
            /* New global variable.  */
            return new Instruction(SET_GLOBAL, javaPlus.declareGlobal(variableInformation));
        } else {
            var newVarId = blob.getLocalDepth();
            blob.setLocalDepth(newVarId + 1);
            var oldId = blob.getLocalSlots().put(variableInformation, newVarId);
            assert oldId == null : "how did you redeclare it??";
            return new Instruction(SET_LOCAL, newVarId);
        }
    }


    /**
     * Temporarily suspend compiling the current function in order to compile
     * function {@code fn}.
     * <p>
     * This algorithm determines the necessary upvalues for the new function,
     * the needed number of locals, and saves that information into the
     * function table.
     *
     * @param fn Function declaration to compile.
     * @return The function table slot given to this function.
     */
    private int compileFunction(FunctionDeclaration fn) {
        var function = new Function();
        function.setFuncDecl(fn);

        /* Push a new in-translation blob, suspending the translation of the
           previous one.  */
        var functionBlob = new InTranslationBlob(new Blob(),
                new IdentityHashMap<>(),
                new IdentityHashMap<>(),
                blob);
        blob = functionBlob;
        var newFnId = javaPlus.addFunction(function);

        /* Declare function arguments into the first few slots.  We do this
           because the VM will, in response to CALL, place the arguments it
           reads off of the argument stack into the first local slots.  */
        fn.getParameters().forEach(this::declareVariable);

        /* Compile body as a usual block.  We've set up the compiler state so
           that the code the compiler emits while translating this function
           ends up in the new function.  */
        compileBlock(fn.getBody());     // Compile everything inside the functions (ALL STATEMENTS inside)
        compileStatement(fn.getReturnStatement());


        /* Add a void return.  If function is not void, well, that's UB.  */
//        emit(RETURN_VOID);


        /* Set up the upvalue map.  */
        var upvals = new UpvalueMapEntry[functionBlob.getUpvalSlots().size()];

        // added function data
        function.setCode(functionBlob.getCode());
        function.setUpvalueMap(upvals);
        function.setLocalCount(functionBlob.getLocalDepth());

        functionBlob.getUpvalSlots()
                .values()
                /* The function blob contains a mapping from declarations to the
                   slots they are in.  This time, we only care about the slots.
                   For each of those slots. set it up in the new upvalue map using
                   the upvalue reference we computed earlier.  */
                .forEach(s -> {
                    upvals[s.slotNr()] = s.entry();
                });

        /* Pop.  */
        blob = blob.getPreviousBlob();
        return newFnId;
    }

    /**
     * Generate the instruction for accessing the local variable or upvalue
     * {@code decl}.  Refer to the class implementation for details of the
     * algorithm.
     *
     * <p><b>Note:</b> users that want to get the code for variable access
     * should instead use { getVarInsn(VarDeclaration)}, as it also checks
     * the global table.
     *
     * @param blob                The blob to search for this instruction in.
     * @param variableInformation The decl to find.
     * @return An instruction that accesses {@code decl} if placed in {@code
     * blob}.
     */
    private Instruction findLocalInsn(InTranslationBlob blob, VariableInformation variableInformation) {
        /* We already checked globals in getVariableInstructions.  */
        var locals = blob.getLocalSlots();
        var upvals = blob.getUpvalSlots();
        assert locals != null && upvals != null;

        var local = locals.get(variableInformation);
        if (local != null)
            return new Instruction(GET_LOCAL, local);

        /* So, this is a upvalue.  But is it new?  */
        var upval = blob.getUpvalSlots().get(variableInformation);
        if (upval != null)
            /* No, it isn't.  */
            return new Instruction(GET_UPVALUE, upval.slotNr());

        /* It is.  */
        var inSuperscope = findLocalInsn(blob.getPreviousBlob(), variableInformation);
        var upvalSlot = blob.getUpvalSlots().size();

        var upvalME = new UpvalueMapEntry(switch (inSuperscope.getOpcode()) {
            case GET_LOCAL -> UpvalueMapEntry.UpvalueLocation.LOCAL;
            case GET_UPVALUE -> UpvalueMapEntry.UpvalueLocation.UPVALUE;
            default -> throw new IllegalArgumentException();
        }, Math.toIntExact(inSuperscope.getArg1()));

        var oldSlot = blob.getUpvalSlots()
                .put(variableInformation, new UpvalSlotInfo(upvalSlot, upvalME));
        assert oldSlot == null;
        return new Instruction(GET_UPVALUE, upvalSlot);
    }


    /**
     * Generate the instruction for access to the variable {@code decl} in the
     * current {@link #blob}.
     *
     * @param variableInformation Variable to access
     * @return A new instruction that will push the value of the variable
     * {@code decl} onto the top of the operand stack.
     */
    private Instruction getVarInsn(VariableInformation variableInformation) {
        return javaPlus.getGlobalSlot(variableInformation)
                .map(s -> new Instruction(GET_GLOBAL, s))
                .orElseGet(() -> findLocalInsn(blob, variableInformation));
    }


    private void compileStatement(Statement statement) {
        switch (statement) {
            case Assignment assignment -> {
                // Evaluate the value to assign (EVERYTHING AFTER =)
                var valueExpr = assignment.getValue();

                var variableInfo = assignment.getVariableInformation();

                if (variableInfo instanceof VarDeclaration varDeclaration) {
                    compileStatement(varDeclaration);
                    compileExpr(valueExpr);

                    var variable = varDeclaration.getVariable();
                    var maybeGlobal = javaPlus.getGlobalSlot(variable);

                    if (maybeGlobal.isPresent()) {
                        emit(SET_GLOBAL, maybeGlobal.get());
                    } else {
                        var localIndex = blob.getLocalSlots().get(variable);
                        emit(SET_LOCAL, localIndex);
                    }
                } else if (variableInfo instanceof VariableInformation variableInformation) {
                    compileExpr(valueExpr);

                    var maybeGlobal = javaPlus.getGlobalSlot(variableInformation);

                    if (maybeGlobal.isPresent()) {
                        emit(SET_GLOBAL, maybeGlobal.get());
                    } else {
                        var localIndex = blob.getLocalSlots().get(variableInformation);
                        emit(SET_LOCAL, localIndex);
                    }
                } else if (variableInfo instanceof ArrayExpression arrayExpr) {
                    compileExpr(arrayExpr.getVariableInformation());

                    for (var indexExpr : arrayExpr.getIndices()) {
                        compileExpr(indexExpr);
                    }

                    compileExpr(valueExpr);
                    emit(SET_ARRAY_ELEMENT, arrayExpr.getIndices().size());
                }
            }


            case PrintStatement print -> {
                /* The VM contains a {@code PRINT} instruction that prints a single
                   operand from the operand stack, however our language contains a
                   n-ary {@code print} statement.  We must, then, implement the
                   {@code print} statement as many {@code PRINT}s.  */
                print.getExpressions().forEach(expr -> {
                    compileExpr(expr);
                    emit(PRINT);
                });
            }

            case ScanStatement scanStatement -> {
                var variableInstruction = getVarInsn(scanStatement.getVariableInformation());
                emit(SCAN);
                if (variableInstruction.getOpcode().equals(GET_GLOBAL))
                    emit(SET_GLOBAL, variableInstruction.getArg1());
                else
                    emit(SET_LOCAL, variableInstruction.getArg1());
            }

            case ReturnStatement ret -> {
                if (ret.getExpression() != null) {
                    compileExpr(ret.getExpression());
                    emit(RETURN);
                }
//                } else
//                    emit(RETURN_VOID);  we dont have void for now...
            }

            case FunctionDeclaration fn -> {
                var newVarSetter = declareVariable(fn.getVariableInformation());
                var fnId = compileFunction(fn);
                emit(BUILD_CLOSURE, fnId);
                emit(newVarSetter);
            }

            case VarDeclaration varDeclaration -> {
                if (varDeclaration.getArrayDeclaration() != null) {
                    // Get the first dimension size
                    Expression firstDim = varDeclaration.getArrayDeclaration().getDimensions().get(0);
                    compileExpr(firstDim);  // This pushes the size onto stack

                    // Create array with specified size
                    emit(INIT_ARRAY_WITH_SIZE, 1);  // New instruction that takes size from stack

                    var variableInstruction = declareVariable(varDeclaration.getVariable());
                    emit(variableInstruction.getOpcode(), variableInstruction.getArg1());
                }
                else
                    declareVariable(varDeclaration.getVariable());
            }

            case WhileLoop whileLoop -> compileWhileLoop(whileLoop);
            case ForLoop forLoop -> compileForLoop(forLoop);
            case DoWhileLoop doWhileLoop -> compileDoWhileLoop(doWhileLoop);
            case IfStatement ifStmt -> compileIfStatement(ifStmt);

            case StatementList block -> compileBlock(block);

            default -> throw new IllegalStateException("Unexpected value: " + statement);
        }

    }


    private void compileWhileLoop(WhileLoop loop) {
        // start of the loop, INSTRUCTION POINTER where the loop condition starts
        var conditionIp = blob.getCode().code().size();

        compileExpr(loop.getCondition()); // example: while(x < 10), we compile the "x < 10" condition

        // Add conditional jump to end (will patch later)
        // Skip the loop if the condition is false
        // var jumpToEndIp is
        var jumpToEndIp = emit(JUMP_IF_FALSE, 0);  // 0 is temporary

        // First we compiled the condition, now we compile the BODY !
        // the statements inside the loop are compiled into INSTRUCTIONS!
        compileBlock(loop.getBody());

        // Jump back to condition
        emit(JUMP, conditionIp);

        // Get position after loop, point in the bytecode where EXECUTION SHOULD RESUME if the while condition evaluates to FALSE
        var afterLoopIp = blob.getCode().code().size();

        // Patch the conditional jump
        blob.getCode().code().get(jumpToEndIp).setArg1(afterLoopIp);
    }

    private void compileDoWhileLoop(DoWhileLoop loop) {
        // Mark start of loop body
        var bodyStartIp = blob.getCode().code().size();

        // Compile loop body
        compileBlock(loop.getBody());

        // Compile condition
        compileExpr(loop.getCondition());

        // Jump back to start if condition is true
        emit(JUMP_IF_TRUE, bodyStartIp);
    }

    private void compileForLoop(ForLoop loop) {
        // Compile initialization if present
        if (loop.getInitialization() != null) {
            compileStatement(loop.getInitialization());
        }

        // Mark start of condition
        var conditionIp = blob.getCode().code().size();

        // Compile condition if present, or push true if no condition
        if (loop.getCondition() != null) {
            compileExpr(loop.getCondition());
        } else {
            // No condition = infinite loop
            var constIndex = blob.getCode().constantTable().size();
            blob.getCode().constantTable().add(1.0); // true
            emit(PUSH_CONSTANT, constIndex);
        }

        // Add conditional jump to end (will patch later)
        var jumpToEndIp = emit(JUMP_IF_FALSE, 0);

        // Compile loop body
        compileBlock(loop.getBody());

        // Position where update code goes
        var updateIp = blob.getCode().code().size();

        // Compile update if present
        if (loop.getUpdate() != null) {
            compileStatement(loop.getUpdate());
        }

        // Jump back to condition check
        emit(JUMP, conditionIp);

        // Get position after loop
        var afterLoopIp = blob.getCode().code().size();

        // Patch the conditional jump
        blob.getCode().code().get(jumpToEndIp).setArg1(afterLoopIp);
    }

    private void compileIfStatement(IfStatement ifStmt) {
         /* The control flow how i made it should works like this:

    For if without else:
        evaluate condition
        JUMP_IF_FALSE -> end of if
        then-statements
        end of if

    For if with else:
        evaluate condition
        JUMP_IF_FALSE -> start of else
        then-statements
        JUMP -> end of if
        else-statements
        end of if
*/
        // Compile condition
        compileExpr(ifStmt.getCondition());

        // We need to jump to else if condition is false
        // We don't know where 'else' will be yet, so use 0 as placeholder
        var jumpOverThenIp = emit(JUMP_IF_FALSE, 0);

        // Compile 'then' block
        compileBlock(ifStmt.getIfStatements());

        if (ifStmt.getElseStatements() != null) {
            // If we have an else block, we need to jump over it after executing the 'then' block
            var jumpOverElseIp = emit(JUMP, 0);

            // Now we know where 'else' starts!!! Mark where the else block begins
            var elseStartIp = blob.getCode().code().size();

            // Patch the jump-if-false to jump to the else block
            blob.getCode().code().get(jumpOverThenIp)       // get instruction at position 3 (for example 3)
                    .setArg1(elseStartIp);                  // Change it's 0 to 7 for example

            // Compile else block
            if (ifStmt.getElseStatements().getStatements() != null)
                compileBlock(ifStmt.getElseStatements());

            // Mark the end of the entire if statement
            var afterIfIp = blob.getCode().code().size();

            // Patch the jump over the else block
            blob.getCode().code().get(jumpOverElseIp).setArg1(afterIfIp);
        } else {
            // If there's no else block, just patch the jump-if-false to jump to the end
            var afterIfIp = blob.getCode().code().size();
            blob.getCode().code().get(jumpOverThenIp).setArg1(afterIfIp);
        }
    }


    /**
     * Emit code to compute the expression {@code expr} and leave its result
     * as the top operand of the operand stack.  If the stack depth before
     * executing the code emitted by this function is {@code n}, then, after
     * executing the code emitted by this function, the stack depth will be
     * {@code n + 1}, i.e. only a single extra value—the result of the
     * expression—will be on the stack, and it will be on the top.
     *
     * <p><b>Note:</b> Calls of {@code void} functions <i>will</i> generate an
     * extra operand on the operand stack, but that operand <i>will not</i> be
     * usable in any operation.
     *
     * @param expression Expression AST to translate.
     */
    private void compileExpr(Expression expression) {
        switch (expression) {
            case ErrorExpr ignored -> throw new IllegalStateException();

            case FunctionCall call -> {
                compileExpr(call.getFunctionName());
                call.getArguments().forEach(this::compileExpr);
                emit(FUNCTION_CALL, call.getArguments().size());
            }
            case NumberInformation numberInformation -> {
                // So here i add the number to CONSTANT TABLE, and emit PUSH_CONSTANT instruction
                var constantIndex = blob.getCode().constantTable().size();
                blob.getCode().constantTable().add(numberInformation.getValue());
                emit(PUSH_CONSTANT, constantIndex);
            }
            case BooleanInformation booleanInformation -> {
                var constantIndex = blob.getCode().constantTable().size();

                if (booleanInformation.getValue().equals("true")) {
                    blob.getCode().constantTable().add(true);
                } else {
                    blob.getCode().constantTable().add(false);
                }
                emit(PUSH_CONSTANT, constantIndex);
            }

            case VariableInformation variableInformation -> {
                emit(getVarInsn(variableInformation));
            }
            case ArrayExpression arrayExpr -> {
                // First get the array variable
                emit(getVarInsn(arrayExpr.getVariableInformation()));
                // Then evaluate all index expressions
                for (Expression index : arrayExpr.getIndices()) {
                    compileExpr(index);
                }
                emit(GET_ARRAY_ELEMENT, arrayExpr.getIndices().size());
            }

            case Expression binaryExpr -> {
                /* Must not be a subclass.  */
                assert binaryExpr.getClass() == Expression.class;

                if (binaryExpr.getOperation() == Operation.AND) {
                    compileExpr(binaryExpr.getLhs());
                    int falseLabel = emit(JUMP_IF_FALSE, 0);
                    compileExpr(binaryExpr.getRhs());
                    int endLabel = emit(JUMP, 0);

                    // Add false constant to table if it doesn't exist
                    int falseIdx = blob.getCode().constantTable().indexOf(false);
                    if (falseIdx == -1) {
                        falseIdx = blob.getCode().constantTable().size();
                        blob.getCode().constantTable().add(false);
                    }

                    // Set up jump labels
                    int falsePos = blob.getCode().code().size();
                    emit(PUSH_CONSTANT, falseIdx);
                    blob.getCode().code().get(falseLabel).setArg1(falsePos);

                    // Mark end of block
                    int endPos = blob.getCode().code().size();
                    blob.getCode().code().get(endLabel).setArg1(endPos);
                } else if (binaryExpr.getOperation() == Operation.OR) {
                    compileExpr(binaryExpr.getLhs());
                    int trueLabel = emit(JUMP_IF_TRUE, 0);

                    // If lhs is true, we can skip rhs and jump to end
                    compileExpr(binaryExpr.getRhs());

                    int endLabel = emit(JUMP, 0);
                    int truePos = blob.getCode().code().size();

                    // Add true constant to table if it doesn't exist
                    int trueIdx = blob.getCode().constantTable().indexOf(true);
                    if (trueIdx == -1) {
                        trueIdx = blob.getCode().constantTable().size();
                        blob.getCode().constantTable().add(true);
                    }

                    // Set up jump labels for OR operation
                    emit(PUSH_CONSTANT, trueIdx);
                    blob.getCode().code().get(trueLabel).setArg1(truePos);

                    // Mark end of block
                    int endPos = blob.getCode().code().size();
                    blob.getCode().code().get(endLabel).setArg1(endPos);
                } else {
                    // Handling arithmetic and comparison operations....
                    compileExpr(binaryExpr.getLhs());
                    compileExpr(binaryExpr.getRhs());

                    emit(switch (binaryExpr.getOperation()) {
                        // Arithmetic
                        case PLUS -> ADD;
                        case DIVIDE -> DIVIDE;
                        case MULTIPLY -> MULTIPLY;
                        case MINUS -> SUBTRACT;
                        case MOD -> MOD;
                        case EXP -> RAISE;

                        // Comparisons
                        case LESS -> LESS;
                        case LESS_OR_EQUALS -> LESS_OR_EQUALS;
                        case EQUALS -> EQUALS;
                        case NOT_EQUALS -> NOT_EQUALS;
                        case GREATER -> GREATER;
                        case GREAT_OR_EQUALS -> GREATER_OR_EQUALS;
                        
                        default ->
                                throw new IllegalArgumentException("Unsupported operation: " + binaryExpr.getOperation());
                    });
                }
            }
        }
    }
}
