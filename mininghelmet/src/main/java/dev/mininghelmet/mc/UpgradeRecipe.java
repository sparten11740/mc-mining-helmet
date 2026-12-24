package dev.mininghelmet.mc;

//? if <1.21.4 {
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
*///?}

/**
 * A shapeless recipe whose result keeps the plain helmet's enchantments, name, wear and other data. Later versions have
 * {@code crafting_transmute} for it.
 */
public final class UpgradeRecipe extends ShapelessRecipe {
    public static final String ID = "upgrade";
    public static final RecipeSerializer<UpgradeRecipe> SERIALIZER = new Serializer();

    private UpgradeRecipe(ShapelessRecipe plain) {
        //? if <1.21 {
        /*super(plain.getId(), plain.getGroup(), plain.category(), plain.getResultItem(RegistryAccess.EMPTY),
            plain.getIngredients());
        *///?} else
        super(plain.getGroup(), plain.category(), plain.getResultItem(null), plain.getIngredients());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    //? if >=1.21 {
    @Override
    public ItemStack assemble(CraftingInput grid, HolderLookup.Provider registries) {
        ItemStack result = super.assemble(grid, registries);
        grid.items().stream().filter(stack -> stack.getItem() instanceof ArmorItem).findFirst()
            .ifPresent(helmet -> result.applyComponents(helmet.getComponentsPatch()));
        return result;
    }

    /** Reads and writes the shapeless format. */
    private static final class Serializer implements RecipeSerializer<UpgradeRecipe> {
        private static final MapCodec<UpgradeRecipe> CODEC =
            RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(UpgradeRecipe::new, recipe -> recipe);
        private static final StreamCodec<RegistryFriendlyByteBuf, UpgradeRecipe> STREAM_CODEC =
            RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(UpgradeRecipe::new, recipe -> recipe);

        @Override
        public MapCodec<UpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, UpgradeRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
    //?} else {
    /*@Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        ItemStack result = super.assemble(grid, registries);
        grid.getItems().stream().filter(stack -> stack.getItem() instanceof ArmorItem && stack.hasTag()).findFirst()
            .ifPresent(helmet -> result.setTag(helmet.getTag().copy()));
        return result;
    }

    /^* Reads and writes the shapeless format. ^/
    private static final class Serializer implements RecipeSerializer<UpgradeRecipe> {
        @Override
        public UpgradeRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new UpgradeRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
        }

        @Override
        public UpgradeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new UpgradeRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buffer));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, UpgradeRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buffer, recipe);
        }
    }
    *///?}
}
//?}
