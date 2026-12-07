package com.local.agremote.ui

import org.junit.Assert.assertTrue
import org.junit.Test

/** 行内代码按显示宽度决定画成胶囊（不折行）还是可折行样式 */
class CodeWidthTest {
    @Test fun shortJapaneseStaysPill() = assertTrue(displayWidth("じょうきゅうしゃ (上級者)") <= 26)
    @Test fun longJapaneseWraps() = assertTrue(displayWidth("じょうきゅうクラス ⑤ (上級クラス) [名]高级班") > 26)
    @Test fun asciiCountsSingle() = assertTrue(displayWidth("gradle assembleRelease -q") <= 26)
}
