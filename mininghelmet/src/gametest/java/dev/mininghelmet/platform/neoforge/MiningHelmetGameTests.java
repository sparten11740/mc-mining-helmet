package dev.mininghelmet.platform.neoforge;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.gametest.MiningHelmetTests;
import dev.mininghelmet.platform.forgelike.CuriosChecks;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
//? if <1.21.5 {
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?} else {
/*import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?}

/** Runs the shared equipment checks on this loader. */
//? if <1.21.5 {
@GameTestHolder(MiningHelmet.MOD_ID)
@PrefixGameTestTemplate(false)
//?} else
/*@EventBusSubscriber(modid = MiningHelmet.MOD_ID)*/
public final class MiningHelmetGameTests {
    private MiningHelmetGameTests() {
    }

    //? if <1.21.5 {
    @GameTest(template = MiningHelmetTests.SITE, timeoutTicks = MiningHelmetTests.MAX_TICKS)
    public static void all(GameTestHelper helper) {
        CuriosChecks.all(FakePlayerFactory.getMinecraft(helper.getLevel()));
        MiningHelmetTests.all(helper, FakePlayerFactory::getMinecraft);
    }
    //?} else {
    /*/^* The test's name, and its function's. ^/
    private static final ResourceLocation ALL_NAME = ResourceLocation.fromNamespaceAndPath(MiningHelmet.MOD_ID, "all");
    private static final ResourceKey<Consumer<GameTestHelper>> ALL =
        ResourceKey.create(Registries.TEST_FUNCTION, ALL_NAME);

    /^* Registers the test functions. ^/
    @SubscribeEvent
    static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, functions -> functions.register(ALL_NAME, MiningHelmetGameTests::all));
    }

    /^* Plays every test, with NeoForge's make-believe server players. ^/
    private static void all(GameTestHelper helper) {
        CuriosChecks.all(FakePlayerFactory.getMinecraft(helper.getLevel()));
        MiningHelmetTests.all(helper, FakePlayerFactory::getMinecraft);
    }

    /^* Registers a test for each function, in an environment that changes nothing, on the empty site. ^/
    @SubscribeEvent
    static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(
            ResourceLocation.fromNamespaceAndPath(MiningHelmet.MOD_ID, "plain"));
        var site = ResourceLocation.fromNamespaceAndPath(MiningHelmet.MOD_ID, MiningHelmetTests.SITE);
        event.registerTest(ALL_NAME, data -> new FunctionGameTestInstance(ALL, data),
            new TestData<>(environment, site, MiningHelmetTests.MAX_TICKS, 0, true));
    }
    *///?}
}
