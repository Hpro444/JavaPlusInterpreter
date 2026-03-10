package main.java.main.javaplus.ast;

// // Operators
//PLUS: '+';
//MINUS: '-';
//MULTIPLY: '*';
//DIVIDE: '/';
//MOD: '%';
//EXP: '^';

import JavaPlus.parser.JavaPlusLexer;

public enum Operation {
        // Arithmetic operators
        PLUS("+"),
        MINUS("-"),
        MULTIPLY("*"),
        DIVIDE("/"),
        MOD("%"),
        EXP("^"),

        // Relational operators
        LESS("<"),
        LESS_OR_EQUALS("<="),
        EQUALS("=="),
        NOT_EQUALS("!="),
        GREATER(">"),
        GREAT_OR_EQUALS(">="),

        // Logical operators
        AND("and"),
        OR("or"),
        NOT("not"),

        // Other types
        VALUE(null);  // VALUE can represent constants or other literal values

        public final String label;

        Operation(String label) {
                this.label = label;
        }


}