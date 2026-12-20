package dev.mininghelmet.mc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The light's color from the dye's. */
final class LampTest {
    @Test
    void shinesAtFullStrengthInAnyDyedColor() {
        assertEquals(Lamp.WARM, Lamp.fullBright(Lamp.WARM));
        assertEquals(0xFF0000, Lamp.fullBright(0x200000));
        assertEquals(0x7FFF00, Lamp.fullBright(0x408000));
        assertEquals(0xFFFFFF, Lamp.fullBright(0x1D1D1D));
        assertEquals(0xFFFFFF, Lamp.fullBright(0));
    }
}
