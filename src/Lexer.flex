package src;
import java_cup.runtime.*;

%%

%class Lexer
%unicode
%cup
%line
%column

%{
  private Symbol sym(int type) {
    return new Symbol(type, yyline, yycolumn);
  }
  private Symbol sym(int type, Object value) {
    return new Symbol(type, yyline, yycolumn, value);
  }
%}

NUMBER     = -?[0-9]+(\.[0-9]+)?
WHITESPACE = [ \t\r\n]+

%%

{WHITESPACE}              { /* ignorar */ }
"{"                       { return sym(sym.LBRACE); }
"}"                       { return sym(sym.RBRACE); }
"["                       { return sym(sym.LBRACKET); }
"]"                       { return sym(sym.RBRACKET); }
":"                       { return sym(sym.COLON); }
","                       { return sym(sym.COMMA); }
{NUMBER}                  { return sym(sym.NUMBER, Double.parseDouble(yytext())); }
"\"multiplicacion\""      { return sym(sym.MULTIPLICACION); }
"\"suma\""                { return sym(sym.SUMA); }
"\"dividir\""             { return sym(sym.DIVIDIR); }
"\"restar\""              { return sym(sym.RESTAR); }
\"[^\"]*\"                { return sym(sym.STRING, yytext().replace("\"","")); }