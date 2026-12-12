package expr;

import java.util.ArrayList;
import java.util.Iterator;

public class Expr implements Factor {
    private final ArrayList<Term> terms;

    public Expr() {
        this.terms = new ArrayList<>();
    }

    public ArrayList<Term> getTerms() {
        return terms;
    }

    public void addTerm(Term term) {
        this.terms.add(term);
    }

    public String toString() {
        if (terms.isEmpty()) {
            return "0";
        }
        Iterator<Term> iter = terms.iterator();
        StringBuilder sb = new StringBuilder();
        sb.append(iter.next().toString());
        if (iter.hasNext()) {
            sb.append(" ");
            sb.append(iter.next().toString());
            sb.append(" +");
            while (iter.hasNext()) {
                sb.append(" ");
                sb.append(iter.next().toString());
                sb.append(" +");
            }
        }
        return sb.toString();
    }

    public Factor expand() {
        Expr expr = new Expr();
        for (int i = 0; i < terms.size(); i++) {
            expr = mergeExpr(expr, (Expr) this.terms.get(i).expand());
        }
        return expr;
    }

    @Override
    public Factor derive(char var) {
        Expr expr = new Expr();
        for (int i = 0; i < terms.size(); i++) {
            /* TODO 5 ps:注意term求导会变成expr */
            expr = mergeExpr(expr, (Expr) terms.get(i).derive(var));
        }
        Term term = new Term();
        term.addFactor(expr);
        return term;
    }

    @Override
    public Factor clone() {
        Expr expr = new Expr();
        for (int i = 0; i < terms.size(); i++) {
            expr.addTerm((Term) terms.get(i).clone());
        }
        return expr;
    }

    // 合并两个表达式
    public static Expr mergeExpr(Expr expr1, Expr expr2) {
        if (expr1 == null) {
            return expr2;
        }
        if (expr2 == null) {
            return expr1;
        }
        Expr expr = new Expr();
        expr1.terms.forEach(expr::addTerm);
        expr2.terms.forEach(expr::addTerm);
        return expr;
    }
}
