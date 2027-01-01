package com.nightydead.lordofmysteries.survey;

import com.nightydead.lordofmysteries.data.Herb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;

/** 标记勘测当时的地点，不跟踪生物，也不赋予灵性引导。 */
public record SurveyMap(String kind, BlockPos entrance, BlockPos target) {
    public static final String KEY = "survey.lordofmysteries.";
    private static final String TAG = "lom_survey";

    @Nullable
    public static Herb herb(String id) {
        for (Herb herb : Herb.values()) if (herb.id().equals(id)) return herb;
        return null;
    }

    public static boolean validKind(String kind) {
        return "geothermal".equals(kind) || "geode".equals(kind) || herb(kind) != null;
    }

    public Component title() {
        Herb plant = herb(kind);
        return plant == null ? Component.translatable(KEY + kind)
                : Component.translatable(KEY + "herb", plant.plant().getDescription());
    }

    public ItemStack create(ServerLevel level) {
        var map = MapItem.create(level, entrance.getX(), entrance.getZ(), (byte) 1, true, true);
        // 原版按 256 格网格吸附地图中心，边缘两格的非玩家标记会被裁掉。
        var data = MapItem.getSavedData(map, level);
        if (data != null && (Math.abs(data.centerX - entrance.getX()) > 126
                || Math.abs(data.centerZ - entrance.getZ()) > 126)) {
            var saved = data.save(new CompoundTag(), level.registryAccess());
            saved.putInt("xCenter", entrance.getX());
            saved.putInt("zCenter", entrance.getZ());
            var centered = MapItemSavedData.load(saved, level.registryAccess());
            centered.setDirty();
            level.setMapData(map.get(DataComponents.MAP_ID), centered);
        }
        MapItemSavedData.addTargetDecoration(map, entrance, "lom_survey", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, title());
        var lines = new ArrayList<Component>();
        lines.add(Component.translatable(KEY + "mark", entrance.toShortString()));
        if (!entrance.equals(target)) lines.add(Component.translatable(KEY + "target", target.toShortString()));
        lines.add(Component.translatable(KEY + (herb(kind) == null ? kind : "herb") + ".note"));
        map.set(DataComponents.LORE, new ItemLore(lines));
        var tag = new CompoundTag();
        tag.putString("kind", kind);
        tag.putLong("entrance", entrance.asLong());
        tag.putLong("target", target.asLong());
        CustomData.update(DataComponents.CUSTOM_DATA, map, custom -> custom.put(TAG, tag));
        return map;
    }

    @Nullable
    public static SurveyMap read(ItemStack stack) {
        if (!stack.is(Items.FILLED_MAP)) return null;
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        var tag = data.copyTag().getCompound(TAG);
        String kind = tag.getString("kind");
        if (!validKind(kind) || !tag.contains("entrance", 4) || !tag.contains("target", 4)) return null;
        return new SurveyMap(kind, BlockPos.of(tag.getLong("entrance")), BlockPos.of(tag.getLong("target")));
    }
}
