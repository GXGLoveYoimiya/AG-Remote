package com.local.agremote.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** 模型写错列数的表格也要按原生表格显示，列对得上 */
class TableSplitTest {
    @Test fun headerMissingIndexColumn() {
        // 表头漏了最前面的“题号”列（3 格），分隔行和数据行都是 4 格
        val md = "| 你的作答 | 正解 | 错因速记 |\n| :---: | :--- | :--- | :--- |\n" +
            "| 6 | 地鉄 `ちかてつ` | **地下鉄**（`ちかてつ`） | 加个「下」 |\n" +
            "| 13 | 季節 `きっせつ` | **季節（`きせつ`）** | 没有促音 |\n" +
            "| 14 | — | **荷物（`にもつ`）** | 行李 |"
        val t = splitTables(md).single() as MdSeg.Table
        assertEquals(listOf("", "你的作答", "正解", "错因速记"), t.header)
        assertEquals(listOf("6", "地鉄 `ちかてつ`", "**地下鉄**（`ちかてつ`）", "加个「下」"), t.rows[0])
        assertEquals(3, t.rows.size)
    }

    @Test fun headerMissingLastColumn() {
        // 第一格不是编号时，缺的表头补在后面
        val md = "| 名字 | 说明 |\n| --- | --- | --- |\n| 苹果 | 水果 | 红色 |"
        val t = splitTables(md).single() as MdSeg.Table
        assertEquals(listOf("名字", "说明", ""), t.header)
        assertEquals(listOf("苹果", "水果", "红色"), t.rows[0])
    }

    @Test fun normalTableUnchanged() {
        val md = "| a | b |\n| --- | --- |\n| 1 | 2 |"
        val t = splitTables(md).single() as MdSeg.Table
        assertEquals(listOf("a", "b"), t.header)
        assertEquals(listOf(listOf("1", "2")), t.rows)
    }
}
