import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.Deque;

public class PostfixCalculator {
    public static Polynomial evaluate(String postfix) {
        String[] tokens = postfix.split("\\s+");
        Deque<Polynomial> stack = new ArrayDeque<>();

        for (String token : tokens) {
            switch (token.charAt(0)) {
                case '+': {
                    Polynomial b = stack.pop();
                    Polynomial a = stack.pop();
                    stack.push(a.add(b));
                    break;
                }
                case '*': {
                    Polynomial b = stack.pop();
                    Polynomial a = stack.pop();
                    stack.push(a.mult(b));
                    break;
                }
                case 'x':
                case 'y':
                    if (token.equals("x") || token.equals("y")) {
                        stack.push(new Polynomial(new BigInteger("1"), new BigInteger("1")
                                , token.charAt(0)));
                        break;
                    } else {
                        BigInteger exp = new BigInteger(token.substring(2));
                        stack.push(new Polynomial(new BigInteger("1"), exp, token.charAt(0)));
                        break;
                    }
                default:
                    if (token.startsWith("exp(")) {
                        // exp 已经在 Parser 中被转换为 Exp 对象
                        // 这里 token 已经是 "exp(因子)" 的形式
                        stack.push(Polynomial.createExp(token.substring(4, token.length() - 1)));
                    } else {
                        try {
                            BigInteger num = new BigInteger(token);
                            stack.push(new Polynomial(num));
                        } catch (NumberFormatException e) {
                            // 如果不是数字，当作变量处理
                            stack.push(new Polynomial(new BigInteger("1")
                                    , new BigInteger("1"),token.charAt(0)));
                        }
                    }
                    break;
            }
        }
        return stack.pop();
    }
}