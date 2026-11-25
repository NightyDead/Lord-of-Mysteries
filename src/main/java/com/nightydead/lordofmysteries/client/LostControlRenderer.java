package com.nightydead.lordofmysteries.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.entity.LostControlEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * 失控者实体渲染器
 * 使用玩家模型（支持宽/细两种臂型）渲染被污染侵蚀的失控者，
 * 并根据其来源玩家的皮肤档案取用对应皮肤与纹理。
 */
public class LostControlRenderer extends MobRenderer<LostControlEntity, PlayerModel<LostControlEntity>> {
    /** 宽臂（经典）玩家模型 */
    private final PlayerModel<LostControlEntity> wideModel;
    /** 细臂（Alex）玩家模型 */
    private final PlayerModel<LostControlEntity> slimModel;

    /**
     * @param context 渲染器上下文，用于烘焙玩家模型层
     */
    public LostControlRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wideModel = this.model;
        this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(new CorruptionLayer());
    }

    /**
     * 渲染前根据皮肤臂型切换宽/细玩家模型
     */
    @Override
    public void render(LostControlEntity entity, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        this.model = getSkin(entity).model() == PlayerSkin.Model.SLIM ? this.slimModel : this.wideModel;
        super.render(entity, yaw, partialTick, poses, buffers, light);
    }

    /**
     * 返回失控者当前使用的皮肤纹理
     */
    @Override
    public ResourceLocation getTextureLocation(LostControlEntity entity) {
        return getSkin(entity).texture();
    }

    /**
     * 解析失控者的皮肤外观
     * 优先使用其来源玩家的皮肤档案；若无法获取，则回退为根据 UUID 生成的默认皮肤。
     *
     * @param entity 失控者实体
     * @return 对应皮肤信息
     */
    private static PlayerSkin getSkin(LostControlEntity entity) {
        return entity.getSourceProfile()
                .map(Minecraft.getInstance().getSkinManager()::getInsecureSkin)
                .orElseGet(() -> DefaultPlayerSkin.get(entity.getUUID()));
    }

    /**
     * 污染纹理渲染层
     * 在玩家皮肤外层叠加半透明的污染纹路纹理，表现失控者的侵蚀外观。
     */
    private class CorruptionLayer extends RenderLayer<LostControlEntity, PlayerModel<LostControlEntity>> {
        /** 污染纹路纹理位置 */
        private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
                LordofMysteries.MODID, "textures/entity/lost_control_corruption.png");

        /** 宽臂形状的污染覆盖模型 */
        private final PlayerModel<LostControlEntity> wideOverlay = createOverlay(false);
        /** 细臂形状的污染覆盖模型 */
        private final PlayerModel<LostControlEntity> slimOverlay = createOverlay(true);

        private CorruptionLayer() {
            super(LostControlRenderer.this);
        }

        /**
         * 构建带轻微外扩（0.05 模型单位）的污染覆盖模型，使其贴合在皮肤外层
         *
         * @param slim 是否为细臂形状
         * @return 烘焙好的覆盖模型
         */
        private static PlayerModel<LostControlEntity> createOverlay(boolean slim) {
            // 把污染纹路绘制在玩家皮肤的外层服饰之上，避免重叠闪烁。
            var mesh = PlayerModel.createMesh(new CubeDeformation(0.05F), slim);
            return new PlayerModel<>(LayerDefinition.create(mesh, 64, 64).bakeRoot(), slim);
        }

        /**
         * 渲染污染覆盖层
         * 将主模型姿态同步到覆盖模型后，以半透明方式绘制污染纹理；实体隐身时跳过渲染。
         */
        @Override
        public void render(PoseStack poses, MultiBufferSource buffers, int light, LostControlEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }

            PlayerModel<LostControlEntity> parent = this.getParentModel();
            PlayerModel<LostControlEntity> overlay = parent == slimModel ? this.slimOverlay : this.wideOverlay;
            parent.copyPropertiesTo(overlay);
            overlay.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
            overlay.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            overlay.renderToBuffer(poses, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), light,
                    getOverlayCoords(entity, 0.0F));
        }
    }
}
