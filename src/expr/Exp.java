package expr;

public class Exp implements Factor {
    private String inter;
    private Factor factor;

    public Exp(String inter, Factor factor) {
        this.inter = inter;
        this.factor = factor;
    }

    @Override
    public String toString() {
        return "exp(" + inter + ")";
    }

    @Override
    public Factor derive(char var) {
        Term term = new Term();
        term.addFactor(factor.derive(var));
        term.addFactor(this.clone());
        return term;
    }

    @Override
    public Factor clone() {
        return new Exp(inter, factor.clone());
    }

}
