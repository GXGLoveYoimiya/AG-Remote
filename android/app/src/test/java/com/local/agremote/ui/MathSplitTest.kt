package com.local.agremote.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** 长行内公式拆段（GitHub Issue #3：竖屏长公式右边被截断） */
class MathSplitTest {

    /** 取出 normalizeMath 结果里所有的行内公式 $$…$$（拆开的几段各算一个） */
    private fun inlines(md: String): List<String> =
        Regex("""\$\$([^$\n]+?)\$\$""").findAll(normalizeMath(md)).map { it.groupValues[1] }.toList()

    @Test fun issueExample1() {
        val md = """1. 把分子 ${'$'}x${'$'} 凑出分母的 ${'$'}(1+x)${'$'}：
   ${'$'}x = (1+x) - 1${'$'}，拆成两项：${'$'}\int \frac{x\mathrm{e}^x}{(1+x)^2}\,\mathrm{d}x = \int \frac{\mathrm{e}^x}{1+x}\,\mathrm{d}x - \int \frac{\mathrm{e}^x}{(1+x)^2}\,\mathrm{d}x${'$'}"""
        assertEquals(listOf(
            "x", "(1+x)", "x = (1+x) - 1", // 短的不拆
            """\int \frac{x\mathrm{e}^x}{(1+x)^2}\,\mathrm{d}x\;""",    // 等号前拆：前一段末尾补等号左边的空
            """= \int \frac{\mathrm{e}^x}{1+x}\,\mathrm{d}x\:""",        // 这段还长，再在减号前拆
            """-\: \int \frac{\mathrm{e}^x}{(1+x)^2}\,\mathrm{d}x""",    // 减号右边补空
        ), inlines(md))
        // 段之间：等号前是 MATH_SEP_REL，减号前是 MATH_SEP_BIN
        val n = normalizeMath(md)
        assertEquals(1, n.count { it == MATH_SEP_REL })
        assertEquals(1, n.count { it == MATH_SEP_BIN })
    }

    @Test fun leftRightNotSplit() {
        // \left( … \right) 里的 = 不能拆
        val body = """\frac{\mathrm{d}x}{(1+x)^2} = \mathrm{d}\left(-\frac{1}{1+x} = y\right)"""
        assertEquals(listOf("""\frac{\mathrm{d}x}{(1+x)^2}""", """= \mathrm{d}\left(-\frac{1}{1+x} = y\right)"""), splitInlineMath(body))
    }

    @Test fun longChain() {
        val body = """(a+b)^2 = a^2 + 2ab + b^2 = (a-b)^2 + 4ab \approx 4ab \leq 2(a^2+b^2) \neq 0"""
        assertEquals(listOf("(a+b)^2", "= a^2 + 2ab + b^2", "= (a-b)^2 + 4ab", """\approx 4ab""", """\leq 2(a^2+b^2)""", """\neq 0"""),
            splitInlineMath(body))
    }

    @Test fun binaryNoRelation() {
        // 没有等号的超长公式：在最外层的加号前拆；括号里的加号、负号不拆
        val body = """\sum_{k=1}^{n} \frac{1}{k(k+1)} + \prod_{j=1}^{m} \left(1 + \frac{1}{j^2}\right) - \lim_{n\to\infty} a_n"""
        assertEquals(listOf("""\sum_{k=1}^{n} \frac{1}{k(k+1)}""", """+ \prod_{j=1}^{m} \left(1 + \frac{1}{j^2}\right)""", """- \lim_{n\to\infty} a_n"""),
            splitBinaryMath(body))
    }

    @Test fun unaryMinusNotSplit() {
        // = 后面、开头的负号是正负号，不是减法
        assertEquals(listOf("""= -\frac{\mathrm{e}^x}{1+x} + \int \frac{\mathrm{e}^x}{1+x}\,\mathrm{d}x""").let {
            listOf("""= -\frac{\mathrm{e}^x}{1+x}""", """+ \int \frac{\mathrm{e}^x}{1+x}\,\mathrm{d}x""")
        }, splitBinaryMath("""= -\frac{\mathrm{e}^x}{1+x} + \int \frac{\mathrm{e}^x}{1+x}\,\mathrm{d}x"""))
    }

    @Test fun parenthesesNotSplit() {
        // 圆括号里的减号、加号不拆，只在括号外面的加号前拆
        val body = """= (a-b)^2 + (b-c)^2 + (c-a)^2 + 3(ab+bc+ca)"""
        assertEquals(listOf("""= (a-b)^2""", """+ (b-c)^2""", """+ (c-a)^2""", """+ 3(ab+bc+ca)"""), splitBinaryMath(body))
        // 半开区间 [0, 1) 左右各一个，照样能拆（每段都是完整公式）
        assertEquals(listOf("""x \in [0, 1)""", "+ y", "- z", "+ w", "+ 1234567890"), splitBinaryMath("""x \in [0, 1) + y - z + w + 1234567890"""))
        // 真配不上（多一个左括号）就整条不拆
        assertEquals(listOf("""f(x + y - z + w + 1234567890"""), splitBinaryMath("""f(x + y - z + w + 1234567890"""))
    }

    @Test fun bracesNotSplit() {
        // {} 里的 = 不拆（比如 \sum_{i=1} 和 \text{…=…}）
        val body = """\sum_{i=1}^{n} i^2 \cdot \text{where a=b} + \prod_{k=1}^{m} k"""
        assertEquals(listOf(body), splitInlineMath(body))
    }

    @Test fun shortAndEnvironmentsNotSplit() {
        assertEquals(listOf("a = b"), splitInlineMath("a = b"))
        assertEquals(listOf("a + b"), splitBinaryMath("a + b"))
        val env = """\begin{aligned} a &= b + c + d + e + f \\ &= g + h + i + j \end{aligned}"""
        assertEquals(listOf(env), splitInlineMath(env))
        assertEquals(listOf(env), splitBinaryMath(env))
    }

    @Test fun punctuationStaysWithFormula() {
        // 公式后面紧跟的中文冒号、前面的左括号不许和公式分开折行
        val n = normalizeMath("凑出分母的 ${'$'}(1+x)${'$'}：下一句（${'$'}a+b${'$'}）")
        val d = "${'$'}${'$'}"
        val w = Char(0x2060)
        assertEquals("凑出分母的 ${d}(1+x)${d}${w}：下一句（${w}${d}a+b${d}${w}）", n)
    }

    @Test fun moneyNotMath() {
        assertEquals(emptyList<String>(), inlines("价格是 $5 和 $10 之间"))
    }
}
