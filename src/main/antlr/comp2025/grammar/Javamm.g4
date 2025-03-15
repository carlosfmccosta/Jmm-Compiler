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

INTEGER : [0] | ([1-9][0-9]*) ;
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
    : CLASS name=ID
        '{'
        methodDecl*
        '}'
    ;

varDecl
    : type name=ID ';'
    ;

type
    : name= INT;


methodDecl locals[boolean isPublic=false]
    : (PUBLIC {$isPublic=true;})?
        type name=ID
        '(' param ')'
        '{' varDecl* stmt* '}'
    ;

param
    : type name=ID
    ;

stmt
    : expr '=' expr ';' #AssignStmt //
    | RETURN expr ';' #ReturnStmt
    | IF '(' EXPR ')' STMT (ELSE stmt)? #IfStmt
    | WHILE '(' expr ')' stmt #WhileStmt
    | expr ';' #ExprStmt //para chamadas de metodo como obj.metodo();
    | '{' stmt* '}' #BlockStmt
    ;

expr
    : '(' expr ')' #Parentesis
    | expr '(' (expr (',' expr)*)? ')' #CallExpr
    | expr '[' expr ']' #ArrayAccess
    | expr '.' 'length' #Length
    | '!' expr #Negation //
    | expr op= ('*' | '/') expr #BinaryOp //
    | expr op= ('+' | '-') expr #BinaryOp //
    | expr op= ('<' | '>') expr #BinaryOp //
    | expr op= ('<=' | '>=' | '==' | '!=' | '+=' | '-=' | '*=' | '/=') expr #BinaryOp //
    | expr op='&&' expr #BinaryOp
    | expr op='||' expr #BinaryOp
    | value=INTEGER #IntegerLiteral //
    | value='true' #BooleanLiteral //
    | value='false' #BooleanLiteral //
    | name=ID #VarRefExpr //
    ;
