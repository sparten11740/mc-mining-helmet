package dev.mininghelmet.client.mixin;

//? if <1.21.4 {
import dev.mininghelmet.mc.HelmetItem;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Keeps the plain armor shape and its glint off a helmet, which {@link CustomHeadLayerMixin} draws. */
@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {
    // NeoForge adds an overload with six more numbers, which does the drawing.
    private static final String RENDER = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;"
        + "Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;"
        + "Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;"
        //? if neoforge {
        + "FFFFFF)V";
        //?} else
        /*+ ")V";*/

    @ModifyVariable(method = RENDER, at = @At("STORE"), ordinal = 0)
    private ItemStack mininghelmet$skipHelmet(ItemStack stack) {
        return stack.getItem() instanceof HelmetItem ? ItemStack.EMPTY : stack;
    }
}
//?}
