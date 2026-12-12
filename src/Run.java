import expr.Expr;

public class Run {
    private final String input;

    public Run(String input) {
        this.input = input;
    }

    public Polynomial result() {
        Lexer lexer = new Lexer(input);
        Parser parser = new Parser(lexer);

        Expr expr = parser.parseExpr();
        return PostfixCalculator.evaluate(expr.toString());
    }

}
