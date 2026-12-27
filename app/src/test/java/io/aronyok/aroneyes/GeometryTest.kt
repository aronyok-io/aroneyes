package io.aronyok.aroneyes

import org.junit.Assert.*
import org.junit.Test

class GeometryTest {
    @Test fun preservesResolution() {
        assertEquals(4032 to 3024,full.dimensions(4032,3024))
    }
    @Test fun rejectsCrossedOrDegenerateCorners() {
        assertFalse(listOf(full[0],full[2],full[1],full[3]).valid())
        assertFalse(List(4){full.first()}.valid())
        assertFalse(full.reversed().valid())
    }
    @Test fun rejectsOutOfBoundsAndNan() {
        for (x in listOf(-.1f,Float.NaN,1.2f))
            assertFalse((listOf(Corner(x,0f))+full.drop(1)).valid())
    }
    @Test fun usesLongerOppositeSides() {
        assertEquals(1000 to 798,listOf(Corner(.1f,.1f),Corner(.9f,.1f),
            Corner(1f,.9f),Corner(0f,.9f)).dimensions(1000,990))
    }
    @Test fun rejectsOversize() {
        assertTrue(allowed(8000,8000))
        assertFalse(allowed(8001,8000))
        assertFalse(allowed(Int.MAX_VALUE,Int.MAX_VALUE))
        assertFalse(allowed(0,5))
    }
}
