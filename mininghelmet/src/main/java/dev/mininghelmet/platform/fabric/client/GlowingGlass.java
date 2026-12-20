package dev.mininghelmet.platform.fabric.client;

//? if <1.21.4 {
import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.HelmetItem;
import dev.mininghelmet.mc.Lamp;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * Colors the lamp's glass and makes it glow on Fabric before 1.21.4. Later versions read both from the
 * model, and Forge and NeoForge read the glow from it. The glass is the model's only tinted part.
 */
final class GlowingGlass {
    private GlowingGlass() {
    }

    static void register() {
        ColorProviderRegistry.ITEM.register(Lamp::tint, MiningHelmet.item());
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register(GlowingGlass::glowing));
    }

    private static BakedModel glowing(BakedModel model, ModelModifier.AfterBake.Context context) {
        Renderer renderer = RendererAccess.INSTANCE.getRenderer();
        //? if >=1.21 {
        ResourceLocation id = context.topLevelId() == null ? null : context.topLevelId().id();
        //?} else
        /*ResourceLocation id = context.id();*/
        if (renderer == null || model == null || id == null || !id.getNamespace().equals(MiningHelmet.MOD_ID)
            || !id.getPath().equals(HelmetItem.id().getPath())) {
            return model;
        }
        return new Glowing(model, renderer.materialFinder().emissive(true).find());
    }

    /** The lit model, with the glass in a glowing material. Its dark model comes through the overrides unwrapped. */
    private static final class Glowing extends ForwardingBakedModel {
        private final RenderMaterial material;

        Glowing(BakedModel model, RenderMaterial material) {
            this.wrapped = model;
            this.material = material;
        }

        @Override
        public boolean isVanillaAdapter() {
            return false;
        }

        @Override
        public void emitItemQuads(ItemStack stack, Supplier<RandomSource> random, RenderContext context) {
            context.pushTransform(this::glow);
            super.emitItemQuads(stack, random, context);
            context.popTransform();
        }

        private boolean glow(MutableQuadView quad) {
            if (quad.colorIndex() >= 0) {
                quad.material(material);
                // Items are shaded by the way they face, so face up to the light.
                for (int vertex = 0; vertex < 4; vertex++) {
                    quad.normal(vertex, 0, 1, 0);
                }
            }
            return true;
        }
    }
}
//?}
