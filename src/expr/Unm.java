package expr;

import java.math.BigInteger;
import java.util.Objects;

public class Unm implements Factor {
    private final String name;
    private final BigInteger exp;

    public Unm(String name) {
        this.name = name;
        this.exp = new BigInteger("1");
    }

    public Unm(String name, BigInteger exp) {
        this.name = name;
        this.exp = exp;
    }

    public String toString() {
        if (Objects.equals(exp, new BigInteger("1"))) {
            return this.name;
        }
        return this.name + "^" + exp;
    }

    @Override
    public Factor derive(char var) {
        Term term = new Term();
        if (var == this.name.charAt(0)) {
            term.addFactor(new Number(exp));
            term.addFactor(new Unm(this.name, exp.add(new BigInteger("-1"))));
        } else {
            term.addFactor(new Number(new BigInteger("0")));
        }
        return term;
    }

    @Override
    public Factor clone() {
        return new Unm(name, exp);
    }
}
