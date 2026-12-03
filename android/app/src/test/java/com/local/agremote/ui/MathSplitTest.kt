package com.local.agremote.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** 长行内公式拆段（GitHub Issue #3：竖屏长公式右边被截断） */
class MathSplitTest {

    /** 取出 normalizeMath 结果里所有的行内公式 $$…$$ */
    private fun inlines(md: String): List<String> =
        Regex("""\$\$([^$\n]+)\$\$""").findAll(normalizeMath(md)).map { it.groupValues[1] }.toList()

    @Test fun issueExample1() {
        val md = """1. 把分子 ${'$'}x${'$'} 凑出分母的 ${'$'}(1+x)${'$'}：
   ${'$'}x = (1+x) - 1${'$'}，拆成两项：${'$'}\int \frac{x\mathrm{e}^x}{(1+x)^2}\,\mathrm{d}x = \int \frac{\mathrm{e}^x}{1+x}\,\mathrm{d}x - \int \frac{\mathrm{e}^x}{(1+x)^2}\,\mathrm{d}x${'$'}"""
        assertEquals(listOf(
            "x", "(1+x)", "x = (1+x) - 1", // 短的不拆
            """\int \frac{x\mathrm{e}^x}{(1+x)^2}\,\mathrm{d}x""",
            """= \int \frac{\mathrm{e}^x}{1+x}\,\mathrm{d}x - \int \frac{\mathrm{e}^x}{(1+x)^2}\,\mathrm{d}x""",
        ), inlines(md))
    }

    @Test fun issueExample2_leftRightNotSplit() {
        // \left( … \right) 里的 = 不能拆
        val body = """\frac{\mathrm{d}x}{(1+x)^2} = \mathrm{d}\left(-\frac{1}{1+x} = y\right)"""
        assertEquals(listOf("""\frac{\mathrm{d}x}{(1+x)^2}""", """= \mathrm{d}\left(-\frac{1}{1+x} = y\right)"""), splitInlineMath(body))
    }

    @Test fun longChain() {
        val body = """(a+b)^2 = a^2 + 2ab + b^2 = (a-b)^2 + 4ab \approx 4ab \leq 2(a^2+b^2) \neq 0"""
        assertEquals(listOf("(a+b)^2", "= a^2 + 2ab + b^2", "= (a-b)^2 + 4ab", """\approx 4ab""", """\leq 2(a^2+b^2)""", """\neq 0"""),
            splitInlineMath(body))
    }

    @Test fun bracesNotSplit() {
        // {} 里的 = 不拆（比如 \sum_{i=1} 和 \text{…=…}）
        val body = """\sum_{i=1}^{n} i^2 \cdot \text{where a=b} + \prod_{k=1}^{m} k"""
        assertEquals(listOf(body), splitInlineMath(body))
    }

    @Test fun shortAndEnvironmentsNotSplit() {
        assertEquals(listOf("a = b"), splitInlineMath("a = b"))
        val env = """\begin{aligned} a &= b + c + d + e + f \\ &= g + h + i + j \end{aligned}"""
        assertEquals(listOf(env), splitInlineMath(env))
    }

    @Test fun moneyNotMath() {
        assertEquals(emptyList<String>(), inlines("价格是 $5 和 $10 之间"))
    }
}
