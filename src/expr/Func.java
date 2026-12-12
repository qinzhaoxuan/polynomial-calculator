package expr;

public class Func {
    private final String expr;

    public Func(String expr) {
        this.expr = expr;
    }

    public String express(String x) {
        boolean finalIsX = false;
        if (expr.charAt(expr.length() - 1) == 'x') {
            finalIsX = true;
        }
        String fx = expr.replaceAll("x([^p])", x + "$1");
        if (finalIsX) {
            fx = fx.substring(0, fx.length() - 1) + x;
        }
        return "(" + fx + ")";
    }
}
