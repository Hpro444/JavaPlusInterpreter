package main.java.main.vm;

import main.javaplus.JavaPlus;

import java.util.ArrayList;
import java.util.Scanner;

import main.vm.Value;

/**
 * A VM for executing various {@link Blob}s.
 */
public class VM {
    /**
     * Wider compilation (and execution) context.
     */
    private JavaPlus javaPlus;

    /**
     * @param context Context to interpret in.
     */
    public VM(JavaPlus context) {
        this.javaPlus = context;
    }

    /**
     * Table of global values.
     */
    private ArrayList<Value> globals = new ArrayList<>();

    /**
     * Execute a single blob, concluding when it reaches {@link
     * Instruction.Code#FINISH_OUTER <code>FINISH_OUTER</code>}.
     *
     * <p> Also grows the global table, as needed.
     *
     * @param blob Code to execute.
     */
    public void run(Blob blob) {
        /* VM state.  */
        var ip = 0;
        var callstack = new ArrayList<BlobInvocation>();

        /* Grow the global table.  If the global count has increased, the code
           we are about to run will reference new slots.  */
        while (globals.size() < javaPlus.getGlobalCount())
            globals.add(null);

        /* Prepare the outer invocation.  */
        callstack.add(new BlobInvocation(blob));

        /* VM main loop.  */
        for (; ; ) {
            /* Extract information related to the currently-executing function.
               Most instructions will use these.  */
            var frame = callstack.getLast();
            var stack = frame.getOperandStack();
            var code = frame.getBlob().code();
            var constants = frame.getBlob().constantTable();
            var upvals = frame.getUpvalues();
            var locals = frame.getLocals();

            /* Fetch the current instruction.  */
            var instruction = code.get(ip++);
            var op = instruction.getOpcode();
            /* ... and interpret it.  */
            switch (op) {
                case ADD, DIVIDE, MULTIPLY, RAISE, SUBTRACT, MOD -> {
                    /* Pop right-hand side (top of the stack).  */
                    var rhs = ((Value.Number) stack.getLast()).number();
                    stack.removeLast();
                    /* Pop left-hand side (right under the top).  */
                    var lhs = ((Value.Number) stack.getLast()).number();
                    stack.removeLast();

                    /* Compute the result, and push it back on the stack.  */
                    stack.add(new Value.Number(switch (op) {
                        case ADD -> lhs + rhs;
                        case SUBTRACT -> lhs - rhs;
                        case MULTIPLY -> lhs * rhs;
                        case DIVIDE -> lhs / rhs;
                        case RAISE -> Math.pow(lhs, rhs);
                        case MOD -> lhs % rhs;
                        default ->
                            /* Impossible, save for a bug.  */
                                throw new IllegalArgumentException(op.name());
                    }));
                }

                case EQUALS -> {
                    if (stack.size() < 2) {
                        throw new IllegalStateException("Not enough elements on stack.");
                    }

                    var rhs = stack.removeLast();
                    var lhs = stack.removeLast();

                    checkTypes(lhs, rhs);

                    boolean result = returnResult(lhs, rhs);

                    stack.add(new Value.Bool(result));
//                    System.out.println("EQUAL result: " + result);
                }
                case NOT_EQUALS -> {
                    if (stack.size() < 2) {
                        throw new IllegalStateException("Not enough elements on stack.");
                    }

                    var rhs = stack.removeLast();
                    var lhs = stack.removeLast();

                    checkTypes(lhs, rhs);

                    System.out.println(lhs + "\n" + rhs);
                    boolean result = !returnResult(lhs, rhs);

                    stack.add(new Value.Bool(result));
//                    System.out.println("EQUAL result: " + result);
                }
                case LESS -> {
                    if (stack.size() < 2) {
                        throw new IllegalStateException("LESSER: empty stack.");
                    }

                    var rhs = stack.removeLast();
                    var lhs = stack.removeLast();

                    checkTypesAndCast(lhs, rhs);

                    var result = ((Value.Number) lhs).number() < ((Value.Number) rhs).number();

                    stack.add(new Value.Bool(result));
//                    System.out.println("LESSER result: " + result);
                }
                case GREATER -> {
                    if (stack.size() < 2) {
                        throw new IllegalStateException("GREATER: empty stack.");
                    }

                    var rhs = stack.removeLast();
                    var lhs = stack.removeLast();

                    checkTypesAndCast(lhs, rhs);

                    var result = ((Value.Number) lhs).number() > ((Value.Number) rhs).number();

                    stack.add(new Value.Bool(result));
//                    System.out.println("GREATER result: " + result);
                }
                case LESS_OR_EQUALS -> {
                    if (stack.size() < 2) {
                        throw new IllegalStateException("LESS_OR_EQUALS: empty stack.");
                    }

                    var rhs = stack.removeLast();
                    var lhs = stack.removeLast();

                    checkTypesAndCast(lhs, rhs);

                    boolean result = ((Value.Number) lhs).number() <= ((Value.Number) rhs).number();

                    stack.add(new Value.Bool(result));
//                    System.out.println("LESS_OR_EQUALS result: " + result);
                }
                case GREATER_OR_EQUALS -> {
                    if (stack.size() < 2) {
                        throw new IllegalStateException("GREATER_OR_EQUALS: empty stack.");
                    }

                    var rhs = stack.removeLast();
                    var lhs = stack.removeLast();

                    checkTypesAndCast(lhs, rhs);

                    boolean result = ((Value.Number) lhs).number() >= ((Value.Number) rhs).number();

                    stack.add(new Value.Bool(result));
//                    System.out.println("GREATER_OR_EQUALS result: " + result);
                }

                case JUMP -> ip = instruction.getArg1();
                case JUMP_IF_FALSE -> {
                    if (stack.isEmpty() || !(stack.getLast() instanceof Value.Bool(boolean bool))) {
                        throw new IllegalStateException(
                                "Can't jump, I don't know why, I don't care" + stack);
                    }
                    stack.removeLast();
                    if (!bool)
                        ip = instruction.getArg1();
                }
                case JUMP_IF_TRUE -> {
                    if (stack.isEmpty() || !(stack.getLast() instanceof Value.Bool(boolean bool))) {
                        throw new IllegalStateException("Can't jump, I don't know why, I don't care" + stack);
                    }
                    stack.removeLast();
                    if (bool)
                        ip = instruction.getArg1();
                }


                /* Get and push a global.  */
                case GET_GLOBAL -> {
//                    stack.add(globals.get(instruction.getArg1()));    Won't use this original, because we need the prints

                    var index = instruction.getArg1();
                    var value = globals.get(index);
                    if (value == null) {
                        throw new IllegalStateException("GET_GLOBAL returns value = null " + index);
                    }

                    stack.add(value);
//                    System.out.println("GET_GLOBAL adds value on stack: " + value);
                }
                /* Get and push a local.  */
                case GET_LOCAL -> {
                    stack.add(locals[instruction.getArg1()]);
                }
                /* Get and push an upvalue.  */
                case GET_UPVALUE -> stack.add(upvals[instruction.getArg1()]);
                /* Pop and save a global.  */
                case SET_GLOBAL -> {

                    globals.set(instruction.getArg1(), stack.getLast());
                    stack.removeLast();
                }
                /* Pop and save a local.  */
                case SET_LOCAL -> {
                    locals[instruction.getArg1()] = stack.getLast();
                    stack.removeLast();
                }


            /* No analog for upvalues - as all values are immutable, and those
               are initialized in BUILD_CLOSURE, there's never a need to modify
               the upvalue table.  */

                /* Create a vector of values.  */
                // works for 1d array
                case INIT_ARRAY -> {
                    var cnt = instruction.getArg1();
                    var elements = new ArrayList<>(stack.subList(stack.size() - cnt, stack.size()));
                    for (int i = 0; i < cnt; i++)
                        stack.removeLast();
                    stack.add(new Value.Vector(elements));
                }

                /* Extract a vector element.  */
                case GET_ARRAY_ELEMENT -> {
                    // Get the index first
                    int index = (int)((Value.Number)stack.getLast()).number();
                    stack.removeLast();

                    // Get the array
                    Value array = stack.getLast();
                    stack.removeLast();

                    if (!(array instanceof Value.Vector)) {
                        throw new IllegalStateException("Trying to index into non-array value");
                    }

                    Value.Vector vector = (Value.Vector)array;
                    if (index < 0 || index >= vector.elements().size()) {
                        throw new IndexOutOfBoundsException("Index " + index + " out of bounds");
                    }

                    // Push the ELEMENT onto the stack, not the whole array
                    stack.add(vector.elements().get(index));
                }

                case SET_ARRAY_ELEMENT -> {
                    /* Pop the index and value from the stack.  */
                    var value = stack.getLast();
                    stack.removeLast();

                    var index = ((Value.Number) stack.getLast()).number();
                    stack.removeLast();

                    /* Ensure the value is a vector.  */
                    var vector = stack.getLast();
                    stack.removeLast();

                    if (!(vector instanceof Value.Vector)) {
                        throw new IllegalStateException("Expected a vector for SET_ARRAY_ELEMENT.");
                    }

                    var elements = ((Value.Vector) vector).elements();
                    System.out.println(elements);
                    /* Ensure index is within bounds.  */
                    if (index < 0 || index >= elements.size()) {
                        throw new IndexOutOfBoundsException("Index out of bounds: " + index);
                    }

                    /* Set the array element at the specified index.  */
                    elements.set((int) index, value);
                }

                case INIT_ARRAY_WITH_SIZE -> {
                    // Get SIZE from stack
                    var size = (int)((Value.Number)stack.getLast()).number();
                    stack.removeLast();

                    // Create array with null/0 elements
                    var elements = new ArrayList<Value>(size);
                    for (int i = 0; i < size; i++) {
                        elements.add(new Value.Number(0.0));  // Initialize with 0
                    }

                    stack.add(new Value.Vector(elements));
                }


                /* Get and push a constant.  */
                case PUSH_CONSTANT -> {
//                    stack.add(new Value.Number(constants.get(instruction.getArg1())));
                    var constant = constants.get(instruction.getArg1());
                    if (constant instanceof Double d) {
                        stack.add(new Value.Number(d));
                    } else if (constant instanceof Boolean b) {
                        stack.add(new Value.Bool(b));
                    } else {
                        throw new IllegalStateException(
                                "I don't know this type: " + constant);
                    }

                }

                case POP -> stack.removeLast();



            /* Terminate this VM run (but not the program - we have a
               REPL).  */
                case FINISH_OUTER -> {
                    /* This must be called from the toplevel.  */
                    assert callstack.size() == 1;
                /* We must've just read the last instruction (ip is
                   post-incremented before the 'switch' we're in, so ip == size
                   in that case).  */
                    assert ip == code.size();
                    return;
                }
                /* Print the top of the stack.  */
                case PRINT -> {
                    var val = stack.getLast();
                    stack.removeLast();
                    val.print(System.out);
                    System.out.println();
                }

                case SCAN -> {
                    System.out.println("Enter value to scan: ");
                    var scanner = new Scanner(System.in);
                    String userInput = scanner.nextLine(); // Trim to avoid whitespace issues
                    Value value;

                    try {
                        if (userInput.equalsIgnoreCase("true")) {
                            value = new Value.Bool(true); // Parse to -> bool
                        } else if (userInput.equalsIgnoreCase("false")) {
                            value = new Value.Bool(false);
                        } else {
                            // Attempt to parse as a number
                            value = new Value.Number(Double.parseDouble(userInput)); // Parse to -> num
                        }
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("Invalid input: " + userInput);
                    }

                    stack.add(value); // Add the parsed value to the stack
                }

                /* Return from a function.  */
                case RETURN -> {
                    final var retval = stack.getLast();
                    /* Restore old IP.  */
                    ip = callstack.getLast().getPrevIp();
                    /* Remove the last invocation.  */
                    callstack.removeLast();
                /* Push the result into the now-last, previously second-last
                   invocation.  */
                    callstack.getLast().getOperandStack().add(retval);
                }

                /* Call a closure.  */
                case FUNCTION_CALL -> {
                    /* Arity.  */
                    final var aty = instruction.getArg1();
                    /* Extract the closure and arguments from the stack.  */
                    final var operands = stack.subList(stack.size() - aty - 1,
                            stack.size());
                    /* The closure is the first (deepest) thing extracted.  */
                    final var closure = ((Value.Closure) operands.getFirst());

                    /* Allocate a new local table for this invocation.  */
                    final var newLocals = new Value[closure.localCount()];
                    /* Populate it with function arguments.  */
                    for (int i = 1; i < operands.size(); i++)
                        newLocals[i - 1] = operands.get(i);

                    /* Construct a new invocation.  */
                    final var invoc =
                            new BlobInvocation(closure.code(),
                                       /* As they will never be modified, we
                                          can reuse the same upvalue table
                                          here as we found in the closure.  */
                                    closure.upvalues(),
                                    newLocals,
                                       /* Note that the 'ip' is
                                          post-incremented before this 'switch'
                                          is executed, so 'ip' will refer to
                                          the next instruction.  */
                                    ip);
                /* Add the new invocation to the invocation stack, so that the
                   next iteration executes it.  */
                    callstack.add(invoc);
                /* Reset ip to the start of the instruction.  The old one was
                   saved above.  */
                    ip = 0;
                    /* Pop the arguments and closure.  */
                    for (int i = 0; i < aty + 1; i++)
                        stack.removeLast();
                }

                /* Collect upvalues and build a closure!  */
                case BUILD_CLOSURE -> {
                    var fn = javaPlus.getFunction(instruction.getArg1());
                    var um = fn.getUpvalueMap();
                    /* Allocate the upvalue table.  */
                    var newUpvalues = new Value[um.length];
                    for (int u = 0; u < newUpvalues.length; u++)
                    /* Set upvalue u based on the specification in
                       uvalueMap[u].  */
                        newUpvalues[u] =
                                (switch (um[u].loc()) {
                            /* Fetch the correct table - if loc is UPVALUE,
                               then this is the current upvalue table,
                               otherwise it is the current locals table.  */
                                    case UPVALUE -> upvals;
                                    case LOCAL -> locals;
                                })[/* Extract the right slot.  */ um[u].slot()];
                    /* Push the new closure onto the stack.  */
                    stack.add(new Value.Closure(fn.getCode(),
                            newUpvalues,
                            fn.getLocalCount()));
                }


//                case Instruction.Code.AND -> {
//                    if (stack.size() < 2) {
//                        throw new IllegalStateException("Need at least two operands for AND");
//                    }
//
//                    // Safely cast the last two elements and ensure they're booleans
//                    var rhs = stack.removeLast();
//                    var lhs = stack.removeLast();
//
//                    if (!(lhs instanceof Value.Bool left) || !(rhs instanceof Value.Bool right)) {
//                        throw new IllegalStateException("left and right need to be of type BOOL");
//                    }
//
//                    /// Perform the OR operation and push the result back to the stack
//                    stack.add(new Value.Bool(left.bool() && right.bool()));
//                }
//
//                case Instruction.Code.OR -> {
//                    if (stack.size() < 2) {
//                        throw new IllegalStateException("Need at least two operands for OR");
//                    }
//
//                    // Safely cast the last two elements and ensure they're booleans
//                    var rhs = stack.removeLast();
//                    var lhs = stack.removeLast();
//
//                    if (!(lhs instanceof Value.Bool left) || !(rhs instanceof Value.Bool right)) {
//                        throw new IllegalStateException("Both operands must be of type BOOL for OR");
//                    }
//
//                    /// Perform the OR operation and push the result back to the stack
//                    stack.add(new Value.Bool(left.bool() || right.bool()));
//                }


            }
        }
    }

    private static boolean returnResult(Value lhs, Value rhs) {
        boolean result;
        if (lhs.getClass().getSuperclass().equals(Value.class) || lhs instanceof Value.Number || lhs instanceof Value.Bool) {
            if (lhs instanceof Value.Number) {
                result = Double.compare(((Value.Number) lhs).number(), ((Value.Number) rhs).number()) == 0;
            } else if (lhs instanceof Value.Bool) {
                result = ((Value.Bool) lhs).bool() == ((Value.Bool) rhs).bool();
            } else {
                throw new IllegalStateException("Unsupported type: " + lhs);
            }
        } else {
            System.out.println(lhs.getClass());
            throw new IllegalStateException("Not a subclass of Value");
        }
        return result;
    }


    private static void checkTypes(Object lhs, Object rhs) {
        if (lhs.getClass() != rhs.getClass()) {
            throw new IllegalStateException("Different types. Left: " + lhs + ", Right: " + rhs);
        }
    }

    private static void checkTypesAndCast(Object lhs, Object rhs) {
        if (!(lhs instanceof Value.Number)
                || !(rhs instanceof Value.Number)) {
            throw new IllegalStateException(
                    "LESSER/GREATER requires numbers. Left: " + lhs + ", Right: " + rhs);
        }
    }

}
