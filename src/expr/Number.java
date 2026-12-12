package expr;

import java.math.BigInteger;

public class Number implements Factor {
    private final BigInteger num;

    public Number(BigInteger num) {
        this.num = num;
    }

    public String toString() {
        return this.num.toString();
    }

    @Override
    public Factor derive(char var) {
        Term term = new Term();
        term.addFactor(new Number(new BigInteger("0")));
        return term;
    }

    @Override
    public Factor clone() {
        return new Number(new BigInteger(num.toString()));
    }

}
