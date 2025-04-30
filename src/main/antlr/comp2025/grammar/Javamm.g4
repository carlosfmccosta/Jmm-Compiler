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

/*
importDecl
    : IMPORT name=ID ('.' name=ID)* ';' #ImportDeclaracao
    ;
*/

importDecl
   : IMPORT (path+=ID '.')* name=ID ';' #ImportDeclaracao
   ;


classDecl
    : CLASS name=ID ('extends' superName=ID )? '{' (varDecl)* (methodDecl)* '}'
    ;

varDecl
    : type name=ID ';'
    ;

type
    : name= INT
    | name = 'int[]'
    | name = INT '...'
    | name = BOOLEAN
    | name = STRING
    | name = VOID
    | name = ID
    ;

methodDecl locals[boolean isPublic=false]
    : ((public_='public' {$isPublic=true;})? type name=ID '(' ( param ( ',' param )* )? ')' '{' ( varDecl )* ( stmt )* stmt ';' '}')
    | ((public_='public' {$isPublic=true;})? 'static' type name='main' '(' 'String' '[' ']' ID ')' '{' ( varDecl )* ( stmt )* '}')
    ;

param
    : type name=ID
    ;


stmt
    : '{' stmt* '}' #Chavetas
    | 'if' '(' expr ')' stmt ('else' stmt)? #Ifcondition
    | 'while' '(' expr ')' stmt #While
    | expr ';' #Virgula
    | expr '=' expr ';' #Assignment
    | name=ID '[' expr ']' '=' expr ';' #B
    | RETURN expr #Return
    ;

expr
    : value=INTEGER #IntegerLiteral
    | value='true' #BooleanLiteral // feito 2
    | value='false' #BooleanLiteral // feito 2
    | name=ID #VarRefExpr // feito 2
    | 'this' #This //feito 2
    | '(' expr ')' #Parentesis  // feito 2
    | '!' expr #Negation // feito 2
    | 'new' 'int' '[' expr ']' #ArrayDeclaration // feito 2 (ver nextemp)
    | 'new' name=ID '(' ')' #ID // feito 2 (ver nextemp)
    | expr '.' 'length' #Length // feito 2 (ver nextemp) // apagar e passar para #FunctionCall
    | expr '.' name=ID '(' (expr (',' expr)*)? ')' #FunctionCall // continuar o 2
    | expr '[' expr ']' #ArrayAccess // feito 2 (ver nextemp)
    | '[' ( expr ( ',' expr )* )? ']' #Function // feito 2 (ver nextemp)
    | expr op= ('*' | '/') expr #BinaryOp // Verificar se são Binary Expr
    | expr op= ('+' | '-') expr #BinaryOp // Verificar se são Binary Expr
    | expr op= '<' expr #Less // Verificar se são Binary Expr
    | expr op= '&&' expr #And // Verificar se são Binary Expr
    ;
