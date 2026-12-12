import expr.Expr;
import expr.Func;

import java.util.Objects;

public class Pre {
    private String input;
    private Func func;
    private Func[] funChoose;
    private String fn;

    public Pre(String input, Func f) {
        this.input = input.replace("\\t", "\t").replaceAll("\\s", "");
        this.func = f;
        this.funChoose = null;
        this.fn = "";
    }

    public Pre(String input, Func f, Func[] funChoose, String fn, int k) {
        this.input = input.replace("\\t", "\t").replaceAll("\\s", "");
        this.func = f;
        this.funChoose = funChoose;
        if (!Objects.equals(fn, "")) {
            this.fn = fn.replaceAll("\\s", "").substring(k);
        }
        processFunChoose();
    }

    private void processFunChoose() {
        if (funChoose == null) {
            return;
        } else {
            for (int i = 2; i < 6; i++) {
                String fnc = fn.replaceAll("n-1", String.valueOf(i - 1))
                        .replaceAll("n-2", String.valueOf(i - 2));
                Pre pre = new Pre(processChooseCalls(fnc), func);
                Run run = new Run(pre.result());
                funChoose[i] = new Func(run.result().toString());
            }
        }
    }

    private String processChooseCalls(String expr) {
        StringBuilder result = new StringBuilder();
        int i = 0;
        int len = expr.length();

        while (i < len) {
            char c = expr.charAt(i);

            if (c == 'f' && i + 1 < len && expr.charAt(i + 1) == '{') {
                int n = expr.charAt(i + 2) - '0';
                int leftParenPos = i + 4;
                int rightParenPos = findMatchingRightParen(expr, leftParenPos);
                if (rightParenPos != -1) {
                    String argument = expr.substring(leftParenPos + 1, rightParenPos);
                    argument = processChooseCalls(argument);
                    String argProcessed = processFunctionCalls(argument, funChoose[n]);
                    String replaced = funChoose[n].express(argProcessed);

                    result.append(replaced);

                    i = rightParenPos + 1;
                    continue;
                }
            }


            result.append(c);
            i++;
        }

        return result.toString();
    }

    public String result() {
        input = processSelections(input);
        processFunChoose();
        input = processFunctionCalls(input, func);
        input = processChooseCalls(input);
        input = processDerive(input);

        input = input.replaceAll("\\s", "")
                .replaceAll("\\++", "+")
                .replaceAll("-\\+", "-")
                .replaceAll("\\+-", "-")
                .replaceAll("--", "+")
                //.replaceAll("\\++", "+")
                .replaceAll("-", "+-")
                .replaceAll("\\++", "+")
                .replaceAll("-", "-1*")
                .replaceAll("\\^\\+", "^");
        return input;
    }

    private String processDerive(String expr) {
        StringBuilder result = new StringBuilder();
        int i = 0;
        int len = expr.length();
        while (i < len) {
            char c = expr.charAt(i);
            if (c == 'd' && i + 1 < len
                    && (expr.charAt(i + 1) == 'x' || expr.charAt(i + 1) == 'y')) {
                char var = expr.charAt(i + 1);
                int leftParenPos = i + 2;
                int rightParenPos = findMatchingRightParen(expr, leftParenPos);
                if (rightParenPos != -1) {
                    String argument = expr.substring(leftParenPos + 1, rightParenPos);

                    Pre pre = new Pre(argument, func);
                    Lexer lexer = new Lexer(pre.result());
                    Parser parser = new Parser(lexer);
                    Expr expr0 = parser.parseExpr();

                    String replaced = "(" +
                            PostfixCalculator.evaluate(expr0.derive(var).toString()).toString()
                            + ")";

                    result.append(replaced);

                    i = rightParenPos + 1;
                    continue;
                }
            } else if (c == 'g' && i + 4 < len) {

                int leftParenPos = i + 4;
                int rightParenPos = findMatchingRightParen(expr, leftParenPos);
                if (rightParenPos != -1) {
                    String argument = expr.substring(leftParenPos + 1, rightParenPos);

                    Pre pre = new Pre(argument, func);
                    Lexer lexer = new Lexer(pre.result());
                    Parser parser = new Parser(lexer);
                    Expr expr0 = parser.parseExpr();

                    String replaced = "(" + PostfixCalculator.evaluate(expr0.derive('x').toString())
                            + "+" +
                            PostfixCalculator.evaluate(expr0.derive('y').toString()) + ")";

                    result.append(replaced);

                    i = rightParenPos + 1;
                    continue;
                }
            }

            result.append(c);
            i++;
        }
        return result.toString();
    }

    /**
     *
     */
    private String processFunctionCalls(String expr, Func f) {
        StringBuilder result = new StringBuilder();
        int i = 0;
        int len = expr.length();

        while (i < len) {
            char c = expr.charAt(i);


            if (c == 'f' && i + 1 < len && expr.charAt(i + 1) == '(') {

                int leftParenPos = i + 1;
                int rightParenPos = findMatchingRightParen(expr, leftParenPos);

                if (rightParenPos != -1) {

                    String argument = expr.substring(leftParenPos + 1, rightParenPos);


                    String argProcessed = processFunctionCalls(argument, f);
                    String replaced = f.express(argProcessed);


                    result.append(replaced);


                    i = rightParenPos + 1;
                    continue;
                }
            }


            result.append(c);
            i++;
        }

        return result.toString();
    }

    /**
     *
     */
    private int findMatchingRightParen(String expr, int leftParenPos) {
        int count = 1;
        int i = leftParenPos + 1;

        while (i < expr.length()) {
            char c = expr.charAt(i);
            if (c == '(') {
                count++;
            } else if (c == ')') {
                count--;
                if (count == 0) {
                    return i;
                }
            }
            i++;
        }

        return -1;
    }

    /**
     *
     */
    private String processSelections(String expr) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < expr.length()) {
            char c = expr.charAt(i);
            if (c == '[') {
                int end = findMatchingRightBracket(expr, i);
                if (end == -1) {
                    out.append(expr.substring(i));
                    break;
                }
                String inner = expr.substring(i + 1, end);
                out.append(evaluateSelection(inner));
                i = end + 1;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private String evaluateSelection(String inner) {
        String trimmed = inner.replaceAll("\\s", "");
        int qpos = findTopLevel(trimmed, "?");
        int colonPos = findTopLevel(trimmed, ":", qpos + 1);
        if (qpos == -1 || colonPos == -1) {
            return "[" + inner + "]";
        }

        String cond = trimmed.substring(0, qpos);
        final String whenTrue = trimmed.substring(qpos + 1, colonPos);
        final String whenFalse = trimmed.substring(colonPos + 1);

        cond = stripOuterParens(cond);
        int eqPos = findTopLevel(cond, "==");
        if (eqPos == -1) {
            return "[" + inner + "]";
        }
        String left = cond.substring(0, eqPos);
        String right = cond.substring(eqPos + 2);

        left = stripOuterParens(left);
        right = stripOuterParens(right);

        String aexpr = new Pre(left, func, funChoose, fn, 0).result();
        String bexpr = new Pre(right, func, funChoose, fn, 0).result();

        Polynomial polyA = parseToPoly(aexpr);
        Polynomial polyB = parseToPoly("-1*(" + bexpr + ")");

        if (Objects.equals(polyA.add(polyB).toString(), "0")) {
            return new Pre(whenTrue, func, funChoose, fn, 0).result();
        } else {
            return new Pre(whenFalse, func, funChoose, fn, 0).result();
        }
    }

    private Polynomial parseToPoly(String expr) {
        Lexer lexer = new Lexer(expr);
        Parser parser = new Parser(lexer);
        Expr parsed = parser.parseExpr();
        return PostfixCalculator.evaluate(parsed.toString());
    }

    private int findMatchingRightBracket(String expr, int leftBracketPos) {
        int count = 1;
        int i = leftBracketPos + 1;
        while (i < expr.length()) {
            char c = expr.charAt(i);
            if (c == '[') {
                count++;
            } else if (c == ']') {
                count--;
                if (count == 0) {
                    return i;
                }
            }
            i++;
        }
        return -1;
    }

    private int findTopLevel(String s, String token) {
        return findTopLevel(s, token, 0);
    }

    private int findTopLevel(String s, String token, int start) {
        int paren = 0;
        int bracket = 0;
        for (int i = start; i <= s.length() - token.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') {
                paren++;
            } else if (c == ')') {
                paren--;
            } else if (c == '[') {
                bracket++;
            } else if (c == ']') {
                bracket--;
            }
            if (paren == 0 && bracket == 0) {
                if (s.startsWith(token, i)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private String stripOuterParens(String s) {
        if (s.length() >= 2 && s.charAt(0) == '(' && s.charAt(s.length() - 1) == ')') {
            int count = 0;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '(') {
                    count++;
                } else if (c == ')') {
                    count--;
                    if (count == 0 && i != s.length() - 1) {
                        return s;
                    }
                }
            }
            return s.substring(1, s.length() - 1);
        }
        return s;
    }
}
