package main.java.main.vm;

import lombok.Data;

/**
 * VM instruction.
 *
 * <p>Documentation of the operations reuses Forth stack effect notation.  For
 * instance, if we say {@code ( l r -- l*r )}, then the opreation will take
 * two stack elements {@code l} and {@code r}, such that {@code l} is under
 * {@code r}, remove them from the stack, and leave their product instead of
 * them.
 */
@Data
public final class Instruction {

    public enum Code {
        // Arithmetic Operations
        ADD,
        SUBTRACT,
        MULTIPLY,
        DIVIDE,
        RAISE,
        MOD,

        // Comparison
        LESS,
        LESS_OR_EQUALS,
        EQUALS,
        NOT_EQUALS,
        GREATER,
        GREATER_OR_EQUALS,

        INIT_ARRAY,
        SET_ARRAY_ELEMENT,
        GET_ARRAY_ELEMENT,
        INIT_ARRAY_WITH_SIZE,

        // Function and Return
        FUNCTION_CALL(1),
        RETURN,
        //        RETURN_VOID,
        BUILD_CLOSURE(1),

        AND,
        OR,

        //////// JUUUUUUUMP
        JUMP(1),            // Takes 1 argument: where to jump to
        JUMP_IF_FALSE(1),   // Takes 1 argument: where to jump to if condition is false
        JUMP_IF_TRUE(1),    // Takes 1 argument: where to jump to if condition is true


        // Stack Operations
        // Rade sa glavnim EXECUTION stackom, dodaju na stack ili skidaju sa njega
        PUSH_CONSTANT(1),
        POP,

        // Local variable handling.
        // Dupla operacija !!!!!    SET_LOCAL(4) uzima vrednost sa VRHA EXECUTION STEKA, i stavlja je u LOCAL VARIABLE SLOT 4 (kao smo uradili array[4] = stack.pop())
        SET_LOCAL(1),
        // Dupla operacija !!!!!    GET_LOCAL(4) cita vrednost iz LOCAL SLOT 4 (kao da smo uradili array[4] i pristupili vrednosti tu), i onda DODAJE NA EXECUTION STACK
        GET_LOCAL(1),

        // Global variable handling.
        // sve isto rade kao i ove gore, ali sa globalnim variable slotovima
        SET_GLOBAL(1),
        GET_GLOBAL(1),

        // Upvalue handling.
        GET_UPVALUE(1),


        // Others
        PRINT,
        SCAN,

        FINISH_OUTER,
        ;

        /**
         * Number of arguments this instructions of this opcode take.
         */
        public final int argCount;

        /**
         * Construct an opcode which takes no values.
         */
        Code() {
            this(0);
        }

        /**
         * @param argCount Number of arguments instructions of this opcode
         *                 take.  Note that this is different to the number
         *                 of operands an instruction takes.
         */
        Code(int argCount) {
            this.argCount = argCount;
        }
    }


    private final Code opcode;  // JUMP, JUMP_IF_FALSE etc... Literally, instructions what to do!
    /**
     * Argument for this instruction, if applicable.
     */
    private int arg1 = -1;

    /**
     * Construct a zero-argument instruction.
     *
     * @param opcode Opcode of this instruction.
     */
    public Instruction(Code opcode) {
        assert opcode.argCount == 0;
        this.opcode = opcode;
    }

    /**
     * Construct a one-argument instruction.
     *
     * @param opcode Opcode of this instruction.
     * @param arg1   Argument to this instruction.
     */
    public Instruction(Code opcode, int arg1) {
        assert opcode.argCount == 1;
        this.opcode = opcode;
        this.arg1 = arg1;
    }

    /**
     * @param arg1 New argument to this instruction.
     */
    public void setArg1(int arg1) {
        assert opcode.argCount >= 1;
        this.arg1 = arg1;
    }

    @Override
    public String toString() {
        var s = new StringBuilder();
        s.append(opcode);
        if (opcode.argCount >= 1) s.append(" ").append(arg1);
        return s.toString();
    }
}
