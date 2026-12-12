package expr;

public class Func {
    private final String expr;

    public Func(String expr) {
        this.expr = expr;
    }

    /**
     * 把函数体中的形参 x 替换为实参。
     * 实参先加一层括号，避免 x+1 代入 x*x 得到 x+1*x+1。
     * 函数体里 exp 的 x 不是形参，跳过。
     */
    public String express(String arg) {
        String wrapped = "(" + arg + ")";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < expr.length(); i++) {
            char c = expr.charAt(i);
            boolean inExpName = c == 'x'
                    && i > 0 && expr.charAt(i - 1) == 'e'
                    && i + 1 < expr.length() && expr.charAt(i + 1) == 'p';
            if (c == 'x' && !inExpName) {
                sb.append(wrapped);
            } else {
                sb.append(c);
            }
        }
        return "(" + sb + ")";
    }
}
