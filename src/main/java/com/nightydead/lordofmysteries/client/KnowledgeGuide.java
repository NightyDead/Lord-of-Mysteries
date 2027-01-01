package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.client.gui.KnowledgeScreen;
import com.nightydead.lordofmysteries.data.Herb;
import com.nightydead.lordofmysteries.data.KnowledgeProgress;
import com.nightydead.lordofmysteries.data.SurveyJournal;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.network.KnowledgeHintSeenPacket;
import com.nightydead.lordofmysteries.pathway.AbilityProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Set;

/** 开书提示只在玩家可以操作时出现。草药记录来自当前存档中的玩家。 */
@EventBusSubscriber(modid = LordofMysteries.MODID, value = Dist.CLIENT)
public final class KnowledgeGuide {
    private static final String KEY = "screen.lordofmysteries.knowledge.hint.";
    private static final SystemToast.SystemToastId INTRO = new SystemToast.SystemToastId(8000L);
    private static final SystemToast.SystemToastId DISCOVERY = new SystemToast.SystemToastId(6000L);
    private static final int DELAY_TICKS = 60;
    private static KnowledgeProgress progress;
    private static boolean opened;
    private static boolean acknowledged;
    private static int readyTicks;

    public static void sync(KnowledgeProgress data) {
        boolean discovered = progress != null && data.cliffClue().ordinal() > progress.cliffClue().ordinal();
        progress = data;
        acknowledged |= data.hintShown();
        if (opened) acknowledge();
        if (discovered && !ClientDataCache.hasLearnedRecipe("demoness", 9)
                && !ClientDataCache.isAssassin() && !(Minecraft.getInstance().screen instanceof KnowledgeScreen)) {
            KnowledgeScreen.bookmarkJournal();
            var toasts = Minecraft.getInstance().getToasts();
            SystemToast.addOrUpdate(toasts, DISCOVERY,
                    Component.translatable(KEY + data.cliffClue().getSerializedName()), shortcut());
        }
    }

    public static KnowledgeProgress.CliffClue cliffClue() {
        return progress == null ? KnowledgeProgress.CliffClue.RUMOR : progress.cliffClue();
    }

    public static Set<Herb> herbs() {
        return progress == null ? Set.of() : progress.herbs();
    }

    public static SurveyJournal journal() {
        return progress == null ? SurveyJournal.EMPTY : progress.journal();
    }

    public static void bookOpened() {
        opened = true;
        SystemToast.forceHide(Minecraft.getInstance().getToasts(), INTRO);
        SystemToast.forceHide(Minecraft.getInstance().getToasts(), DISCOVERY);
        acknowledge();
    }

    private static void acknowledge() {
        if (progress == null || acknowledged || Minecraft.getInstance().getConnection() == null) return;
        acknowledged = true;
        PacketDistributor.sendToServer(new KnowledgeHintSeenPacket());
    }

    private static Component shortcut() {
        var key = ModKeyMappings.KNOWLEDGE_PANEL_KEY;
        return key.isUnbound() ? Component.translatable(KEY + "unbound")
                : Component.translatable(KEY + "open", key.getTranslatedKeyMessage());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (progress == null || acknowledged || opened || readyTicks >= DELAY_TICKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive() || mc.player.isSpectator() || mc.screen != null
                || mc.getOverlay() != null || mc.options.hideGui || !mc.isWindowActive()) return;
        if (++readyTicks < DELAY_TICKS) return;
        mc.getToasts().addToast(new SystemToast(INTRO, Component.translatable(KEY + "title"), shortcut()) {
            @Override
            public Visibility render(GuiGraphics graphics, ToastComponent toasts, long visibleTime) {
                // 排队期间退出世界，不能算玩家已经看到提示。
                if (visibleTime > 0) acknowledge();
                return super.render(graphics, toasts, visibleTime);
            }
        });
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (stack.is(ModItems.POTION_RECIPE.get()) || Herb.from(stack) != null) {
            event.getToolTip().add(shortcut().copy().withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SystemToast.forceHide(Minecraft.getInstance().getToasts(), DISCOVERY);
        progress = null;
        opened = false;
        acknowledged = false;
        readyTicks = 0;
        KnowledgeScreen.clearBookmarks();
        ClientDataCache.setLearnedRecipes(Set.of());
        ClientDataCache.setSelectedSkillId(null);
        ClientDataCache.setIdentity("none", 10, AbilityProfile.EMPTY);
    }
}
