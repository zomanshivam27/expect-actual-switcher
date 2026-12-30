package dev.expectactual.switcher

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class ExpectActualLineMarkerProviderTest : BasePlatformTestCase() {

    private fun markedNames(code: String): List<String> {
        val file = myFixture.configureByText("Sample.kt", code)
        val provider = ExpectActualLineMarkerProvider()
        return com.intellij.psi.util.PsiTreeUtil.collectElements(file) { it.firstChild == null }
            .mapNotNull { provider.getLineMarkerInfo(it)?.element?.text }
    }

    fun testMarksOnlyTopLevelActualDeclarations() {
        assertEquals(
            listOf("B", "C", "e"),
            markedNames(
                """
                expect class A { fun member() }
                actual object B { actual fun member() {} }
                actual typealias C = String
                expect fun d()
                actual val e = 1
                """.trimIndent(),
            ),
        )
    }

    fun testIgnoresOrdinaryDeclarations() {
        assertEmpty(markedNames("class A { fun b() {} }\nfun c() {}\nval d = 1"))
    }

    fun testSourceSetFromPath() {
        assertEquals("iosMain", sourceSetFromPath("/x/src/app/src/iosMain/kotlin/a/Foo.kt"))
        assertNull(sourceSetFromPath("/x/Foo.kt"))
    }
}
