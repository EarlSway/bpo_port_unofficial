package net.bpo_remake.client.models;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;
import net.bpo_remake.BPO_Remake_Config;
import net.bpo_remake.entity.AdvancedFallingBlockEntity;

@OnlyIn(Dist.CLIENT)
public class AdvancedFallingBlockRenderer extends EntityRenderer<AdvancedFallingBlockEntity> {

    public AdvancedFallingBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public boolean shouldRender(AdvancedFallingBlockEntity livingEntityIn, Frustum camera, double camX,
            double camY, double camZ) {
        double d0 = this.entityRenderDispatcher.distanceToSqr(livingEntityIn);
        final int d = 64;
        if (d0 > d * d) {
            return false;
        }
        if (!livingEntityIn.shouldRender(camX, camY, camZ)) {
            return false;
        } else if (livingEntityIn.noCulling) {
            return true;
        } else {
            AABB axisalignedbb = livingEntityIn.getBoundingBox().inflate(0.5D);
            if (axisalignedbb.hasNaN() || axisalignedbb.getSize() == 0.0D) {
                axisalignedbb = new AABB(livingEntityIn.getX() - 2.0D, livingEntityIn.getY() - 2.0D,
                        livingEntityIn.getZ() - 2.0D, livingEntityIn.getX() + 2.0D,
                        livingEntityIn.getY() + 2.0D, livingEntityIn.getZ() + 2.0D);
            }

            return camera.isVisible(axisalignedbb);
        }
    }

    @Override
    public Vec3 getRenderOffset(AdvancedFallingBlockEntity entityIn, float partialTicks) {
        return super.getRenderOffset(entityIn, partialTicks);       
    }

    @Override
    public void render(AdvancedFallingBlockEntity entityIn, float entityYaw, float partialTicks,
                    PoseStack matrixStackIn, MultiBufferSource bufferIn, int packedLightIn) {

        BlockState blockstate = entityIn.getBlockState();
        
        // Always render unless explicitly set to INVISIBLE (removed the world state comparison)
        if (blockstate == null || blockstate.getRenderShape() == RenderShape.INVISIBLE) {
            return;
        }

        Level world = entityIn.level();

        // Push pose for this entity's custom transformations
        matrixStackIn.pushPose();

        // Handle slide animation offset
        if (entityIn.slideProgress >= 0 && entityIn.slidePos != null) {
            BlockPos pos = entityIn.slidePos;
            Direction dir = Direction.from2DDataValue(entityIn.slideDirectionV);

            Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double x = pos.getX() - cam.x + 0.5 - (entityIn.getX() - cam.x);
            double y = pos.getY() - cam.y + 0.0 - (entityIn.getY() - cam.y);
            double z = pos.getZ() - cam.z + 0.5 - (entityIn.getZ() - cam.z);

            double progress = (entityIn.slideProgress + partialTicks) / (BPO_Remake_Config.SLIDESTEPS + 1);
            double phase = progress * Math.PI / 2;

            double cos = Math.cos(phase);
            double sin = Math.sin(phase);

            x += dir.getStepX() * sin;
            y += cos - 1;
            z += dir.getStepZ() * sin;

            matrixStackIn.translate(x, y, z);
        }

        // Render Block Model
        if (blockstate.getRenderShape() == RenderShape.MODEL) {
            matrixStackIn.pushPose();
            matrixStackIn.translate(-0.5D, 0.0D, -0.5D);

            BlockPos blockpos = BlockPos.containing(entityIn.getX(), entityIn.getBoundingBox().maxY, entityIn.getZ());
            BlockRenderDispatcher blockrendererdispatcher = Minecraft.getInstance().getBlockRenderer();
            var model = blockrendererdispatcher.getBlockModel(blockstate);
            long seed = blockstate.getSeed(entityIn.slidePos != null ? entityIn.slidePos : blockpos);

            for (RenderType type : model.getRenderTypes(blockstate, RandomSource.create(seed), ModelData.EMPTY)) {
                blockrendererdispatcher.getModelRenderer().tesselateBlock(
                        world,
                        model,
                        blockstate,
                        blockpos,
                        matrixStackIn,
                        bufferIn.getBuffer(type),
                        false,
                        RandomSource.create(),
                        seed,
                        OverlayTexture.NO_OVERLAY,
                        ModelData.EMPTY,
                        type
                );
            }

            matrixStackIn.popPose();
        }

        // Render Block Entity / Tile Entity (if applicable)
        if (entityIn.tileEntityData != null) {
            matrixStackIn.pushPose();
            matrixStackIn.translate(-0.5D, 0.0D, -0.5D);

            BlockEntity te = entityIn.te;
            if (te != null) {
                te.setLevel(world);
                te.setBlockState(blockstate);

                BlockEntityRenderDispatcher berd = Minecraft.getInstance().getBlockEntityRenderDispatcher();
                berd.render(te, partialTicks, matrixStackIn, bufferIn);
            }

            matrixStackIn.popPose();
        }

        // Pop the outer entity transformation pose
        matrixStackIn.popPose();

        super.render(entityIn, entityYaw, partialTicks, matrixStackIn, bufferIn, packedLightIn);
    }


    @Override
    public ResourceLocation getTextureLocation(AdvancedFallingBlockEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}