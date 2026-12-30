package com.nightydead.lordofmysteries.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import java.util.List;

/**
 * 魔药合成配方类
 * 先放齐辅助材料，再放主材料，两组内部均无序。
 * 支持 Codec 序列化/反序列化和网络流同步
 */
public class PotionRecipe implements Recipe<SingleRecipeInput> {

    /** 调制费用按成品序列判定，知识之书与服务端共用。 */
    public static final int INFUSION_FROM_SEQUENCE = 6;
    public static final int INFUSION_COST = 5;

    public static boolean requiresInfusion(int sequence) {
        return sequence >= 0 && sequence <= INFUSION_FROM_SEQUENCE;
    }

    /** 配方数据沿用已有字段名，兼容旧数据包。 */
    public static final MapCodec<PotionRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Ingredient.CODEC.listOf().fieldOf("auxiliary_ingredients").forGetter(r -> r.auxiliaryIngredients),
            Ingredient.CODEC.listOf().fieldOf("main_ingredients_order").forGetter(r -> r.mainIngredientsOrder),
            Codec.STRING.fieldOf("pathway").forGetter(r -> r.pathway),
            Codec.INT.fieldOf("sequence").forGetter(r -> r.sequence)
    ).apply(inst, PotionRecipe::new));

    /** 网络流同步编解码器：使用原版 Ingredient 的 StreamCodec 进行网络传输 */
    public static final StreamCodec<RegistryFriendlyByteBuf, PotionRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                buf.writeVarInt(recipe.auxiliaryIngredients.size());
                for (Ingredient ing : recipe.auxiliaryIngredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ing);
                buf.writeVarInt(recipe.mainIngredientsOrder.size());
                for (Ingredient ing : recipe.mainIngredientsOrder) Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ing);
                buf.writeUtf(recipe.pathway);
                buf.writeInt(recipe.sequence);
            },
            buf -> {
                int auxSize = buf.readVarInt();
                List<Ingredient> aux = new java.util.ArrayList<>(auxSize);
                for (int i = 0; i < auxSize; i++) aux.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
                int mainSize = buf.readVarInt();
                List<Ingredient> main = new java.util.ArrayList<>(mainSize);
                for (int i = 0; i < mainSize; i++) main.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
                return new PotionRecipe(aux, main, buf.readUtf(), buf.readInt());
            }
    );

    /** 配方序列化器实例，整合 Codec 和 StreamCodec */
    public static final RecipeSerializer<PotionRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override public MapCodec<PotionRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, PotionRecipe> streamCodec() { return STREAM_CODEC; }
    };

    /** 辅助材料列表（无序，可任意顺序投入） */
    private final List<Ingredient> auxiliaryIngredients;
    /** 主材料列表（辅材齐全后投入，组内无序） */
    private final List<Ingredient> mainIngredientsOrder;
    /** 配方对应的途径 ID */
    private final String pathway;
    /** 配方对应的序列号 */
    private final int sequence;

    /**
     * 构造魔药配方
     *
     * @param auxiliaryIngredients   辅助材料列表（无序）
     * @param mainIngredientsOrder   主材料列表
     * @param pathway                配方对应的途径 ID
     * @param sequence               配方对应的序列号
     */
    public PotionRecipe(List<Ingredient> auxiliaryIngredients, List<Ingredient> mainIngredientsOrder, String pathway, int sequence) {
        this.auxiliaryIngredients = auxiliaryIngredients;
        this.mainIngredientsOrder = mainIngredientsOrder;
        this.pathway = pathway;
        this.sequence = sequence;
    }

    /** 获取辅助材料列表 */
    public List<Ingredient> getAuxiliaryIngredients() { return auxiliaryIngredients; }
    /** 获取主材料列表 */
    public List<Ingredient> getMainIngredientsOrder() { return mainIngredientsOrder; }
    /** 获取配方对应的途径 ID */
    public String getPathway() { return pathway; }
    /** 获取配方对应的序列号 */
    public int getSequence() { return sequence; }

    /** 魔药配方不走原版合成台匹配逻辑（由炼药锅自行校验），恒返回 false */
    @Override public boolean matches(@NotNull SingleRecipeInput input, @NotNull Level level) { return false; }
    /** 原版合成台无产物（魔药由炼药锅产出），返回空物品栈 */
    @Override public @NotNull ItemStack assemble(@NotNull SingleRecipeInput input, @NotNull HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    /** 任意尺寸均可合成（占位实现） */
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    /** 原版合成台无展示产物，返回空物品栈 */
    @Override public @NotNull ItemStack getResultItem(@NotNull HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    /** 返回本配方的序列化器 */
    @Override public @NotNull RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    /** 返回本配方的类型（potion_brewing） */
    @Override public @NotNull RecipeType<?> getType() { return ModRecipes.POTION_BREWING_TYPE.get(); }
}
