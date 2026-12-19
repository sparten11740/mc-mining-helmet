package dev.mininghelmet.platform.fabric;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.gametest.MiningHelmetTests;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.gametest.framework.GameTestHelper;
//? if <1.21.5 {
import net.minecraft.gametest.framework.GameTest;
//?} else
/*import net.fabricmc.fabric.api.gametest.v1.GameTest;*/

/** Runs the shared equipment checks on this loader. */
public final class MiningHelmetGameTests {
    //? if <1.21.5 {
    @GameTest(template = MiningHelmet.MOD_ID + ":" + MiningHelmetTests.SITE, timeoutTicks = MiningHelmetTests.MAX_TICKS)
    //?} else
    /*@GameTest(structure=MiningHelmet.MOD_ID + ":" + MiningHelmetTests.SITE, maxTicks = MiningHelmetTests.MAX_TICKS)*/
    public void all(GameTestHelper helper) {
        MiningHelmetTests.all(helper, FakePlayer::get);
    }
}
