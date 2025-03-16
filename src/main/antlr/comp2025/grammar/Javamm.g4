grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

CLASS : 'class' ;
INT : 'int' ;
PUBLIC : 'public' ;
RETURN : 'return' ;
IMPORT : 'import' ;
IF : 'if' ;
ELSE : 'else' ;
WHILE : 'while' ;
BOOLEAN : 'boolean';
STRING : 'String';
VOID : 'void';

INTEGER : '0' | ([1-9][0-9]*) ;
ID : [a-zA-Z$_]([a-zA-Z_$0-9])* ;

ONELINE_COMMENT : '//' .*? '\n' -> skip ;
MULTILINE_COMMENT : '/*' .*? '*/' -> skip ;

WS : [ \t\n\r\f]+ -> skip ;

program
    : (importDecl)* classDecl EOF
    ;


importDecl
    : IMPORT ID ('.' ID)* ';'
    ;

classDecl
    : CLASS name=ID ('extends' ID )? '{' (varDecl)* (methodDecl)* '}'
    ;

varDecl
    : type name=ID ';'
    ;

type
    : name= INT
    | name = INT '[' ']'
    | name = INT '...'
    | name = BOOLEAN
    | name = STRING
    | name = VOID
    | name = ID
    ;

methodDecl locals[boolean isPublic=false]
    : ('public')? type name=ID '(' ( param ( ',' param )* )? ')' '{' ( varDecl )* ( stmt )* 'return' expr ';' '}'
    | ('public')? 'static' 'void' name='main' '(' 'String' '[' ']' ID ')' '{' ( varDecl )* ( stmt )* '}'
    ;

param
    : type name=ID
    ;

stmt
    : '{' stmt* '}'
    | 'if' '(' expr ')' stmt ('else' stmt)?
    | 'while' '(' expr ')' stmt
    | expr ';'
    | name = ID '=' expr ';'
    | name = ID '[' expr ']' '=' expr ';'
    ;

expr
    : value=INTEGER #IntegerLiteral
    | value='true' #BooleanLiteral //
    | value='false' #BooleanLiteral //
    | name=ID #VarRefExpr //
    | 'this' #This
    | '(' expr ')' #Parentesis
    | '!' expr #Negation
    | 'new' 'int' '[' expr ']' #ArrayDeclaration
    | 'new' ID '(' ')' #ID
    | expr '.' 'length' #Length
    | expr '.' ID '(' (expr (',' expr)*)? ')' #FunctionCall
    | expr '[' expr ']' #ArrayAccess
    | '[' ( expr ( ',' expr )* )? ']' #Function
    | expr op= ('*' | '/') expr #BinaryOp //
    | expr op= ('+' | '-') expr #BinaryOp //
    | expr op= ('<' | '>') expr #BinaryOp //
    | expr op= ('<=' | '>=' | '==' | '!=' | '+=' | '-=' | '*=' | '/=') expr #BinaryOp //
    | expr op='&&' expr #BinaryOp
    | expr op='||' expr #BinaryOp
    | value='true' #BooleanLiteral //
    | value='false' #BooleanLiteral //
    | name=ID #VarRefExpr //
    ;

