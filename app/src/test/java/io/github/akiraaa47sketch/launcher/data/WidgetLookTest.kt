package io.github.akiraaa47sketch.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetLookTest {

    @Test
    fun theLookAsDesignedKeepsNothing() {
        assertEquals("{}", WidgetLook().toJson())
        assertEquals(WidgetLook(), WidgetLook.fromJson(""))
        assertEquals(WidgetLook(), WidgetLook.fromJson(null))
        assertEquals(WidgetLook(), WidgetLook.fromJson("not json"))
    }

    @Test
    fun jsonRoundTrip() {
        val weather = WidgetParts.of(WidgetKind.Weather)
        val look = WidgetLook(
            tint = WidgetTint.Orange,
            font = ClockFont.Rounded,
            weight = 0.25f,
            digits = ClockColor.Sunset,
            card = false,
            glass = 0.75f,
            textSize = 0.8f,
        ).withPart(weather.first { it.key == "city" }, false)
        assertEquals(look, WidgetLook.fromJson(look.toJson()))
    }

    @Test
    fun unknownNamesFallBackToTheDesign() {
        val look = WidgetLook.fromJson("""{"tint":"Magenta","font":"Comic","weight":7,"glass":-1}""")
        assertEquals(WidgetTint.Theme, look.tint)
        assertEquals(ClockFont.Classic, look.font)
        assertEquals(1f, look.weight)
        assertEquals(0f, look.glass)
    }

    @Test
    fun partsAreOnAsDesigned() {
        val look = WidgetLook()
        assertTrue(look.shows(WidgetKind.Weather, "city"))
        // the seconds hand of the analog clock is off until turned on
        assertFalse(look.shows(WidgetKind.AnalogClock, "seconds"))
        // a part a widget doesn't have always "shows"
        assertTrue(look.shows(WidgetKind.Weather, "nothing"))

        val seconds = WidgetParts.of(WidgetKind.AnalogClock).first { it.key == "seconds" }
        val on = look.withPart(seconds, true)
        assertTrue(on.shows(WidgetKind.AnalogClock, "seconds"))
        // back as designed, nothing is kept for it
        assertEquals(look, on.withPart(seconds, false))
    }

    @Test
    fun weightAndTextSize() {
        assertEquals(500, WidgetLook().fontWeight(500))
        assertEquals(100, WidgetLook(weight = 0f).fontWeight(500))
        assertEquals(900, WidgetLook(weight = 1f).fontWeight(500))
        assertEquals(1f, WidgetLook().textScale, 0.0001f)
        assertEquals(0.75f, WidgetLook(textSize = 0f).textScale, 0.0001f)
        assertEquals(1.35f, WidgetLook(textSize = 1f).textScale, 0.0001f)
    }

    @Test
    fun everyWidgetButTheSpacerHasAStyle() {
        WidgetKind.entries.forEach { kind ->
            assertEquals(kind != WidgetKind.Spacer, WidgetParts.styleable(kind))
            // the parts of a widget have different keys
            val keys = WidgetParts.of(kind).map { it.key }
            assertEquals(keys.size, keys.toSet().size)
        }
    }

    @Test
    fun theLookIsKeptInTheLayout() {
        val layout = HomeLayout.build(listOf("a/.A"), listOf("b/.B"), emptyList(), emptyMap())
        val (id, withId) = layout.newId()
        val look = WidgetLook(tint = WidgetTint.Green, font = ClockFont.Serif).toJson()
        val edited = withId
            .withNewRow(0, WidgetItem.BuiltIn(id, WidgetKind.Albums), 380f)
            .withLook(id, look)
        val back = HomeLayout.fromJson(edited.toJson())!!
        assertEquals(edited, back)
        assertEquals(look, (back.item(id) as WidgetItem.BuiltIn).look)
    }
}
