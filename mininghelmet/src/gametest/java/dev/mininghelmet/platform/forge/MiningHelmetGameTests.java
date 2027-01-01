package dev.mininghelmet.platform.forge;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.gametest.MiningHelmetTests;
import dev.mininghelmet.platform.forgelike.CuriosChecks;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Runs the shared equipment checks on this loader. */
@GameTestHolder(MiningHelmet.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MiningHelmetGameTests {
    private MiningHelmetGameTests() {
    }

    @GameTest(template = MiningHelmetTests.SITE, timeoutTicks = MiningHelmetTests.MAX_TICKS)
    public static void all(GameTestHelper helper) {
        CuriosChecks.all(FakePlayerFactory.getMinecraft(helper.getLevel()));
        MiningHelmetTests.all(helper, FakePlayerFactory::getMinecraft);
    }
}
