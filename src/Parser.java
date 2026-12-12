import expr.Term;
import expr.Func;
import expr.Expr;
import expr.Exp;
import expr.Unm;
import expr.Factor;
import expr.Number;

import java.math.BigInteger;
import java.util.Objects;

public class Parser {
    private final Lexer lexer;

    public Parser(Lexer lexer) {
        this.lexer = lexer;
    }

    public Expr parseExpr() {
        Expr expr = new Expr();
        if (lexer.peek() == null || ")".equals(lexer.peek())) {
            return expr;
        }
        expr.addTerm(parseTerm());

        while ("+".equals(lexer.peek())) {
            lexer.next();
            expr.addTerm(parseTerm());
        }
        return expr;
    }

    public Term parseTerm() {
        Term term = new Term();
        if (lexer.peek() == null || ")".equals(lexer.peek())) {
            return term;
        }
        Factor first = parseFactor();
        //term.addFactor(first);
        String firstc = lexer.peek();
        int firsti = 1;
        while (Objects.equals(firstc, "^")) {
            lexer.next();
            firsti = Integer.parseInt(lexer.peek()) * firsti; //此处仅用int，默认指数不超过int范围
            lexer.next();
            firstc = lexer.peek();
        }

        if (firsti == 0) {
            term.addFactor(new Number(new BigInteger("1")));
        } else if (firsti == 1) {
            term.addFactor(first);
        } else {
            StringBuilder middle = new StringBuilder();
            middle.append(first);
            for (int j = 1; j < firsti; j++) {
                middle.append(" ");
                middle.append(first);
                middle.append(" *");
            }
            String middleResult = middle.toString();
            String expresult = PostfixCalculator.evaluate(middleResult).toString();
            Func ftoexpresult = new Func("x");
            Pre expresultPre = new Pre(expresult, ftoexpresult);
            Lexer expresultLexer = new Lexer(expresultPre.result());
            Parser exoresultParser = new Parser(expresultLexer);
            Expr expresultExpr = exoresultParser.parseExpr();
            term.addFactor(expresultExpr);
        }
        while ("*".equals(lexer.peek())) {
            lexer.next();
            Factor middle = parseFactor();
            //lexer.next();
            String c = lexer.peek();
            int i = 1;
            while (Objects.equals(c, "^")) {
                lexer.next();
                i = Integer.parseInt(lexer.peek()) * i; //此处仅用int，默认指数不超过int范围
                lexer.next();
                c = lexer.peek();
            }

            if (i == 0) {
                term.addFactor(new Number(new BigInteger("1")));
            } else {
                for (int j = 0; j < i; j++) {
                    term.addFactor(middle);
                }
            }
        }
        return term;
    }

    public Factor parseFactor() {
        if (lexer.peek() == null || lexer.peek().isEmpty()) {
            return new Number(BigInteger.ZERO);
        } else if (lexer.peek().equals("(")) {
            lexer.next();
            Factor expr = parseExpr();

            lexer.next();
            return expr;
        } else if (Character.isDigit(lexer.peek().charAt(0)) || lexer.peek().charAt(0) == '-') {

            BigInteger num = new BigInteger(lexer.peek());
            lexer.next();
            return new Number(num);
        } else if (Objects.equals(lexer.peek(), "x") || Objects.equals(lexer.peek(), "y")) {

            final String unm = lexer.peek();
            lexer.next();
            BigInteger exp = new BigInteger("1");
            if (Objects.equals(lexer.peek(), "^")) {
                lexer.next();
                if (lexer.peek() != null) {
                    exp = new BigInteger(lexer.peek()); // 姝ゅ浠呯敤int锛岄粯璁ゆ寚鏁颁笉瓒呰繃int鑼冨洿
                    lexer.next();
                }
            }
            if (exp.equals(new BigInteger("0"))) {
                return new Number(new BigInteger("1"));
            }
            return new Unm(unm, exp);
        } else if (Objects.equals(lexer.peek(), "exp(")) {
            lexer.next();
            Factor factor = parseExpr();

            lexer.next();
            return new Exp(PostfixCalculator.evaluate(factor.toString()).toString(), factor);
        } else {
            lexer.next();
            return parseFactor();
        }
    }
}
