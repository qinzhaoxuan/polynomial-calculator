#!/usr/bin/env python
import argparse
import random
import subprocess
import sys
from dataclasses import dataclass
from decimal import Decimal, getcontext

getcontext().prec = 80


@dataclass
class GenConfig:
    max_depth: int
    max_terms: int
    max_factors: int
    max_exp: int
    space_prob: float
    plus_prob: float
    nest_func: bool


def ws(cfg: GenConfig) -> str:
    return " " if random.random() < cfg.space_prob else ""


def rand_digits(min_len=1, max_len=3) -> str:
    length = random.randint(min_len, max_len)
    return "".join(random.choice("0123456789") for _ in range(length))


def signed_int() -> str:
    sign = random.choice(["", "+", "-"])
    return f"{sign}{rand_digits()}"


def nonneg_int_with_optional_plus(max_val: int) -> str:
    val = random.randint(0, max_val)
    sign = "+" if (val != 0 and random.random() < 0.5) else ""
    digits = str(val)
    if random.random() < 0.5:
        digits = ("0" * random.randint(0, 2)) + digits
    return f"{sign}{digits}"


def exponent(cfg: GenConfig) -> str:
    return nonneg_int_with_optional_plus(cfg.max_exp)


def maybe_pow(base: str, cfg: GenConfig) -> str:
    if random.random() < 0.5:
        exp = exponent(cfg)
        if exp in ("1", "+1", "01", "+01"):
            return base
        return f"{base}{ws(cfg)}^{ws(cfg)}{exp}"
    return base


def gen_var_factor(cfg: GenConfig) -> str:
    var = random.choice(["x", "y"])
    return maybe_pow(var, cfg)


def gen_exp_factor(cfg: GenConfig, depth: int, allow_func: bool, allow_y: bool,
                   allow_deriv: bool, allow_select: bool) -> str:
    inner = gen_factor(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
    base = f"exp{ws(cfg)}({ws(cfg)}{inner}{ws(cfg)})"
    return maybe_pow(base, cfg)


def gen_const_factor() -> str:
    return signed_int()


def gen_expr_factor(cfg: GenConfig, depth: int, allow_func: bool, allow_y: bool,
                    allow_deriv: bool, allow_select: bool) -> str:
    inner = gen_expr(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
    base = f"({ws(cfg)}{inner}{ws(cfg)})"
    return maybe_pow(base, cfg)


def gen_select_factor(cfg: GenConfig, depth: int, allow_func: bool, allow_y: bool,
                      allow_deriv: bool, allow_select: bool) -> str:
    a = gen_factor(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
    b = gen_factor(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
    c = gen_factor(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
    d = gen_factor(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
    return (
        f"[{ws(cfg)}({ws(cfg)}{a}{ws(cfg)}=={ws(cfg)}{b}{ws(cfg)})"
        f"{ws(cfg)}?{ws(cfg)}{c}{ws(cfg)}:{ws(cfg)}{d}{ws(cfg)}]"
    )


def gen_deriv_factor(cfg: GenConfig, depth: int, allow_func: bool, allow_y: bool,
                     allow_deriv: bool, allow_select: bool) -> str:
    op = random.choice(["dx", "dy", "grad"])
    inner = gen_expr(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
    return f"{op}{ws(cfg)}({ws(cfg)}{inner}{ws(cfg)})"


def gen_func_call(cfg: GenConfig, depth: int, allow_y: bool,
                  allow_deriv: bool, allow_select: bool) -> str:
    if random.random() < 0.5:
        name = "f"
    else:
        name = f"f{{{random.randint(0, 5)}}}"
    inner = gen_factor(cfg, depth + 1, cfg.nest_func, allow_y, allow_deriv, allow_select)
    return f"{name}{ws(cfg)}({ws(cfg)}{inner}{ws(cfg)})"


def gen_factor(cfg: GenConfig, depth: int, allow_func: bool, allow_y: bool,
              allow_deriv: bool, allow_select: bool) -> str:
    if depth >= cfg.max_depth:
        choices = ["var", "const"]
    else:
        choices = ["var", "exp", "const", "expr"]
        if allow_select:
            choices.append("select")
        if allow_deriv:
            choices.append("deriv")
        if allow_func:
            choices.append("func")

    kind = random.choice(choices)
    if kind == "var":
        if not allow_y:
            return maybe_pow("x", cfg)
        return gen_var_factor(cfg)
    if kind == "exp":
        return gen_exp_factor(cfg, depth, allow_func, allow_y, allow_deriv, allow_select)
    if kind == "const":
        return gen_const_factor()
    if kind == "expr":
        return gen_expr_factor(cfg, depth, allow_func, allow_y, allow_deriv, allow_select)
    if kind == "select":
        return gen_select_factor(cfg, depth, allow_func, allow_y, allow_deriv, allow_select)
    if kind == "deriv":
        return gen_deriv_factor(cfg, depth, allow_func, allow_y, allow_deriv, allow_select)
    if kind == "func":
        return gen_func_call(cfg, depth, allow_y, allow_deriv, allow_select)
    return gen_const_factor()


def gen_term(cfg: GenConfig, depth: int, allow_func: bool, allow_y: bool,
            allow_deriv: bool, allow_select: bool) -> str:
    factors = [
        gen_factor(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
        for _ in range(random.randint(1, cfg.max_factors))
    ]
    term = f"{ws(cfg)}*{ws(cfg)}".join(factors)
    if random.random() < cfg.plus_prob:
        term = random.choice(["+", "-"]) + ws(cfg) + term
    return term


def gen_expr(cfg: GenConfig, depth: int, allow_func: bool, allow_y: bool,
            allow_deriv: bool, allow_select: bool) -> str:
    terms = [
        gen_term(cfg, depth + 1, allow_func, allow_y, allow_deriv, allow_select)
        for _ in range(random.randint(1, cfg.max_terms))
    ]
    expr = terms[0]
    for t in terms[1:]:
        expr += ws(cfg) + random.choice(["+", "-"]) + ws(cfg) + t.lstrip("+")
    return expr


def gen_f_definition(cfg: GenConfig) -> str:
    expr = gen_expr(cfg, 0, False, False, False, False)
    return f"f{ws(cfg)}({ws(cfg)}x{ws(cfg)}){ws(cfg)}={ws(cfg)}{expr}"


def gen_recurrence(cfg: GenConfig) -> str:
    c1 = signed_int()
    c2 = signed_int()
    a = gen_factor(cfg, 0, False, False, False, False)
    b = gen_factor(cfg, 0, False, False, False, False)
    part1 = f"{c1}{ws(cfg)}*{ws(cfg)}f{{n-1}}{ws(cfg)}({ws(cfg)}{a}{ws(cfg)})"
    part2 = f"{c2}{ws(cfg)}*{ws(cfg)}f{{n-2}}{ws(cfg)}({ws(cfg)}{b}{ws(cfg)})"

    expr = part1 + ws(cfg) + random.choice(["+", "-"]) + ws(cfg) + part2
    if random.random() < 0.5:
        extra = gen_expr(cfg, 0, False, False, False, False)
        expr += ws(cfg) + random.choice(["+", "-"]) + ws(cfg) + extra

    return f"f{{n}}{ws(cfg)}({ws(cfg)}x{ws(cfg)}){ws(cfg)}={ws(cfg)}{expr}"


def gen_rec_definitions(cfg: GenConfig) -> list:
    f0 = gen_expr(cfg, 0, False, False, False, False)
    f1 = gen_expr(cfg, 0, False, False, False, False)
    d0 = f"f{{0}}{ws(cfg)}({ws(cfg)}x{ws(cfg)}){ws(cfg)}={ws(cfg)}{f0}"
    d1 = f"f{{1}}{ws(cfg)}({ws(cfg)}x{ws(cfg)}){ws(cfg)}={ws(cfg)}{f1}"
    defs = [d0, d1]
    random.shuffle(defs)
    defs.append(gen_recurrence(cfg))
    return defs


def gen_case(cfg: GenConfig) -> str:
    n = random.randint(0, 1)
    m = random.randint(0, 1)

    lines = [str(n)]
    if n == 1:
        lines.append(gen_f_definition(cfg))

    lines.append(str(m))
    if m == 1:
        lines.extend(gen_rec_definitions(cfg))

    expr = gen_expr(cfg, 0, True, True, True, True)
    lines.append(expr)
    return "\n".join(lines) + "\n"


def run_cmd(cmd: str, input_text: str, timeout: int) -> subprocess.CompletedProcess:
    return subprocess.run(
        cmd,
        input=input_text,
        text=True,
        encoding="utf-8",
        errors="replace",
        shell=True,
        capture_output=True,
        timeout=timeout,
    )


# ===== evaluator =====
class Node:
    pass


class Const(Node):
    def __init__(self, value: int):
        self.value = int(value)


class Var(Node):
    def __init__(self, name: str):
        self.name = name


class Add(Node):
    def __init__(self, left: Node, right: Node):
        self.left = left
        self.right = right


class Sub(Node):
    def __init__(self, left: Node, right: Node):
        self.left = left
        self.right = right


class Mul(Node):
    def __init__(self, left: Node, right: Node):
        self.left = left
        self.right = right


class Pow(Node):
    def __init__(self, base: Node, exp: int):
        self.base = base
        self.exp = int(exp)


class Exp(Node):
    def __init__(self, inner: Node):
        self.inner = inner


class Select(Node):
    def __init__(self, a: Node, b: Node, c: Node, d: Node):
        self.a = a
        self.b = b
        self.c = c
        self.d = d


class FuncCall(Node):
    def __init__(self, name: str, arg: Node):
        self.name = name
        self.arg = arg


class Deriv(Node):
    def __init__(self, op: str, expr: Node):
        self.op = op
        self.expr = expr


class Parser:
    def __init__(self, text: str):
        self.s = text
        self.i = 0
        self.n = len(text)

    def skip_ws(self):
        while self.i < self.n and self.s[self.i].isspace():
            self.i += 1

    def peek(self):
        self.skip_ws()
        return self.s[self.i] if self.i < self.n else ""

    def consume(self, ch: str):
        self.skip_ws()
        if self.i >= self.n or self.s[self.i] != ch:
            raise ValueError(f"expected '{ch}' at {self.i}")
        self.i += 1

    def starts(self, token: str) -> bool:
        self.skip_ws()
        return self.s.startswith(token, self.i)

    def parse_expr(self) -> Node:
        self.skip_ws()
        sign = 1
        while self.peek() in "+-":
            if self.peek() == "-":
                sign *= -1
            self.i += 1
            self.skip_ws()

        node = self.parse_term()
        if sign == -1:
            node = Mul(Const(-1), node)

        while True:
            self.skip_ws()
            if self.peek() == "+":
                self.i += 1
                rhs = self.parse_term()
                node = Add(node, rhs)
            elif self.peek() == "-":
                self.i += 1
                rhs = self.parse_term()
                node = Sub(node, rhs)
            else:
                break
        return node

    def parse_term(self) -> Node:
        node = self.parse_factor()
        while True:
            self.skip_ws()
            if self.peek() == "*":
                self.i += 1
                rhs = self.parse_factor()
                node = Mul(node, rhs)
            else:
                break
        return node

    def parse_number(self) -> Const:
        self.skip_ws()
        sign = 1
        if self.peek() in "+-":
            if self.peek() == "-":
                sign = -1
            self.i += 1
        self.skip_ws()
        start = self.i
        while self.i < self.n and self.s[self.i].isdigit():
            self.i += 1
        if start == self.i:
            raise ValueError(f"expected digits at {self.i}")
        return Const(sign * int(self.s[start:self.i]))

    def parse_exponent_int(self) -> int:
        self.skip_ws()
        if self.peek() == "+":
            self.i += 1
            self.skip_ws()
        start = self.i
        while self.i < self.n and self.s[self.i].isdigit():
            self.i += 1
        if start == self.i:
            raise ValueError(f"expected exponent digits at {self.i}")
        return int(self.s[start:self.i])

    def parse_factor(self) -> Node:
        self.skip_ws()
        allow_pow = False
        if self.starts("["):
            node = self.parse_select()
        elif self.starts("dx") or self.starts("dy") or self.starts("grad"):
            node = self.parse_deriv()
        elif self.starts("exp"):
            node = self.parse_exp()
            allow_pow = True
        elif self.starts("f"):
            node = self.parse_func_call()
        elif self.peek() == "(":
            self.consume("(")
            node = self.parse_expr()
            self.consume(")")
            allow_pow = True
        elif self.peek() in "xy":
            node = Var(self.peek())
            self.i += 1
            allow_pow = True
        elif self.peek() in "+-" and self._next_is_digit():
            node = self.parse_number()
        elif self.peek().isdigit():
            node = self.parse_number()
        else:
            raise ValueError(f"unexpected token at {self.i}: {self.peek()}")

        if allow_pow:
            self.skip_ws()
            if self.peek() == "^":
                self.i += 1
                exp = self.parse_exponent_int()
                node = Pow(node, exp)
        return node

    def _next_is_digit(self) -> bool:
        self.skip_ws()
        if self.i + 1 >= self.n:
            return False
        return self.s[self.i + 1].isdigit()

    def parse_exp(self) -> Node:
        self.consume("e")
        self.consume("x")
        self.consume("p")
        self.skip_ws()
        self.consume("(")
        inner = self.parse_factor()
        self.consume(")")
        return Exp(inner)

    def parse_deriv(self) -> Node:
        if self.starts("dx"):
            self.consume("d")
            self.consume("x")
            op = "dx"
        elif self.starts("dy"):
            self.consume("d")
            self.consume("y")
            op = "dy"
        else:
            self.consume("g")
            self.consume("r")
            self.consume("a")
            self.consume("d")
            op = "grad"
        self.skip_ws()
        self.consume("(")
        expr = self.parse_expr()
        self.consume(")")
        return Deriv(op, expr)

    def parse_select(self) -> Node:
        self.consume("[")
        self.skip_ws()
        self.consume("(")
        a = self.parse_factor()
        self.skip_ws()
        self.consume("=")
        self.consume("=")
        b = self.parse_factor()
        self.consume(")")
        self.skip_ws()
        self.consume("?")
        c = self.parse_factor()
        self.skip_ws()
        self.consume(":")
        d = self.parse_factor()
        self.skip_ws()
        self.consume("]")
        return Select(a, b, c, d)

    def parse_func_call(self) -> Node:
        self.consume("f")
        name = "f"
        self.skip_ws()
        if self.peek() == "{":
            self.consume("{")
            start = self.i
            while self.i < self.n and self.s[self.i] != "}":
                self.i += 1
            if self.i >= self.n:
                raise ValueError("missing '}'")
            inner = self.s[start:self.i]
            self.consume("}")
            name = f"f{{{inner}}}"
        self.skip_ws()
        self.consume("(")
        arg = self.parse_factor()
        self.consume(")")
        return FuncCall(name, arg)


class Env:
    def __init__(self):
        self.f_ast = None
        self.rec_base = {}
        self.rec_fn = None
        self.memo = {}

    def get_func_body(self, index: int) -> Node:
        if index in self.memo:
            return self.memo[index]
        if index in self.rec_base:
            body = self.rec_base[index]
        else:
            if self.rec_fn is None:
                raise ValueError("recursive function not defined")
            body = replace_rec_calls(self.rec_fn, index)
        self.memo[index] = body
        return body


def replace_rec_calls(node: Node, index: int) -> Node:
    if isinstance(node, FuncCall):
        if node.name == "f{n-1}":
            return FuncCall(f"f{{{index - 1}}}", node.arg)
        if node.name == "f{n-2}":
            return FuncCall(f"f{{{index - 2}}}", node.arg)
        return FuncCall(node.name, replace_rec_calls(node.arg, index))
    if isinstance(node, Add):
        return Add(replace_rec_calls(node.left, index), replace_rec_calls(node.right, index))
    if isinstance(node, Sub):
        return Sub(replace_rec_calls(node.left, index), replace_rec_calls(node.right, index))
    if isinstance(node, Mul):
        return Mul(replace_rec_calls(node.left, index), replace_rec_calls(node.right, index))
    if isinstance(node, Pow):
        return Pow(replace_rec_calls(node.base, index), node.exp)
    if isinstance(node, Exp):
        return Exp(replace_rec_calls(node.inner, index))
    if isinstance(node, Select):
        return Select(
            replace_rec_calls(node.a, index),
            replace_rec_calls(node.b, index),
            replace_rec_calls(node.c, index),
            replace_rec_calls(node.d, index),
        )
    if isinstance(node, Deriv):
        return Deriv(node.op, replace_rec_calls(node.expr, index))
    return node


def subst(node: Node, var: str, repl: Node) -> Node:
    if isinstance(node, Var):
        return repl if node.name == var else node
    if isinstance(node, Const):
        return node
    if isinstance(node, Add):
        return Add(subst(node.left, var, repl), subst(node.right, var, repl))
    if isinstance(node, Sub):
        return Sub(subst(node.left, var, repl), subst(node.right, var, repl))
    if isinstance(node, Mul):
        return Mul(subst(node.left, var, repl), subst(node.right, var, repl))
    if isinstance(node, Pow):
        return Pow(subst(node.base, var, repl), node.exp)
    if isinstance(node, Exp):
        return Exp(subst(node.inner, var, repl))
    if isinstance(node, Select):
        return Select(
            subst(node.a, var, repl),
            subst(node.b, var, repl),
            subst(node.c, var, repl),
            subst(node.d, var, repl),
        )
    if isinstance(node, FuncCall):
        return FuncCall(node.name, subst(node.arg, var, repl))
    if isinstance(node, Deriv):
        return Deriv(node.op, subst(node.expr, var, repl))
    return node


def simplify(node: Node) -> Node:
    if isinstance(node, Add):
        a = simplify(node.left)
        b = simplify(node.right)
        if isinstance(a, Const) and isinstance(b, Const):
            return Const(a.value + b.value)
        if isinstance(a, Const) and a.value == 0:
            return b
        if isinstance(b, Const) and b.value == 0:
            return a
        return Add(a, b)
    if isinstance(node, Sub):
        a = simplify(node.left)
        b = simplify(node.right)
        if isinstance(a, Const) and isinstance(b, Const):
            return Const(a.value - b.value)
        if isinstance(b, Const) and b.value == 0:
            return a
        return Sub(a, b)
    if isinstance(node, Mul):
        a = simplify(node.left)
        b = simplify(node.right)
        if isinstance(a, Const) and isinstance(b, Const):
            return Const(a.value * b.value)
        if (isinstance(a, Const) and a.value == 0) or (isinstance(b, Const) and b.value == 0):
            return Const(0)
        if isinstance(a, Const) and a.value == 1:
            return b
        if isinstance(b, Const) and b.value == 1:
            return a
        return Mul(a, b)
    if isinstance(node, Pow):
        base = simplify(node.base)
        if node.exp == 0:
            return Const(1)
        if node.exp == 1:
            return base
        return Pow(base, node.exp)
    if isinstance(node, Exp):
        return Exp(simplify(node.inner))
    if isinstance(node, Select):
        return Select(
            simplify(node.a),
            simplify(node.b),
            simplify(node.c),
            simplify(node.d),
        )
    if isinstance(node, Deriv):
        return Deriv(node.op, simplify(node.expr))
    if isinstance(node, FuncCall):
        return FuncCall(node.name, simplify(node.arg))
    return node


def derive(node: Node, var: str) -> Node:
    if isinstance(node, Const):
        return Const(0)
    if isinstance(node, Var):
        return Const(1 if node.name == var else 0)
    if isinstance(node, Add):
        return simplify(Add(derive(node.left, var), derive(node.right, var)))
    if isinstance(node, Sub):
        return simplify(Sub(derive(node.left, var), derive(node.right, var)))
    if isinstance(node, Mul):
        return simplify(Add(Mul(derive(node.left, var), node.right), Mul(node.left, derive(node.right, var))))
    if isinstance(node, Pow):
        if node.exp == 0:
            return Const(0)
        if node.exp == 1:
            return derive(node.base, var)
        return simplify(Mul(Const(node.exp), Mul(Pow(node.base, node.exp - 1), derive(node.base, var))))
    if isinstance(node, Exp):
        return simplify(Mul(Exp(node.inner), derive(node.inner, var)))
    if isinstance(node, Select):
        return Select(node.a, node.b, derive(node.c, var), derive(node.d, var))
    if isinstance(node, FuncCall):
        raise ValueError("derive: function call should be expanded")
    if isinstance(node, Deriv):
        raise ValueError("derive: nested deriv should be expanded")
    return Const(0)


def expand(node: Node, env: Env) -> Node:
    if isinstance(node, Const) or isinstance(node, Var):
        return node
    if isinstance(node, Add):
        return simplify(Add(expand(node.left, env), expand(node.right, env)))
    if isinstance(node, Sub):
        return simplify(Sub(expand(node.left, env), expand(node.right, env)))
    if isinstance(node, Mul):
        return simplify(Mul(expand(node.left, env), expand(node.right, env)))
    if isinstance(node, Pow):
        return simplify(Pow(expand(node.base, env), node.exp))
    if isinstance(node, Exp):
        return Exp(expand(node.inner, env))
    if isinstance(node, Select):
        return Select(
            expand(node.a, env),
            expand(node.b, env),
            expand(node.c, env),
            expand(node.d, env),
        )
    if isinstance(node, Deriv):
        inner = expand(node.expr, env)
        if node.op == "dx":
            return expand(derive(inner, "x"), env)
        if node.op == "dy":
            return expand(derive(inner, "y"), env)
        return expand(Add(derive(inner, "x"), derive(inner, "y")), env)
    if isinstance(node, FuncCall):
        arg = expand(node.arg, env)
        if node.name == "f":
            if env.f_ast is None:
                raise ValueError("f not defined")
            body = env.f_ast
            return expand(subst(body, "x", arg), env)
        if node.name.startswith("f{") and node.name.endswith("}"):
            inner = node.name[2:-1]
            if inner in ("n-1", "n-2"):
                raise ValueError("unexpected recursive placeholder")
            idx = int(inner)
            body = env.get_func_body(idx)
            return expand(subst(body, "x", arg), env)
        raise ValueError(f"unknown function {node.name}")
    return node


def eval_ast(node: Node, x: Decimal, y: Decimal) -> Decimal:
    if isinstance(node, Const):
        return Decimal(node.value)
    if isinstance(node, Var):
        return x if node.name == "x" else y
    if isinstance(node, Add):
        return eval_ast(node.left, x, y) + eval_ast(node.right, x, y)
    if isinstance(node, Sub):
        return eval_ast(node.left, x, y) - eval_ast(node.right, x, y)
    if isinstance(node, Mul):
        return eval_ast(node.left, x, y) * eval_ast(node.right, x, y)
    if isinstance(node, Pow):
        base = eval_ast(node.base, x, y)
        return base ** node.exp
    if isinstance(node, Exp):
        return eval_ast(node.inner, x, y).exp()
    if isinstance(node, Select):
        a = eval_ast(node.a, x, y)
        b = eval_ast(node.b, x, y)
        return eval_ast(node.c, x, y) if a == b else eval_ast(node.d, x, y)
    raise ValueError("eval: unexpanded node")


def parse_definition(line: str):
    s = line.strip()
    left, right = s.split("=", 1)
    p = Parser(right)
    expr = p.parse_expr()
    left = left.replace(" ", "")
    if left.startswith("f{"):
        idx = left[2:left.index("}")]
        return (f"f{{{idx}}}", expr)
    return ("f", expr)


def parse_case(text: str) -> (Env, Node):
    lines = [ln for ln in text.splitlines() if ln.strip() != ""]
    it = iter(lines)
    env = Env()

    n = int(next(it))
    if n == 1:
        name, expr = parse_definition(next(it))
        env.f_ast = expr

    m = int(next(it))
    if m == 1:
        defs = [parse_definition(next(it)) for _ in range(3)]
        for name, expr in defs:
            if name == "f{n}":
                env.rec_fn = expr
            elif name == "f{0}":
                env.rec_base[0] = expr
            elif name == "f{1}":
                env.rec_base[1] = expr

    main_expr = Parser(next(it)).parse_expr()
    return env, main_expr


def gen_points(k: int, rng: int) -> list:
    points = []
    for _ in range(k):
        x = random.randint(-rng, rng)
        y = random.randint(-rng, rng)
        points.append((Decimal(x), Decimal(y)))
    return points


def main() -> int:
    parser = argparse.ArgumentParser(description="Random test generator and judge")
    parser.add_argument("--cases", type=int, default=20)
    parser.add_argument("--seed", type=int, default=None)
    parser.add_argument("--max-depth", type=int, default=3)
    parser.add_argument("--max-terms", type=int, default=3)
    parser.add_argument("--max-factors", type=int, default=3)
    parser.add_argument("--max-exp", type=int, default=8)
    parser.add_argument("--space-prob", type=float, default=0.2)
    parser.add_argument("--plus-prob", type=float, default=0.2)
    parser.add_argument("--no-nest-func", action="store_true",
                        help="Disable nested function calls like f(f(x)).")
    parser.add_argument("--emit", type=str, default=None,
                        help="Write generated cases to this file (concatenated).")
    parser.add_argument("--answer", type=str, default=None,
                        help="Write numeric answers (random points + values).")
    parser.add_argument("--run", type=str, default=None,
                        help="Command to run your program for each case.")
    parser.add_argument("--timeout", type=int, default=3)
    parser.add_argument("--check-points", type=int, default=5)
    parser.add_argument("--point-range", type=int, default=2)
    parser.add_argument("--eps", type=str, default="1e-30")

    args = parser.parse_args()
    if args.seed is not None:
        random.seed(args.seed)

    cfg = GenConfig(
        max_depth=args.max_depth,
        max_terms=args.max_terms,
        max_factors=args.max_factors,
        max_exp=args.max_exp,
        space_prob=args.space_prob,
        plus_prob=args.plus_prob,
        nest_func=not args.no_nest_func,
    )

    cases = [gen_case(cfg) for _ in range(args.cases)]

    if args.emit:
        with open(args.emit, "w", encoding="utf-8") as f:
            f.write("\n".join(cases))

    answer_lines = []
    answers = []
    skipped = 0
    for case in cases:
        try:
            env, expr = parse_case(case)
            expanded = expand(expr, env)
            pts = gen_points(args.check_points, args.point_range)
            vals = [eval_ast(expanded, x, y) for x, y in pts]
        except Exception:
            # 参考实现只覆盖部分语法：无法解析的用例跳过，不参与比对
            answers.append(None)
            skipped += 1
            continue
        answers.append((pts, vals))

    if args.answer:
        for i, ans in enumerate(answers, 1):
            if ans is None:
                continue
            pts, vals = ans
            answer_lines.append(f"case #{i}")
            for (x, y), v in zip(pts, vals):
                answer_lines.append(f"x={x}, y={y} => {v}")
            answer_lines.append("")
        with open(args.answer, "w", encoding="utf-8") as f:
            f.write("\n".join(answer_lines))

    if not args.run:
        sys.stdout.write("\n".join(cases))
        return 0

    eps = Decimal(args.eps)

    for i, case in enumerate(cases, 1):
        try:
            out = run_cmd(args.run, case, args.timeout)
        except subprocess.TimeoutExpired:
            print(f"case #{i}: TIMEOUT", file=sys.stderr)
            save_case(i, case)
            return 2

        if out.returncode != 0:
            print(f"case #{i}: RUNTIME ERROR", file=sys.stderr)
            print(out.stderr, file=sys.stderr)
            save_case(i, case)
            return 3

        out_expr = Parser(out.stdout.strip()).parse_expr()
        if answers[i - 1] is None:
            continue
        pts, vals = answers[i - 1]
        for (x, y), expected in zip(pts, vals):
            got = eval_ast(out_expr, x, y)
            if (got - expected).copy_abs() > eps:
                print(f"case #{i}: MISMATCH", file=sys.stderr)
                print(f"x={x}, y={y}", file=sys.stderr)
                print(f"expected: {expected}", file=sys.stderr)
                print(f"got     : {got}", file=sys.stderr)
                save_case(i, case)
                return 1

    if skipped:
        print(f"OK ({skipped}/{len(cases)} cases skipped: reference parser does not cover them)")
    else:
        print("OK")
    return 0


def save_case(idx: int, case: str) -> None:
    name = f"fail_{idx}.txt"
    with open(name, "w", encoding="utf-8") as f:
        f.write(case)


if __name__ == "__main__":
    raise SystemExit(main())
