# 可解释多项式计算器

面向对象课程项目，Java 实现，1,346 行 / 14 个类。读入表达式，输出**化简后的规范化多项式**——不是数值结果，而是可读的表达式，例如输入 `(x+1)^2-x*x` 输出 `1+2*x`。

## 做了什么

- **完整前端**：`Lexer` + 递归下降 `Parser`（`parseExpr` / `parseTerm` / `parseFactor` 三层）构建表达式 AST
- **多未知数**：支持 `x`、`y` 双变量
- **指数因子**：支持 `exp(...)`，其内部是任意表达式
- **自定义函数**：支持 `f(x)` / `f(y)` 的定义与调用展开，在预处理阶段完成
- **任意精度**：全程 `BigInteger`，系数与指数均可任意大，无溢出
- **规范化输出**：三层 `TreeMap` 存储，天然完成同类项合并，同一表达式恒有唯一输出

## 为什么用三层 TreeMap

多项式表示不是"系数 + 指数"的平面结构，而是按变量分层的嵌套映射：

```
y 指数 ──► x 指数 ──► exp 内部因子 ──► 系数（BigInteger）
```

这样做的好处是**合并同类项变成 map 的 key 合并**，不需要排序或两两比较；输出时按 TreeMap 的键序升序遍历，得到从低次到高次的规范形式，且结果确定（不依赖哈希顺序）。`exp` 因子的内部表达式也会被规范化，所以 `exp(x)*exp(y)` 合并为 `exp((y+x))`。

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
| `expr/Unm.java` / `Exp.java` / `Number.java` / `Func.java` / `Factor.java` | 131 | AST 节点 |
| `MainClass.java` / `Run.java` | 62 | 入口与流程编排 |

## 运行

```bash
javac -encoding UTF-8 $(find src -name "*.java") -d out
printf '0\n0\n(x+1)^2-x*x\n' | java -cp out MainClass
# 输出：1+2*x
```

输入格式按行读取：

| 行 | 含义 |
|---|---|
| 1 | `0` / `1`：是否定义自定义函数 `f` |
| 2 | 若第 1 行为 `1`，这里是 `f(x)=...` 或 `f(y)=...` 的定义 |
| 3 | `0` / `1`：是否从多个候选函数中选择（选择模式会多读几行定义与函数名） |
| 4 | 待化简的表达式 |

## 对拍

`tools/random_judge.py` 是随机对拍脚本：随机生成表达式，用 Python `Decimal` 高精度代入若干点求值，与本程序的输出逐点比对，用于验证化简的正确性。

```bash
# 只生成用例
python tools/random_judge.py --cases 200 --seed 42

# 生成并逐例运行本程序比对
python tools/random_judge.py --cases 200 --run "java -cp out MainClass"
```

常用参数：`--cases`（用例数）、`--seed`（固定随机种子）、`--max-depth` / `--max-terms` / `--max-factors` / `--max-exp`（生成规模）、`--timeout`（单例超时秒数）、`--eps`（浮点比较阈值）。
