# 可解释多项式计算器

面向对象课程项目，Java 实现，约 1,350 行 / 14 个类。读入表达式，输出**化简后的规范化多项式**——不是数值结果，而是可读的表达式，例如输入 `(x+1)^2 - x*x` 输出 `2*x+1`。

## 做了什么

- **完整前端**：`Lexer` + 递归下降 `Parser`（`parseExpr` / `parseTerm` / `parseFactor` 三层）构建表达式 AST
- **多未知数**：支持 `x`、`y` 双变量
- **指数因子**：支持 `exp(...)`，其内部是任意表达式
- **自定义函数**：支持 `f(x)` / `f(y)` 的定义与调用展开，预处理阶段完成形参替换与实参代入
- **任意精度**：全程 `BigInteger`，系数与指数均可任意大，无溢出
- **规范化输出**：三层 `TreeMap` 存储，天然完成同类项合并与降序排列，同一表达式恒有唯一输出

## 为什么用三层 TreeMap

多项式表示不是"系数 + 指数"的平面结构，而是按变量分层的嵌套映射：

```
y 指数 ──► x 指数 ──► exp 内部因子 ──► 系数（BigInteger）
```

这样做的好处是**合并同类项变成 map 的 key 合并**，不需要排序或两两比较；输出时按 TreeMap 的键序降序遍历，天然得到从高次到低次的规范形式，且结果确定（不依赖哈希顺序）。

## 处理流程

```
输入字符串
   │
   ▼
  Pre        预处理：展开自定义函数 f(x,y)，代入实参
   │
   ▼
  Lexer      → 记号流
   │
   ▼
  Parser     → 表达式 AST（Expr / Term / Factor / Number / Exp / Unm / Func）
   │
   ▼
PostfixCalculator   中缀转后缀 + 求值
   │
   ▼
Polynomial          三层 TreeMap 合并同类项，BigInteger 运算
   │
   ▼
规范化输出
```

## 类结构

| 类 | 行数 | 职责 |
|---|---|---|
| `Polynomial.java` | 369 | 多项式表示（三层 TreeMap）、加减乘、幂、合并与输出 |
| `Pre.java` | 349 | 预处理：自定义函数展开、形参替换、实参代入 |
| `Parser.java` | 135 | 递归下降语法分析 |
| `expr/Term.java` | 104 | 项（因子连乘） |
| `expr/Expr.java` | 83 | 表达式（项相加减） |
| `Lexer.java` | 59 | 词法分析 |
| `PostfixCalculator.java` | 54 | 中缀转后缀并求值 |
| `expr/Unm.java` / `Exp.java` / `Number.java` / `Func.java` / `Factor.java` | 121 | AST 节点 |
| `MainClass.java` / `Run.java` | 62 | 入口与流程编排 |

## 运行

```bash
javac -encoding UTF-8 $(find src -name "*.java") -d out
echo "0
(x+1)^2-x*x" | java -cp out MainClass
```

第一行 `0` 表示不使用自定义函数，`1` 表示接下来一行定义 `f(x)` 或 `f(y)`。

## 对拍

`tools/random_judge.py` 是随机对拍脚本：随机生成表达式，用 Python `Decimal` 高精度代入若干点求值，与本程序的输出逐点比对，用于验证化简的正确性。

```bash
python tools/random_judge.py --rounds 200
```
