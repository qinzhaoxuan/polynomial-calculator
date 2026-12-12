# 可解释多项式计算器

面向对象课程项目，Java 实现，1,346 行 / 14 个类。读入表达式，输出**化简后的规范化多项式**——不是数值结果，而是可读的表达式，例如输入 `(x+1)^2-x*x` 输出 `1+2*x`。

## 做了什么

- **完整前端**：`Lexer` + 递归下降 `Parser`（`parseExpr` / `parseTerm` / `parseFactor` 三层）构建表达式 AST
- **多未知数**：支持 `x`、`y` 双变量
- **指数因子**：支持 `exp(...)`，其内部是任意表达式
- **自定义函数**：支持 `f(x)` 的定义与调用展开，预处理阶段完成形参替换与实参代入；代入的实参先加括号，避免 `x+1` 代入 `x*x` 变成 `x+1*x+1`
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

`tools/random_judge.py` 是随机对拍脚本：随机生成表达式，用 Python `Decimal` 高精度代入若干点求值，与本程序的输出逐点比对。

```bash
javac -encoding UTF-8 -d out $(find src -name "*.java")

# 只生成用例，输出到 stdout
python tools/random_judge.py --cases 200 --seed 42

# 生成并逐例运行本程序比对（--run 要给 Windows 可见的相对路径，Git Bash 的 /tmp 不行）
python tools/random_judge.py --cases 200 --seed 42 --run "java -cp out MainClass"
```

常用参数：`--cases`（用例数）、`--seed`（固定随机种子）、`--max-depth` / `--max-terms` / `--max-factors` / `--max-exp`（生成规模）、`--timeout`（单例超时秒数）、`--eps`（浮点比较阈值）。

**限制**：脚本内置的 Python 参考实现只覆盖文法的一部分，无法解析的用例会被跳过并在结束时报告数量；生成器也可能产出引用 `f{n}` 却未附带选择函数定义的用例，本程序遇到这类输入会抛异常。因此它更适合当**用例生成器**用，结论以课程测试点和人工抽查为准。

## 版本

课程 unit 2 分三次迭代提交，本仓库是**最终版**（2026-03-28，14 个类 / 1,346 行）。

| 版本 | 时间 | 规模 | 内容 |
|---|---|---|---|
| v1 | 2026-03-06 | 10 类 | `basic` + `advance` 两套：只有 `Expr` / `Term` / `Factor` / `Number`，处理整数多项式的加减乘 |
| v2 | 2026-03-13 | 11 类 | 引入 `Polynomial` 统一表示与 `Unm` 变量节点，支持变量 `x` 与乘方 `^` |
| v3（本仓库） | 2026-03-28 | 14 类 | 增加变量 `y`、`exp(...)` 因子、自定义函数 `f(x)` / `f(y)` 展开、条件选择与求导；预处理集中到 `Pre` |

v1 / v2 的源码未纳入本仓库，表中所列为各版本的类数与能力边界。
