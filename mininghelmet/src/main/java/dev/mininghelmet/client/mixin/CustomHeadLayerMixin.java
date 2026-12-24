package dev.mininghelmet.client.mixin;

//? if <1.21.4 {
import dev.mininghelmet.mc.HelmetItem;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Draws a helmet's own model on the head. The game skips armor there, as it draws that elsewhere. */
@Mixin(CustomHeadLayer.class)
abstract class CustomHeadLayerMixin {
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;"
        + "Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

    /** The layer only tells the kind of item by this. It draws the stack, which stays the helmet. */
    @ModifyVariable(method = RENDER, at = @At("STORE"), ordinal = 0)
    private Item mininghelmet$drawHelmet(Item item) {
        return item instanceof HelmetItem ? Items.AIR : item;
    }
}
//?}
