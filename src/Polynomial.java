import expr.Expr;
import expr.Func;

import java.math.BigInteger;
import java.util.Map;
import java.util.Collections;
import java.util.TreeMap;
import java.util.Objects;

public class Polynomial {
    // 双层结构：指数 -> (exp内部因子的字符串表示 -> 系数)
    private final TreeMap<BigInteger, TreeMap<BigInteger, TreeMap<String, BigInteger>>> terms;
    //terms的键是y系数，outer键为x系数，inner键为exp内部字符串
    private static final BigInteger zero = new BigInteger("0");
    private static final BigInteger one = new BigInteger("1");

    public Polynomial() {
        terms = new TreeMap<>(Collections.reverseOrder());
    }

    // 从常数创建
    public Polynomial(BigInteger num) {
        this();
        if (!num.equals(zero)) {
            TreeMap<BigInteger, TreeMap<String, BigInteger>> outer = new TreeMap<>();
            TreeMap<String, BigInteger> inner = new TreeMap<>();
            outer.put(zero, inner);
            inner.put("0", num);
            terms.put(zero, outer);
        }
    }

    // 从变量创建
    public Polynomial(BigInteger coeff, BigInteger exp, char var) {
        this();
        if (!coeff.equals(zero) && var == 'x') {
            TreeMap<BigInteger, TreeMap<String, BigInteger>> outer = new TreeMap<>();
            TreeMap<String, BigInteger> inner = new TreeMap<>();
            outer.put(exp, inner);
            inner.put("0", coeff);
            terms.put(zero, outer);
        } else if (!coeff.equals(zero) && var == 'y') {
            TreeMap<BigInteger, TreeMap<String, BigInteger>> outer = new TreeMap<>();
            TreeMap<String, BigInteger> inner = new TreeMap<>();
            outer.put(zero, inner);
            inner.put("0", coeff);
            terms.put(exp, outer);
        }
    }

    // 从 exp 因子创建
    public static Polynomial createExp(String factorToString) {
        Polynomial result = new Polynomial();
        TreeMap<BigInteger, TreeMap<String, BigInteger>> outer = new TreeMap<>();
        TreeMap<String, BigInteger> inner = new TreeMap<>();

        // 将因子转换为字符串作为exp的内部表示

        inner.put(factorToString, one);
        outer.put(zero, inner);
        result.terms.put(zero, outer);
        return result;
    }

    // 加法
    public Polynomial add(Polynomial other) {
        Polynomial result = new Polynomial();

        // 复制当前多项式的所有项
        for (Map.Entry<BigInteger, TreeMap<BigInteger, TreeMap<String, BigInteger>>>
                termsEntry : this.terms.entrySet()) {
            BigInteger yexp = termsEntry.getKey();
            TreeMap<BigInteger, TreeMap<String, BigInteger>> outerMap = termsEntry.getValue();
            TreeMap<BigInteger, TreeMap<String, BigInteger>> outerMapnew = new TreeMap<>();
            result.terms.put(yexp, outerMapnew);
            for (Map.Entry<BigInteger, TreeMap<String, BigInteger>>
                    outerEntry : outerMap.entrySet()) {
                TreeMap<String, BigInteger> innerMap = new TreeMap<>(outerEntry.getValue());
                outerMapnew.put(outerEntry.getKey(), innerMap);
            }
        }

        // 添加 other 的项
        for (Map.Entry<BigInteger, TreeMap<BigInteger, TreeMap<String, BigInteger>>>
                termsEntry : other.terms.entrySet()) {
            BigInteger yexp = termsEntry.getKey();
            TreeMap<BigInteger, TreeMap<String, BigInteger>> otherouter = termsEntry.getValue();

            TreeMap<BigInteger, TreeMap<String, BigInteger>> thisOuter = result.terms.get(yexp);
            if (thisOuter == null) {
                TreeMap<BigInteger, TreeMap<String, BigInteger>> otherouternew = new TreeMap<>();
                result.terms.put(yexp, otherouternew);
                for (Map.Entry<BigInteger, TreeMap<String, BigInteger>>
                        outerEntry : otherouter.entrySet()) {
                    TreeMap<String, BigInteger> innerMap = new TreeMap<>(outerEntry.getValue());
                    otherouternew.put(outerEntry.getKey(), innerMap);
                }
            } else {
                for (Map.Entry<BigInteger, TreeMap<String, BigInteger>>
                        outerEntry : otherouter.entrySet()) {
                    BigInteger xexp = outerEntry.getKey();
                    TreeMap<String, BigInteger> otherInner = outerEntry.getValue();
                    TreeMap<String, BigInteger> thisInner = thisOuter.get(xexp);
                    if (thisInner == null) {
                        thisOuter.put(xexp, new TreeMap<>(otherInner));
                    } else {
                        for (Map.Entry<String, BigInteger> innerEntry : otherInner.entrySet()) {
                            String expKey = innerEntry.getKey();
                            BigInteger coeff = innerEntry.getValue();

                            thisInner.merge(expKey, coeff, BigInteger::add);

                            if (thisInner.get(expKey).equals(zero)) {
                                thisInner.remove(expKey);
                            }
                        }

                        if (thisInner.isEmpty()) {
                            thisOuter.remove(xexp);
                        }
                    }
                }
            }
        }

        return result;
    }

    // 乘法
    public Polynomial mult(Polynomial other) {
        Polynomial result = new Polynomial();
        for (Map.Entry<BigInteger, TreeMap<BigInteger, TreeMap<String, BigInteger>>>
                termsEntry1 : this.terms.entrySet()) {
            BigInteger yexp1 = termsEntry1.getKey();
            TreeMap<BigInteger, TreeMap<String, BigInteger>> thisOuter = termsEntry1.getValue();
            for (Map.Entry<BigInteger, TreeMap<BigInteger, TreeMap<String, BigInteger>>>
                    termsEntry2 : other.terms.entrySet()) {
                BigInteger yexp2 = termsEntry2.getKey();
                TreeMap<BigInteger, TreeMap<String, BigInteger>>
                        otherOuter = termsEntry2.getValue();
                for (Map.Entry<BigInteger, TreeMap<String, BigInteger>>
                        outerEntry1 : thisOuter.entrySet()) {
                    BigInteger exp1 = outerEntry1.getKey();
                    TreeMap<String, BigInteger> inner1 = outerEntry1.getValue();

                    for (Map.Entry<BigInteger, TreeMap<String, BigInteger>>
                            outerEntry2 : otherOuter.entrySet()) {
                        BigInteger exp2 = outerEntry2.getKey();
                        TreeMap<String, BigInteger> inner2 = outerEntry2.getValue();
                        BigInteger newyExp = yexp1.add(yexp2);
                        BigInteger newxExp = exp1.add(exp2);
                        mergeInnerProducts(result, newyExp, newxExp, inner1, inner2);
                    }
                }
            }
        }
        result.terms.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        return result;
    }

    private void mergeInnerProducts(Polynomial result, BigInteger newyExp, BigInteger newxExp,
                                    TreeMap<String, BigInteger> inner1,
                                    TreeMap<String, BigInteger> inner2) {
        for (Map.Entry<String, BigInteger> innerEntry1 : inner1.entrySet()) {
            String expKey1 = innerEntry1.getKey();
            BigInteger coeff1 = innerEntry1.getValue();

            for (Map.Entry<String, BigInteger> innerEntry2 : inner2.entrySet()) {
                String expKey2 = innerEntry2.getKey();
                BigInteger coeff2 = innerEntry2.getValue();

                String newExpKey = combineExpKeys(expKey1, expKey2);
                BigInteger newCoeff = coeff1.multiply(coeff2);

                TreeMap<BigInteger, TreeMap<String, BigInteger>>
                        targetOuter = result.terms.computeIfAbsent(
                        newyExp, k -> new TreeMap<>()
                );
                TreeMap<String, BigInteger>
                        targetInner = targetOuter.computeIfAbsent(
                        newxExp, k -> new TreeMap<>()
                );

                targetInner.merge(newExpKey, newCoeff, BigInteger::add);

                if (targetInner.get(newExpKey).equals(zero)) {
                    targetInner.remove(newExpKey);
                }
            }
        }
    }

    // 合并 exp 键
    private String combineExpKeys(String key1, String key2) {
        // 处理常数项（"0" 表示无 exp）
        if (key1.equals("0") && key2.equals("0")) {
            return "0";
        } else if (key1.equals("0")) {
            return key2;
        } else if (key2.equals("0")) {
            return key1;
        }
        // 将字符串解析为多项式并相加
        Polynomial p1 = parsePolynomial(key1);
        Polynomial p2 = parsePolynomial(key2);
        Polynomial sum = p1.add(p2);
        return sum.toString();
    }

    // 辅助方法：将中缀表达式字符串解析为多项式
    private static Polynomial parsePolynomial(String expr) {
        Func func = new Func("x");
        Pre pre = new Pre(expr, func);
        Lexer lexer = new Lexer(pre.result());
        Parser parser = new Parser(lexer);
        Expr parsed = parser.parseExpr();
        return PostfixCalculator.evaluate(parsed.toString());
    }

    @Override
    public String toString() {
        if (terms.isEmpty()) {
            return "0";
        }

        StringBuilder sb = new StringBuilder();
        StringBuilder leadingPos = new StringBuilder();
        for (Map.Entry<BigInteger, TreeMap<BigInteger, TreeMap<String, BigInteger>>>
                termsEntry : terms.entrySet()) {
            TreeMap<BigInteger, TreeMap<String, BigInteger>> outer = termsEntry.getValue();
            BigInteger yexp = termsEntry.getKey();
            for (Map.Entry<BigInteger, TreeMap<String, BigInteger>> outerEntry : outer.entrySet()) {
                BigInteger xexp = outerEntry.getKey();
                TreeMap<String, BigInteger> innerMap = outerEntry.getValue();

                for (Map.Entry<String, BigInteger> innerEntry : innerMap.entrySet()) {
                    String expKey = innerEntry.getKey();
                    BigInteger coeff = innerEntry.getValue();

                    if (coeff.equals(zero)) {
                        continue;
                    }

                    // 处理符号：所有项都带 +/-，正号第一项放到单独的 sb
                    String sign = coeff.compareTo(zero) > 0 ? "+" : "-";

                    // 取绝对值
                    BigInteger absCoeff = coeff.abs();
                    String term = simple(absCoeff, xexp, yexp, expKey);
                    if (leadingPos.length() == 0 && "+".equals(sign)) {
                        leadingPos.append(sign).append(term);
                    } else {
                        sb.append(sign).append(term);
                    }
                }
            }
        }
        String result = leadingPos.append(sb).toString();
        if (result.isEmpty()) {
            return "0";
        }
        if (result.charAt(0) == '+') {
            return result.substring(1);
        }
        return result;
    }

    private String simple(BigInteger absCoeff, BigInteger xexp, BigInteger yexp, String expKey) {
        boolean hasCoeff = !absCoeff.equals(one);
        boolean hasExp = !(Objects.equals(expKey, "0"));
        boolean hasX = xexp.compareTo(zero) > 0;
        final boolean hasY = yexp.compareTo(zero) > 0;
        StringBuilder sb = new StringBuilder();
        if (hasCoeff) {
            sb.append(absCoeff);
        }

        if (hasExp) {
            if (hasCoeff) {
                sb.append("*");
            }

            if (isPoly(expKey)) {
                sb.append("exp((").append(expKey).append("))");
            } else {
                sb.append("exp(").append(expKey).append(")");
            }
        }

        if (hasX) {
            if (hasCoeff || hasExp) {
                sb.append("*");
            }
            if (xexp.compareTo(one) == 0) {
                sb.append("x");
            } else {
                sb.append("x^").append(xexp);
            }
        }

        if (hasY) {
            if (hasCoeff || hasExp || hasX) {
                sb.append("*");
            }
            if (yexp.compareTo(one) == 0) {
                sb.append("y");
            } else {
                sb.append("y^").append(yexp);
            }
        }

        if (!hasCoeff && !hasExp && !hasX && !hasY) {
            sb.append(absCoeff);
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Polynomial other = (Polynomial) obj;
        return this.toString().equals(other.toString());
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }

    boolean isPoly(String expKey) {
        int i = 0;
        if (!expKey.isEmpty() && expKey.charAt(0) == '-') {
            if (Character.isDigit(expKey.charAt(1))) {
                i = 2;
            } else {
                return true;
            }
        }
        int inExp = 0;//为零说明不在内部嵌套的exp中
        for (; i < expKey.length(); i++) {
            if (expKey.charAt(i) == 'e' && expKey.length() >= i + 5
                    && expKey.startsWith("exp(", i) && inExp == 0) {
                inExp = 1;
                i += 3;
                continue;
            }
            if ((expKey.charAt(i) == '(' || expKey.charAt(i) == ')') && inExp > 0) {
                if (expKey.charAt(i) == '(') {
                    inExp++;
                } else {
                    inExp--;
                }
                continue;
            }

            if ((expKey.charAt(i) == '+'
                    || expKey.charAt(i) == '-'
                    || expKey.charAt(i) == '*') && inExp == 0) {
                return true;
            }
        }
        return false;
    }
}
