package com.nightydead.lordofmysteries.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.skills.ModSkills;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** 轮盘与 HUD 共用技能贴图，未指定贴图的技能沿用物品模型。 */
public final class SkillIcons {
    private static final ResourceLocation LIGHTNESS = ResourceLocation.fromNamespaceAndPath(
            LordofMysteries.MODID, "textures/gui/assassin/lightness.png");
    private static final ResourceLocation MIGHTY_BLOW = ResourceLocation.fromNamespaceAndPath(
            LordofMysteries.MODID, "textures/gui/assassin/mighty_blow.png");

    public static void render(GuiGraphics graphics, ModSkills.SkillEntry skill, int x, int y) {
        ResourceLocation texture = switch (skill.id()) {
            case ModSkills.ID_LIGHTNESS -> LIGHTNESS;
            case ModSkills.ID_MIGHTY_BLOW -> MIGHTY_BLOW;
            default -> null;
        };
        if (texture == null) {
            graphics.renderFakeItem(skill.icon().get(), x, y);
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(texture, x, y, 0, 0, 16, 16, 16, 16);
        RenderSystem.disableBlend();
    }
}
