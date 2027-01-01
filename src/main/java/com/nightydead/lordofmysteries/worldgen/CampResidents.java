package com.nightydead.lordofmysteries.worldgen;

import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = LordofMysteries.MODID)
public final class CampResidents {
    private static final String HOME = "lordofmysteries:camp_home";

    private CampResidents() {}

    public static boolean isResident(Villager villager) {
        return villager.getTags().contains(HOME);
    }

    static void place(WorldGenLevel level, BlockPos merchant, BlockPos herbalist) {
        place(level, merchant, VillagerProfession.CLERIC, "merchant");
        place(level, herbalist, VillagerProfession.FARMER, "herbalist");
    }

    private static void place(WorldGenLevel level, BlockPos pos, VillagerProfession job, String role) {
        Villager npc = EntityType.VILLAGER.create(level.getLevel());
        if (npc == null) return;
        npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        EventHooks.finalizeMobSpawn(npc, level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        npc.setVillagerData(npc.getVillagerData().setType(VillagerType.byBiome(level.getBiome(pos))).setProfession(job));
        npc.setVillagerXp(1);
        npc.setCustomName(Component.translatable("camp.lordofmysteries." + role));
        npc.setPersistenceRequired();
        npc.addTag(HOME);
        npc.getPersistentData().putLong(HOME, pos.asLong());
        level.addFreshEntity(npc);
    }

    /** 保留村民的交易与逃生行为，闲逛到营地外时沿路返回摊位。 */
    @SubscribeEvent
    public static void returnToCamp(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Villager npc) || npc.tickCount % 100 != 0
                || !(npc.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || !isResident(npc) || npc.isTrading() || npc.isPassenger() || !npc.isAlive()
                || npc.getBrain().hasMemoryValue(MemoryModuleType.NEAREST_HOSTILE)) return;
        BlockPos home = BlockPos.of(npc.getPersistentData().getLong(HOME));
        if (!npc.blockPosition().closerThan(home, 7) && level.getChunkSource().getChunkNow(home.getX() >> 4, home.getZ() >> 4) != null) {
            npc.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(home, 0.6F, 1));
        }
    }
}
