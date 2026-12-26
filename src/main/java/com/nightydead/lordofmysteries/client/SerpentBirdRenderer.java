package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.entity.SerpentBird;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class SerpentBirdRenderer extends MobRenderer<SerpentBird, SerpentBirdRenderer.BirdModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LordofMysteries.MODID, "textures/entity/serpent_bird.png");

    public SerpentBirdRenderer(EntityRendererProvider.Context context) {
        super(context, new BirdModel(), 0.42F);
    }

    @Override
    public ResourceLocation getTextureLocation(SerpentBird bird) {
        return TEXTURE;
    }

    static final class BirdModel extends HierarchicalModel<SerpentBird> {
        private final ModelPart root;
        private final ModelPart body;
        private final ModelPart head;
        private final ModelPart left;
        private final ModelPart right;
        private final ModelPart[] tail = new ModelPart[6];

        BirdModel() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition trunk = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-3, -3, -5, 6, 6, 10), PartPose.offset(0, 18, 0));
            trunk.addOrReplaceChild("head", CubeListBuilder.create()
                    .texOffs(0, 16).addBox(-2.5F, -3, -5, 5, 5, 6)
                    .texOffs(0, 58).addBox(-1.5F, -0.7F, -8, 3, 2, 3)
                    .texOffs(14, 58).addBox(-1, 0, -9, 2, 2, 1)
                    .texOffs(48, 16).addBox(-2.6F, -1.6F, -4.5F, 5.2F, 1.5F, 1.5F)
                    .texOffs(32, 16).addBox(-1, -4, -2, 2, 1, 6), PartPose.offset(0, -2.2F, -4));
            wing(trunk, "left", 1);
            wing(trunk, "right", -1);
            PartDefinition segment = trunk;
            for (int i = 0; i < tail.length; i++) {
                float width = 4 - i * 0.55F;
                segment = segment.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(i % 3 * 16, 49)
                        .addBox(-width / 2, -width / 2, -0.6F, width, width, 4.5F),
                        PartPose.offset(0, 0, i == 0 ? 4.5F : 3.6F));
            }
            root = LayerDefinition.create(mesh, 64, 64).bakeRoot();
            body = root.getChild("body");
            head = body.getChild("head");
            left = body.getChild("left");
            right = body.getChild("right");
            ModelPart part = body;
            for (int i = 0; i < tail.length; i++) tail[i] = part = part.getChild("tail");
        }

        private static void wing(PartDefinition body, String name, int side) {
            PartDefinition arm = body.addOrReplaceChild(name, CubeListBuilder.create()
                    .texOffs(0, 28).mirror(side < 0).addBox(side > 0 ? 0 : -9, -1, -3, 9, 2, 8),
                    PartPose.offset(side * 2.5F, -1.4F, -1));
            CubeListBuilder fingers = CubeListBuilder.create().mirror(side < 0);
            for (int i = 0; i < 4; i++) {
                int span = 11 - i * 2;
                fingers.texOffs(i % 2 * 28, 39 + i / 2 * 5)
                        .addBox(side > 0 ? 0 : -span, -0.6F, -3 + i * 2, span, 1, 2);
            }
            arm.addOrReplaceChild("tips", fingers, PartPose.offset(side * 8.5F, 0, 0));
        }

        @Override
        public ModelPart root() { return root; }

        @Override
        public void setupAnim(SerpentBird bird, float swing, float amount, float age, float yaw, float pitch) {
            float fold = bird.fold(age - bird.tickCount);
            float flap = Mth.sin(age * 0.58F);
            body.y = 18 + fold * 2.5F + (1 - fold) * flap * 0.7F;
            body.xRot = -0.08F - fold * 0.15F;
            head.xRot = 0.12F + Mth.sin(age * 0.1F) * 0.07F;
            head.yRot = fold * Mth.sin(age * 0.075F) * 0.6F;
            left.zRot = -(right.zRot = Mth.lerp(fold, 0.15F + flap * 0.75F, -0.39F));
            left.yRot = -(right.yRot = Mth.lerp(fold, 0.12F, 1.42F));
            left.getChild("tips").zRot = -(right.getChild("tips").zRot =
                    Mth.lerp(fold, Mth.sin(age * 0.58F - 0.8F) * 0.49F, 2.76F));
            for (int i = 0; i < tail.length; i++) {
                tail[i].yRot = Mth.lerp(fold, Mth.sin(age * 0.16F - i * 0.66F) * 0.22F, 0.91F);
                tail[i].xRot = i == 0 ? -0.13F : Mth.sin(age * 0.12F - i * 0.4F) * 0.07F * (1 - fold);
            }
        }
    }
}
