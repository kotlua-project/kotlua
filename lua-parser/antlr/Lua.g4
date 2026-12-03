grammar Lua;

expressionOrStatements
    : exp EOF       # SingleExpInput
    | chunk EOF     # StatementsInput
    ;

chunk
    : stat* retstat?
    ;

block
    : chunk
    ;

stat
    : ';'                                                       # EmptyStat
    | varlist '=' explist                                       # AssignStat
    | functioncall                                              # FunctionCallStat
    | label                                                     # LabelStat
    | 'break'                                                   # BreakStat
    | 'goto' name                                               # GotoStat
    | 'do' block 'end'                                          # DoStat
    | 'while' exp 'do' block 'end'                              # WhileStat
    | 'repeat' block 'until' exp                                # RepeatStat
    | 'if' cond=exp 'then' thenBlock=block
      ('elseif' elseifCond+=exp 'then' elseifBlock+=block)*
      ('else' elseBlock=block)?
      'end'                                                     # IfStat
    | 'for' name '=' exp ',' exp (',' exp)? 'do' block 'end'    # NumericForStat
    | 'for' namelist 'in' explist 'do' block 'end'              # GenericForStat
    | 'function' funcname funcbody                              # FunctionDeclStat
    | 'local' 'function' name funcbody                          # LocalFunctionDeclStat
    | 'global' 'function' name funcbody                         # GlobalFunctionDeclStat
    | 'local' attnamelist ('=' explist)?                        # LocalVarDeclStat
    | 'global' attnamelist ('=' explist)?                       # GlobalVarDeclStat
    | 'global' attrib? '*'                                      # GlobalWildcardStat
    | 'continue'                                                # ContinueStat
    ;

attnamelist
    : attrib? name attrib? (',' name attrib?)*
    ;

attrib
    : '<' name '>'
    ;

retstat
    : 'return' explist? ';'?                                    # ReturnStat
    ;

label
    : '::' name '::'
    ;

funcname
    : name ('.' name)* (':' name)?
    ;

varlist
    : var (',' var)*
    ;

var
    : name                                                      # NameVar
    | prefixexp '[' exp ']'                                     # IndexVar
    | prefixexp '.' name                                        # FieldVar
    ;

namelist
    : name (',' name)*
    ;

explist
    : exp (',' exp)*
    ;

exp
    : 'nil'                                                     # NilExpr
    | 'false'                                                   # FalseExpr
    | 'true'                                                    # TrueExpr
    | NUMBER                                                    # NumberExpr
    | STRING                                                    # StringExpr
    | '...'                                                     # VarargExpr
    | function                                                  # FunctionExpr
    | prefixexp                                                 # PrefixExpr
    | tableconstructor                                          # TableConstructorExpr
    | <assoc=right> exp op='^' exp                              # PowExpr
    | op=('not' | '#' | '-' | '~') exp                          # UnaryExpr
    | exp op=('*' | '/' | '//' | '%') exp                       # MulDivModExpr
    | exp op=('+' | '-') exp                                    # AddSubExpr
    | <assoc=right> exp op='..' exp                             # ConcatExpr
    | exp op=('<<' | '>>') exp                                  # ShiftExpr
    | exp op='&' exp                                            # BitAndExpr
    | exp op='~' exp                                            # BitXorExpr
    | exp op='|' exp                                            # BitOrExpr
    | exp op=('<' | '>' | '<=' | '>=' | '~=' | '==') exp        # RelExpr
    | exp op='and' exp                                          # AndExpr
    | exp op='or' exp                                           # OrExpr
    ;

prefixexp
    : name                                                      # NamePrefixExp
    | '(' exp ')'                                               # ParenPrefixExp
    | prefixexp '[' exp ']'                                     # IndexPrefixExp
    | prefixexp '.' name                                        # FieldPrefixExp
    | prefixexp args                                            # CallPrefixExp
    | prefixexp ':' name args                                   # MethodCallPrefixExp
    ;

functioncall
    : prefixexp args                                            # CallFunctionCall
    | prefixexp ':' name args                                   # MethodCallFunctionCall
    ;

args
    : '(' explist? ')'                                          # ParenArgs
    | tableconstructor                                          # TableArgs
    | STRING                                                    # StringArgs
    ;

function
    : 'function' funcbody
    ;

funcbody
    : '(' parlist? ')' block 'end'
    ;

parlist
    : namelist (',' varargparam)?                               # NamedParList
    | varargparam                                               # VarargParList
    ;

varargparam
    : '...' name?
    ;

tableconstructor
    : '{' fieldlist? '}'
    ;

fieldlist
    : field (fieldsep field)* fieldsep?
    ;

field
    : '[' exp ']' '=' exp                                       # IndexedField
    | name '=' exp                                              # NamedField
    | exp                                                       # PositionalField
    ;

fieldsep
    : ','
    | ';'
    ;

name
    : NAME
    | 'global'
    | 'continue'
    ;

NAME
    : [a-zA-Z_][a-zA-Z_0-9]*
    ;

NUMBER
    : INT
    | HEX_FLOAT
    | HEX
    | FLOAT
    ;

STRING
    : NORMALSTRING
    | CHARSTRING
    | LONGSTRING
    ;

fragment INT
    : [0-9]+
    ;

fragment HEX
    : '0' [xX] [0-9a-fA-F]+
    ;

fragment HEX_FLOAT
    : '0' [xX]
      ( [0-9a-fA-F]+ '.' [0-9a-fA-F]* HEX_EXPONENT?
      | '.' [0-9a-fA-F]+ HEX_EXPONENT?
      | [0-9a-fA-F]+ HEX_EXPONENT
      )
    ;

fragment FLOAT
    : [0-9]+ '.' [0-9]* EXPONENT?
    | '.' [0-9]+ EXPONENT?
    | [0-9]+ EXPONENT
    ;

fragment EXPONENT
    : [eE] [+-]? [0-9]+
    ;

fragment HEX_EXPONENT
    : [pP] [+-]? [0-9]+
    ;

fragment NORMALSTRING
    : '"' (ESCAPE_SEQUENCE | ~["\\\r\n])* '"'
    ;

fragment CHARSTRING
    : '\'' (ESCAPE_SEQUENCE | ~['\\\r\n])* '\''
    ;

fragment LONGSTRING
    : '[' NESTED_STR ']'
    ;

fragment NESTED_STR
    : '=' NESTED_STR '='
    | '[' .*? ']'
    ;

fragment ESCAPE_SEQUENCE
    : '\\' [abfnrtvz\\"']
    | '\\' ('\r'? '\n' | '\n' '\r'?)
    | '\\' [0-9] [0-9]? [0-9]?
    | '\\x' [0-9a-fA-F] [0-9a-fA-F]
    | '\\u{' [0-9a-fA-F]+ '}'
    ;

COMMENT
    : '--[' NESTED_STR ']' -> channel(HIDDEN)
    ;

LINE_COMMENT
    : '--' ~[\r\n]* -> channel(HIDDEN)
    ;

WS
    : [ \t\r\n\u000B\u000C]+ -> skip
    ;
