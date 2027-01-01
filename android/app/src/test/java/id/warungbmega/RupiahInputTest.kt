package id.warungbmega

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class RupiahInputTest {
    @Test
    fun formatsRupiahWithoutChangingTheStoredDigits() {
        val cases = mapOf("" to "", "0" to "0", "999" to "999", "20000" to "20.000",
            "1000000000" to "1.000.000.000")
        cases.forEach { (digits, displayed) ->
            val result = RupiahInput.filter(AnnotatedString(digits))
            assertEquals(displayed, result.text.text)
            for (offset in 0..digits.length) {
                val visualOffset = result.offsetMapping.originalToTransformed(offset)
                assertEquals(offset, result.offsetMapping.transformedToOriginal(visualOffset))
            }
            for (offset in 0..displayed.length) {
                assertEquals(
                    displayed.take(offset).count(Char::isDigit),
                    result.offsetMapping.transformedToOriginal(offset)
                )
            }
        }
    }
}
