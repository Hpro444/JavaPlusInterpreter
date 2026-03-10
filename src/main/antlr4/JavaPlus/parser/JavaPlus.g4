grammar JavaPlus;

start : statement* EOF ;

statement
    : varDeclaration STATEMENT_TERMINATOR
    | assignment STATEMENT_TERMINATOR
    | ifStatement
    | whileLoop
    | doWhileLoop STATEMENT_TERMINATOR
    | forLoop
    | functionDeclaration
    | returnStatement STATEMENT_TERMINATOR
    | printStatement STATEMENT_TERMINATOR
    | scanStatement STATEMENT_TERMINATOR
    | block
    ;

expression
    : logicalExpression
    ;

logicalExpression
    : init=relationalExpression ( op+=(AND | OR) rest+=relationalExpression )*
    ;

relationalExpression
    : init=additiveExpression ( op+=(LESS | LESS_OR_EQUALS | EQUALS | NOT_EQUALS | GREATER | GREAT_OR_EQUALS) rest+=additiveExpression )*
    ;

additiveExpression
    : init=multiplicativeExpression ( op+=(PLUS | MINUS) rest+=multiplicativeExpression )*
    ;

multiplicativeExpression
    : init=atoms (op+=(MULTIPLY | DIVIDE | MOD | EXP) rest+=atoms)*
    ;

// num andrija [i+1][5+j]
varDeclaration
    : type=(BOOL | NUM) VARIABLE_NAME
      arrayDeclaration?     // if we want to declare an array
    ;

assignment
    : leftHandSide ASSIGN expression
    ;

leftHandSide
    : VARIABLE_NAME
    | arrayExpression
    | varDeclaration
    ;

arrayDeclaration
    :(ARRAY_START inside_array+=expression ARRAY_END)+  // indeces: [1][66][888]  1,66,888,  mora da stoji neki expression, bezi, ne mogu da pravim i za bez
    ;

// if (a > 5 && b < 7) {}

ifStatement
    : IF OPEN_BRACKET condition=expression CLOSED_BRACKET BLOCK_START statements_for_if+=statement* BLOCK_END
      (ELSE BLOCK_START statements_for_else+=statement* BLOCK_END)?
    ;

doWhileLoop
    : DO BLOCK_START content_inside_do+=statement* BLOCK_END WHILE OPEN_BRACKET condition+=expression CLOSED_BRACKET
    ;

whileLoop
    : WHILE OPEN_BRACKET condition=expression CLOSED_BRACKET
    BLOCK_START
    content_inside_while+=statement*
    BLOCK_END
    ;

// for (int i = 0; i < 5 && i > 10; i++,i+=2){}

forLoop
    : FOR OPEN_BRACKET
        init=assignment? STATEMENT_TERMINATOR
        condition=expression? STATEMENT_TERMINATOR
        update_rule=assignment? CLOSED_BRACKET
      BLOCK_START
      content_inside_for += statement*
      BLOCK_END
    ;


functionDeclaration
    : type=(BOOL | NUM) function_name=VARIABLE_NAME OPEN_BRACKET
      (paramTypes+=(BOOL | NUM) paramNames+=VARIABLE_NAME (COMMA paramTypes+=(BOOL | NUM)? paramNames+=VARIABLE_NAME?)*)? CLOSED_BRACKET
      BLOCK_START statement* returnStatement STATEMENT_TERMINATOR BLOCK_END
    ;

arrayExpression
    : VARIABLE_NAME (ARRAY_START rest+=expression* ARRAY_END)*;

functionCall
    : VARIABLE_NAME OPEN_BRACKET (expression (COMMA expression)*)? CLOSED_BRACKET
    ;

returnStatement
    : RETURN expression
    ;

printStatement
    : PRINT OPEN_BRACKET expression (COMMA expression)* CLOSED_BRACKET
    ;

scanStatement
    : SCAN OPEN_BRACKET VARIABLE_NAME CLOSED_BRACKET
    ;

block: BLOCK_START statement* BLOCK_END;

atoms
    : primary
    | functionCall
    | arrayExpression
    ;

primary
    : VARIABLE_NAME                             #VariableInformation
    | MINUS? NUMBER                             #NumberInformation
    | NOT? LOGICALVALUE                              #LogicalInformation
    | OPEN_BRACKET expression CLOSED_BRACKET    #Open_Close
    ;

// fragmenti su slova, tokeni su reci, pravila su recenice xd
fragment DIGIT : [0-9];
fragment LETTER : [a-zA-Z];

NUM : 'num';
BOOL : 'bool';
//STRING : 'str';
//CHAR : 'char';
//VOID : 'void';

IF : 'if';
ELSE : 'else';
ELSE_IF : 'elif';
DO : 'do';
WHILE : 'while';
FOR : 'for';
FUNCTION : 'fun';
RETURN : 'ret';

AND: 'and';
OR: 'or';
NOT: 'not';

PLUS: '+';
MINUS: '-';
MULTIPLY: '*';
DIVIDE: '/';
MOD: '%';
EXP: '^';

PRINT: 'print';
SCAN: 'scan';

LESS: '<';
LESS_OR_EQUALS: '<=';
EQUALS: '==';
NOT_EQUALS: '!=';
GREATER: '>';
GREAT_OR_EQUALS: '>=';

ASSIGN: '=';
COMMA: ',';
STATEMENT_TERMINATOR: ';';

OPEN_BRACKET: '(';
CLOSED_BRACKET: ')';
BLOCK_START: '{';
BLOCK_END: '}';

ARRAY_START: '[';
ARRAY_END: ']';


LOGICALVALUE:  'true' | 'false';
NUMBER: DIGIT+ ('.' DIGIT+)?;


VARIABLE_NAME : (LETTER|'_') (DIGIT|LETTER|'_')* ;



SPACES: [ \u000B\t\r\n\p{White_Space}] -> skip;
COMMENT: '/*' .*? '*/' -> skip;
LINE_COMMENT: '#' ~[\r\n]* -> skip;
