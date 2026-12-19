package io.github.itsarcn.cozmetics.client.render.dynamic;

import io.github.itsarcn.cozmetics.cosmetic.AttachmentSlot;
import io.github.itsarcn.cozmetics.cosmetic.AttachmentTransform;
import io.github.itsarcn.cozmetics.cosmetic.Cosmetic;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticCategory;
import org.jspecify.annotations.Nullable;

//? if >=26.1 {
/*import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class DynamicCosmeticRenderer extends GeoObjectRenderer<DynamicCosmeticAnimatable, AvatarRenderState, GeoRenderState> {
	private final Cosmetic cosmetic;
	private final DynamicCosmeticAnimatable animatable;

	public DynamicCosmeticRenderer(Cosmetic cosmetic) {
		super(new DynamicCosmeticModel(cosmetic));
		this.cosmetic = cosmetic;
		this.animatable = new DynamicCosmeticAnimatable(cosmetic);
	}

	@Override
	public long getInstanceId(DynamicCosmeticAnimatable animatable, @Nullable AvatarRenderState relatedObject) {
		if (relatedObject instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState iso) {
			return (long) iso.id;
		}
		return relatedObject != null ? (long) relatedObject.id : 0L;
	}

	private static final DataTicket<Boolean> IS_ISOLATED = DataTicket.create("cozmetics_isolated", Boolean.class);

	@Override
	public void addRenderData(DynamicCosmeticAnimatable animatable, @Nullable AvatarRenderState relatedObject, GeoRenderState renderState, float partialTick) {
		boolean isThumbnail = (relatedObject instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState iso && iso.isThumbnail());
		double realTimeTick = isThumbnail ? 0.0 : (System.currentTimeMillis() % 100000000L) / 50.0;
		renderState.addGeckolibData(DataTickets.TICK, realTimeTick);
		renderState.addGeckolibData(IS_ISOLATED, relatedObject instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState);
	}

	@Override
	public @Nullable RenderType getRenderType(GeoRenderState renderState, Identifier texture) {
		return RenderTypes.entityCutout(texture);
	}

	@Override
	public void adjustRenderPose(RenderPassInfo<GeoRenderState> renderPassInfo) {
		AttachmentTransform transform = this.cosmetic.getTransform();
		var poseStack = renderPassInfo.poseStack();
		boolean isIsolated = Boolean.TRUE.equals(renderPassInfo.getGeckolibData(IS_ISOLATED));

		if (isIsolated) {
			var bounds = io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds.get(this.cosmetic);
			poseStack.translate(bounds.centerX(), 1.501F + bounds.centerY(), -bounds.centerZ());
		} else {
			poseStack.translate(0.0F, 1.5F, 0.0F);
		}

		if (transform.scale() != 1.0F) {
			poseStack.scale(transform.scale(), transform.scale(), transform.scale());
		}
		poseStack.scale(-1.0F, -1.0F, 1.0F);
	}

	public void renderCosmetic(
			PoseStack matrices,
			SubmitNodeCollector queue,
			@Nullable CameraRenderState camera,
			int light,
			AvatarRenderState playerState,
			PlayerModel playerModel
	) {
		int effectiveLight = this.cosmetic.getTransform().staticLighting() ? 0x00F000F0 : light;
		float rawOffsetY = this.cosmetic.getTransform().translateY();
		float customOffsetY = (Math.abs(rawOffsetY) > 0.0F && Math.abs(rawOffsetY) <= 1.5F) ? rawOffsetY * 16.0F : rawOffsetY;
		float rawOffsetZ = this.cosmetic.getTransform().translateZ();
		float customOffsetZ = (Math.abs(rawOffsetZ) > 0.0F && Math.abs(rawOffsetZ) <= 1.5F) ? rawOffsetZ * 16.0F : rawOffsetZ;
		boolean isFloating = this.cosmetic.getTransform().floating();
		float hoverBobY = isFloating ? (float) Math.sin(((System.currentTimeMillis() % 2800L) / 2800.0) * (Math.PI * 2.0)) * 0.65F : 0.0F;
		boolean isIsolated = playerState instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState;

		RenderPassInfo.BoneUpdater<GeoRenderState> boneUpdater = (passInfo, snapshots) -> {
			boolean isAuraOrPet = this.cosmetic.getAttachmentSlot() == AttachmentSlot.PET
					|| this.cosmetic.getCategory() == CosmeticCategory.PET
					|| this.cosmetic.getCategory() == CosmeticCategory.AURA;
			var bounds = io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds.get(this.cosmetic);
			float torsoClearanceZ = (!isIsolated && !isAuraOrPet
					&& this.cosmetic.getAttachmentSlot() == AttachmentSlot.BODY
					&& this.cosmetic.getCategory() != CosmeticCategory.WINGS
					&& bounds.spanZ() < 0.35F && Math.abs(bounds.centerZ()) < 0.14F)
					? (bounds.centerZ() >= 0.0F ? 2.5F : -2.5F) : 0.0F;

			snapshots.ifPresent("anchor_head", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					if (!isFloating) {
						s.setRotation(
								s.getRotX() - playerModel.head.xRot - s.getBone().baseRotX(),
								s.getRotY() - playerModel.head.yRot - s.getBone().baseRotY(),
								s.getRotZ() + playerModel.head.zRot - s.getBone().baseRotZ()
						);
					} else {
						s.setRotation(
								s.getRotX() - s.getBone().baseRotX(),
								s.getRotY() - playerModel.head.yRot - s.getBone().baseRotY(),
								s.getRotZ() - s.getBone().baseRotZ()
						);
					}
					s.setTranslation(
							s.getTranslateX() + playerModel.head.x,
							s.getTranslateY() - playerModel.head.y + customOffsetY + hoverBobY,
							s.getTranslateZ() + playerModel.head.z + customOffsetZ
					);
				}
			});

			snapshots.ifPresent("anchor_body", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else if (!isAuraOrPet && !isFloating) {
					s.setRotation(
							s.getRotX() - playerModel.body.xRot - s.getBone().baseRotX(),
							s.getRotY() - playerModel.body.yRot - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.body.zRot - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.body.x,
							s.getTranslateY() - playerModel.body.y + customOffsetY,
							s.getTranslateZ() + playerModel.body.z + torsoClearanceZ + customOffsetZ
					);
				} else {
					s.setTranslation(
							s.getTranslateX(),
							s.getTranslateY() - playerModel.body.y + customOffsetY + hoverBobY,
							s.getTranslateZ() + playerModel.body.z + customOffsetZ
					);
				}
			});

			snapshots.ifPresent("anchor_leftarm", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.leftArm.xRot - s.getBone().baseRotX(),
							s.getRotY() - playerModel.leftArm.yRot - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.leftArm.zRot - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.leftArm.x - 5.0F,
							s.getTranslateY() + playerModel.leftArm.y - 2.0F,
							s.getTranslateZ() + playerModel.leftArm.z
					);
				}
			});
			snapshots.ifPresent("anchor_rightarm", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.rightArm.xRot - s.getBone().baseRotX(),
							s.getRotY() - playerModel.rightArm.yRot - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.rightArm.zRot - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.rightArm.x + 5.0F,
							s.getTranslateY() + playerModel.rightArm.y - 2.0F,
							s.getTranslateZ() + playerModel.rightArm.z
					);
				}
			});
			snapshots.ifPresent("anchor_leftleg", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.leftLeg.xRot - s.getBone().baseRotX(),
							s.getRotY() - playerModel.leftLeg.yRot - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.leftLeg.zRot - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.leftLeg.x - 1.9F,
							s.getTranslateY() + playerModel.leftLeg.y - 12.0F,
							s.getTranslateZ() + playerModel.leftLeg.z
					);
				}
			});
			snapshots.ifPresent("anchor_rightleg", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.rightLeg.xRot - s.getBone().baseRotX(),
							s.getRotY() - playerModel.rightLeg.yRot - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.rightLeg.zRot - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.rightLeg.x + 1.9F,
							s.getTranslateY() + playerModel.rightLeg.y - 12.0F,
							s.getTranslateZ() + playerModel.rightLeg.z
					);
				}
			});

			boolean hasAnchorBones = snapshots.get("anchor_head").isPresent()
					|| snapshots.get("anchor_body").isPresent()
					|| snapshots.get("anchor_leftarm").isPresent()
					|| snapshots.get("anchor_rightarm").isPresent()
					|| snapshots.get("anchor_leftleg").isPresent()
					|| snapshots.get("anchor_rightleg").isPresent();

			if (!isIsolated && !hasAnchorBones) {
				var model = passInfo.model();
				float floorBoostY = bounds.centerY() < 0.85F ? 24.0F : 0.0F;
				for (var topBone : model.topLevelBones()) {
					String boneName = topBone.name();
					snapshots.ifPresent(boneName, s -> {
						AttachmentSlot slot = this.cosmetic.getAttachmentSlot();
						CosmeticCategory cat = this.cosmetic.getCategory();
						if (slot == AttachmentSlot.HEAD || cat == CosmeticCategory.HEADWEAR || cat == CosmeticCategory.FACE) {
							if (!isFloating) {
								s.setRotation(
										s.getRotX() - playerModel.head.xRot - s.getBone().baseRotX(),
										s.getRotY() - playerModel.head.yRot - s.getBone().baseRotY(),
										s.getRotZ() + playerModel.head.zRot - s.getBone().baseRotZ()
								);
							} else {
								s.setRotation(
										s.getRotX() - s.getBone().baseRotX(),
										s.getRotY() - playerModel.head.yRot - s.getBone().baseRotY(),
										s.getRotZ() - s.getBone().baseRotZ()
								);
							}
							s.setTranslation(
									s.getTranslateX() + playerModel.head.x,
									s.getTranslateY() - playerModel.head.y + floorBoostY + customOffsetY + hoverBobY,
									s.getTranslateZ() + playerModel.head.z + customOffsetZ
							);
						} else if (slot == AttachmentSlot.ARMS || cat == CosmeticCategory.FISTS) {
							boolean left = boneName.toLowerCase().contains("left");
							var arm = left ? playerModel.leftArm : playerModel.rightArm;
							s.setRotation(
									s.getRotX() - arm.xRot - s.getBone().baseRotX(),
									s.getRotY() - arm.yRot - s.getBone().baseRotY(),
									s.getRotZ() + arm.zRot - s.getBone().baseRotZ()
							);
							s.setTranslation(
									s.getTranslateX() + arm.x + (left ? -5.0F : 5.0F),
									s.getTranslateY() + arm.y - 2.0F + floorBoostY,
									s.getTranslateZ() + arm.z
							);
						} else if (slot == AttachmentSlot.LEGS || cat == CosmeticCategory.BOOTS) {
							boolean left = boneName.toLowerCase().contains("left");
							var leg = left ? playerModel.leftLeg : playerModel.rightLeg;
							s.setRotation(
									s.getRotX() - leg.xRot - s.getBone().baseRotX(),
									s.getRotY() - leg.yRot - s.getBone().baseRotY(),
									s.getRotZ() + leg.zRot - s.getBone().baseRotZ()
							);
							s.setTranslation(
									s.getTranslateX() + leg.x + (left ? -1.9F : 1.9F),
									s.getTranslateY() + leg.y - 12.0F,
									s.getTranslateZ() + leg.z
							);
						} else if (isAuraOrPet || isFloating) {
							s.setTranslation(
									s.getTranslateX(),
									s.getTranslateY() - playerModel.body.y + (cat == CosmeticCategory.PET ? floorBoostY : 0.0F) + customOffsetY + hoverBobY,
									s.getTranslateZ() + playerModel.body.z + customOffsetZ
							);
						} else {
							s.setRotation(
									s.getRotX() - playerModel.body.xRot - s.getBone().baseRotX(),
									s.getRotY() - playerModel.body.yRot - s.getBone().baseRotY(),
									s.getRotZ() + playerModel.body.zRot - s.getBone().baseRotZ()
							);
							s.setTranslation(
									s.getTranslateX() + playerModel.body.x,
									s.getTranslateY() - playerModel.body.y + floorBoostY + customOffsetY,
									s.getTranslateZ() + playerModel.body.z + torsoClearanceZ + customOffsetZ + (cat == CosmeticCategory.BACK || cat == CosmeticCategory.WINGS ? 2.5F : 0.0F)
							);
						}
					});
				}
			}
		};

		performRenderPass(this.animatable, playerState, matrices, queue, camera, effectiveLight, 0, boneUpdater);
	}
}*/
//?} else {
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

//? if >1.21.4 {
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import software.bernie.geckolib.renderer.base.GeoRenderState;
//?}

//? if =1.21.11 {
import software.bernie.geckolib.renderer.base.RenderPassInfo;
//?} else if <=1.21.10 && >=1.21.5 {
/*import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.base.RenderModelPositioner;*/
//?} else if <=1.21.4 {
/*import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;*/
//?}

/**
 * Reusable GeoObjectRenderer for rendering cosmetics attached to player entities.
 * Synchronizes model anchor bones with player limbs (head, body, arms, legs),
 * crouch/sneak translations, and custom attachment transforms.
 */
//? if <=1.21.4 {
/*public class DynamicCosmeticRenderer extends GeoObjectRenderer<DynamicCosmeticAnimatable> {
	private final Cosmetic cosmetic;
	private final DynamicCosmeticAnimatable animatable;

	public DynamicCosmeticRenderer(Cosmetic cosmetic) {
		super(new DynamicCosmeticModel(cosmetic));
		this.cosmetic = cosmetic;
		this.animatable = new DynamicCosmeticAnimatable(cosmetic);
	}

	@Override
	public void preRender(MatrixStack poseStack, DynamicCosmeticAnimatable animatable, BakedGeoModel model, @Nullable VertexConsumerProvider bufferSource, @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
		this.objectRenderTranslations = new org.joml.Matrix4f(poseStack.peek().getPositionMatrix());
		scaleModelForRender(this.scaleWidth, this.scaleHeight, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
	}

	public void renderCosmetic(
			MatrixStack matrices,
			VertexConsumerProvider vertexConsumers,
			@Nullable Object camera,
			int light,
			@Nullable AbstractClientPlayerEntity player,
			@Nullable PlayerEntityModel<?> playerModel
	) {
		int effectiveLight = this.cosmetic.getTransform().staticLighting() ? 0x00F000F0 : light;
		float rawOffsetY = this.cosmetic.getTransform().translateY();
		float customOffsetY = (Math.abs(rawOffsetY) > 0.0F && Math.abs(rawOffsetY) <= 1.5F) ? rawOffsetY * 16.0F : rawOffsetY;
		float rawOffsetZ = this.cosmetic.getTransform().translateZ();
		float customOffsetZ = (Math.abs(rawOffsetZ) > 0.0F && Math.abs(rawOffsetZ) <= 1.5F) ? rawOffsetZ * 16.0F : rawOffsetZ;
		boolean isFloating = this.cosmetic.getTransform().floating();
		float hoverBobY = isFloating ? (float) Math.sin(((System.currentTimeMillis() % 2800L) / 2800.0) * (Math.PI * 2.0)) * 0.65F : 0.0F;
		BakedGeoModel bakedModel = getGeoModel().getBakedModel(getGeoModel().getModelResource(this.animatable));

		if (bakedModel != null) {
			if (playerModel != null) {
				boolean isAuraOrPet = this.cosmetic.getAttachmentSlot() == AttachmentSlot.PET
						|| this.cosmetic.getCategory() == CosmeticCategory.PET
						|| this.cosmetic.getCategory() == CosmeticCategory.AURA;

				bakedModel.getBone("anchor_head").ifPresent(b -> {
					if (!isFloating) {
						b.setRotX(b.getRotX() - playerModel.head.pitch);
						b.setRotY(b.getRotY() - playerModel.head.yaw);
						b.setRotZ(b.getRotZ() + playerModel.head.roll);
					} else {
						b.setRotY(b.getRotY() - playerModel.head.yaw);
					}
					b.setPosX(b.getPosX() + playerModel.head.pivotX);
					b.setPosY(b.getPosY() - playerModel.head.pivotY + customOffsetY + hoverBobY);
					b.setPosZ(b.getPosZ() + playerModel.head.pivotZ + customOffsetZ);
				});
				bakedModel.getBone("anchor_body").ifPresent(b -> {
					if (!isAuraOrPet && !isFloating) {
						b.setRotX(b.getRotX() - playerModel.body.pitch);
						b.setRotY(b.getRotY() - playerModel.body.yaw);
						b.setRotZ(b.getRotZ() + playerModel.body.roll);
						b.setPosX(b.getPosX() + playerModel.body.pivotX);
						b.setPosY(b.getPosY() - playerModel.body.pivotY + customOffsetY);
						b.setPosZ(b.getPosZ() + playerModel.body.pivotZ + customOffsetZ);
					} else {
						b.setPosY(b.getPosY() - playerModel.body.pivotY + customOffsetY + hoverBobY);
						b.setPosZ(b.getPosZ() + playerModel.body.pivotZ + customOffsetZ);
					}
				});
				bakedModel.getBone("anchor_leftarm").ifPresent(b -> {
					b.setRotX(b.getRotX() - playerModel.leftArm.pitch);
					b.setRotY(b.getRotY() - playerModel.leftArm.yaw);
					b.setRotZ(b.getRotZ() + playerModel.leftArm.roll);
					b.setPosX(b.getPosX() + playerModel.leftArm.pivotX - 5.0F);
					b.setPosY(b.getPosY() + playerModel.leftArm.pivotY - 2.0F);
					b.setPosZ(b.getPosZ() + playerModel.leftArm.pivotZ);
				});
				bakedModel.getBone("anchor_rightarm").ifPresent(b -> {
					b.setRotX(b.getRotX() - playerModel.rightArm.pitch);
					b.setRotY(b.getRotY() - playerModel.rightArm.yaw);
					b.setRotZ(b.getRotZ() + playerModel.rightArm.roll);
					b.setPosX(b.getPosX() + playerModel.rightArm.pivotX + 5.0F);
					b.setPosY(b.getPosY() + playerModel.rightArm.pivotY - 2.0F);
					b.setPosZ(b.getPosZ() + playerModel.rightArm.pivotZ);
				});
				bakedModel.getBone("anchor_leftleg").ifPresent(b -> {
					b.setRotX(b.getRotX() - playerModel.leftLeg.pitch);
					b.setRotY(b.getRotY() - playerModel.leftLeg.yaw);
					b.setRotZ(b.getRotZ() + playerModel.leftLeg.roll);
					b.setPosX(b.getPosX() + playerModel.leftLeg.pivotX - 1.9F);
					b.setPosY(b.getPosY() + playerModel.leftLeg.pivotY - 12.0F);
					b.setPosZ(b.getPosZ() + playerModel.leftLeg.pivotZ);
				});
				bakedModel.getBone("anchor_rightleg").ifPresent(b -> {
					b.setRotX(b.getRotX() - playerModel.rightLeg.pitch);
					b.setRotY(b.getRotY() - playerModel.rightLeg.yaw);
					b.setRotZ(b.getRotZ() + playerModel.rightLeg.roll);
					b.setPosX(b.getPosX() + playerModel.rightLeg.pivotX + 1.9F);
					b.setPosY(b.getPosY() + playerModel.rightLeg.pivotY - 12.0F);
					b.setPosZ(b.getPosZ() + playerModel.rightLeg.pivotZ);
				});
			}
		}

		matrices.push();
		if (playerModel == null) {
			matrices.scale(-1.0F, -1.0F, 1.0F);
			if (this.cosmetic.getTransform().scale() != 1.0F) {
				float s = this.cosmetic.getTransform().scale();
				matrices.scale(s, s, s);
			}
			io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds bounds =
					io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds.get(this.cosmetic);
			matrices.translate(-bounds.centerX(), -bounds.centerY(), -bounds.centerZ());
		} else {
			matrices.translate(0.0F, 1.5F, 0.0F);
			if (this.cosmetic.getTransform().scale() != 1.0F) {
				float s = this.cosmetic.getTransform().scale();
				matrices.scale(s, s, s);
			}
			matrices.scale(-1.0F, -1.0F, 1.0F);
		}

		Identifier activeTex = getGeoModel().getTextureResource(this.animatable);
		RenderLayer renderType = RenderLayer.getEntityCutoutNoCull(activeTex != null ? activeTex : this.cosmetic.getTexturePath());
		render(matrices, this.animatable, vertexConsumers, renderType, null, effectiveLight, 0);
		matrices.pop();
	}
}
*///?} else {
public class DynamicCosmeticRenderer extends GeoObjectRenderer<DynamicCosmeticAnimatable, PlayerEntityRenderState, GeoRenderState> {
	private final Cosmetic cosmetic;
	private final DynamicCosmeticAnimatable animatable;

	public DynamicCosmeticRenderer(Cosmetic cosmetic) {
		super(new DynamicCosmeticModel(cosmetic));
		this.cosmetic = cosmetic;
		this.animatable = new DynamicCosmeticAnimatable(cosmetic);
	}

	@Override
	public long getInstanceId(DynamicCosmeticAnimatable animatable, @Nullable PlayerEntityRenderState relatedObject) {
		if (relatedObject instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState iso) {
			return (long) iso.id;
		}
		return relatedObject != null ? (long) relatedObject.id : 0L;
	}

	private static final software.bernie.geckolib.constant.dataticket.DataTicket<Boolean> IS_ISOLATED =
			software.bernie.geckolib.constant.dataticket.DataTicket.create("cozmetics_isolated", Boolean.class);

	@Override
	public void addRenderData(DynamicCosmeticAnimatable animatable, @Nullable PlayerEntityRenderState relatedObject, GeoRenderState renderState, float partialTick) {
		boolean isThumbnail = (relatedObject instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState iso && iso.isThumbnail());
		// Drive animation playback using continuous real-time for live previews and in-game, or freeze at 0 for static thumbnails
		double realTimeTick = isThumbnail ? 0.0 : (System.currentTimeMillis() % 100000000L) / 50.0;
		renderState.addGeckolibData(software.bernie.geckolib.constant.DataTickets.TICK, realTimeTick);

		boolean isIsolated = relatedObject instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState;
		renderState.addGeckolibData(IS_ISOLATED, isIsolated);
	}

	@Override
	public @Nullable RenderLayer getRenderType(GeoRenderState renderState, Identifier texture) {
		// Keep entityCutoutNoCull so near-zero alpha noise in transparent cutouts stays invisible
		// while flat quads (already normalized to single-face in GeckoLibDynamicBakeHelper) show cleanly from both sides.
		//? if >=1.21.11 {
		return RenderLayers.entityCutoutNoCull(texture);
		//?} else {
		/*return RenderLayer.getEntityCutoutNoCull(texture);*/
		//?}
	}

	//? if =1.21.11 {
	@Override
	public void adjustRenderPose(RenderPassInfo<GeoRenderState> renderPassInfo) {
		AttachmentTransform transform = this.cosmetic.getTransform();
		var poseStack = renderPassInfo.poseStack();
		boolean isIsolated = Boolean.TRUE.equals(renderPassInfo.getGeckolibData(IS_ISOLATED));

		if (isIsolated) {
			// Center the cosmetic at (0, 0, 0) dynamically using computed model bounds.
			// Formula cancels out LivingEntityRenderer's -1.501F offset and aligns geometric center to pivot.
			io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds bounds =
					io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds.get(this.cosmetic);
			float tx = bounds.centerX();
			float ty = 1.501F + bounds.centerY();
			float tz = -bounds.centerZ();

			poseStack.translate(tx, ty, tz);
		} else {
			// Feature rendering space: base of player model.
			// Translate to player origin (feet to neck = 1.5 blocks)
			poseStack.translate(0.0F, 1.5F, 0.0F);
		}

		// Apply scale if specified
		if (transform.scale() != 1.0F) {
			poseStack.scale(transform.scale(), transform.scale(), transform.scale());
		}

		// Invert Y and X to match Bedrock coordinates
		poseStack.scale(-1.0F, -1.0F, 1.0F);
	}
	//?} else if <=1.21.10 && >=1.21.5 {
	/*@Override
	public void adjustRenderPose(GeoRenderState renderState, MatrixStack poseStack, BakedGeoModel model, CameraRenderState cameraState) {
		AttachmentTransform transform = this.cosmetic.getTransform();
		boolean isIsolated = Boolean.TRUE.equals(renderState.getGeckolibData(IS_ISOLATED));

		if (isIsolated) {
			io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds bounds =
					io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds.get(this.cosmetic);
			float tx = bounds.centerX();
			float ty = 1.501F + bounds.centerY();
			float tz = -bounds.centerZ();

			poseStack.translate(tx, ty, tz);
		} else {
			poseStack.translate(0.0F, 1.5F, 0.0F);
		}

		if (transform.scale() != 1.0F) {
			poseStack.scale(transform.scale(), transform.scale(), transform.scale());
		}

		poseStack.scale(-1.0F, -1.0F, 1.0F);
	}*///?}

	public void renderCosmetic(
			MatrixStack matrices,
			OrderedRenderCommandQueue queue,
			@Nullable CameraRenderState camera,
			int light,
			PlayerEntityRenderState playerState,
			PlayerEntityModel playerModel
	) {
		int effectiveLight = this.cosmetic.getTransform().staticLighting() ? 0x00F000F0 : light;
		float rawOffsetY = this.cosmetic.getTransform().translateY();
		float customOffsetY = (Math.abs(rawOffsetY) > 0.0F && Math.abs(rawOffsetY) <= 1.5F) ? rawOffsetY * 16.0F : rawOffsetY;
		float rawOffsetZ = this.cosmetic.getTransform().translateZ();
		float customOffsetZ = (Math.abs(rawOffsetZ) > 0.0F && Math.abs(rawOffsetZ) <= 1.5F) ? rawOffsetZ * 16.0F : rawOffsetZ;
		boolean isFloating = this.cosmetic.getTransform().floating();
		float hoverBobY = isFloating ? (float) Math.sin(((System.currentTimeMillis() % 2800L) / 2800.0) * (Math.PI * 2.0)) * 0.65F : 0.0F;

		boolean isIsolated = playerState instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState;

		//? if =1.21.11 {
		RenderPassInfo.BoneUpdater<GeoRenderState> boneUpdater = (passInfo, snapshots) -> {
			boolean isAuraOrPet = this.cosmetic.getAttachmentSlot() == AttachmentSlot.PET
					|| this.cosmetic.getCategory() == CosmeticCategory.PET
					|| this.cosmetic.getCategory() == CosmeticCategory.AURA;
			var bounds = io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds.get(this.cosmetic);
			float torsoClearanceZ = (!isIsolated && !isAuraOrPet
					&& this.cosmetic.getAttachmentSlot() == AttachmentSlot.BODY
					&& this.cosmetic.getCategory() != CosmeticCategory.WINGS
					&& bounds.spanZ() < 0.35F && Math.abs(bounds.centerZ()) < 0.14F)
					? (bounds.centerZ() >= 0.0F ? 2.5F : -2.5F) : 0.0F;

			// 1. Head (crowns, halos, face masks, bandanas)
			snapshots.ifPresent("anchor_head", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					if (!isFloating) {
						s.setRotation(
								s.getRotX() - playerModel.head.pitch - s.getBone().baseRotX(),
								s.getRotY() - playerModel.head.yaw - s.getBone().baseRotY(),
								s.getRotZ() + playerModel.head.roll - s.getBone().baseRotZ()
						);
					} else {
						s.setRotation(
								s.getRotX() - s.getBone().baseRotX(),
								s.getRotY() - playerModel.head.yaw - s.getBone().baseRotY(),
								s.getRotZ() - s.getBone().baseRotZ()
						);
					}
					s.setTranslation(
							s.getTranslateX() + playerModel.head.originX,
							s.getTranslateY() - playerModel.head.originY + customOffsetY + hoverBobY,
							s.getTranslateZ() + playerModel.head.originZ + customOffsetZ
					);
				}
			});

			// 2. Torso (wings, scythe, aura, capes, back items)
			snapshots.ifPresent("anchor_body", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else if (!isAuraOrPet && !isFloating) {
					s.setRotation(
							s.getRotX() - playerModel.body.pitch - s.getBone().baseRotX(),
							s.getRotY() - playerModel.body.yaw - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.body.roll - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.body.originX,
							s.getTranslateY() - playerModel.body.originY + customOffsetY,
							s.getTranslateZ() + playerModel.body.originZ + torsoClearanceZ + customOffsetZ
					);
				} else {
					// Auras, pets, and floating items hover upright cleanly without body pitch tilt
					s.setTranslation(
							s.getTranslateX(),
							s.getTranslateY() - playerModel.body.originY + customOffsetY + hoverBobY,
							s.getTranslateZ() + playerModel.body.originZ + customOffsetZ
					);
				}
			});

			// 3. Arms (fists, gauntlets) - synchronized with arm swings and sneaking
			snapshots.ifPresent("anchor_leftarm", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.leftArm.pitch - s.getBone().baseRotX(),
							s.getRotY() - playerModel.leftArm.yaw - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.leftArm.roll - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.leftArm.originX - 5.0F,
							s.getTranslateY() + playerModel.leftArm.originY - 2.0F,
							s.getTranslateZ() + playerModel.leftArm.originZ
					);
				}
			});
			snapshots.ifPresent("anchor_rightarm", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.rightArm.pitch - s.getBone().baseRotX(),
							s.getRotY() - playerModel.rightArm.yaw - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.rightArm.roll - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.rightArm.originX + 5.0F,
							s.getTranslateY() + playerModel.rightArm.originY - 2.0F,
							s.getTranslateZ() + playerModel.rightArm.originZ
					);
				}
			});

			// 4. Legs (boots) - synchronized with walking swing and crouching
			snapshots.ifPresent("anchor_leftleg", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.leftLeg.pitch - s.getBone().baseRotX(),
							s.getRotY() - playerModel.leftLeg.yaw - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.leftLeg.roll - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.leftLeg.originX - 1.9F,
							s.getTranslateY() + playerModel.leftLeg.originY - 12.0F,
							s.getTranslateZ() + playerModel.leftLeg.originZ
					);
				}
			});
			snapshots.ifPresent("anchor_rightleg", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.rightLeg.pitch - s.getBone().baseRotX(),
							s.getRotY() - playerModel.rightLeg.yaw - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.rightLeg.roll - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.rightLeg.originX + 1.9F,
							s.getTranslateY() + playerModel.rightLeg.originY - 12.0F,
							s.getTranslateZ() + playerModel.rightLeg.originZ
					);
				}
			});

			// 5. Fallback for models without explicit anchor_* bones (note: -floorBoostY moves UP in pixel space)
			boolean hasAnchorBones = snapshots.get("anchor_head").isPresent()
					|| snapshots.get("anchor_body").isPresent()
					|| snapshots.get("anchor_leftarm").isPresent()
					|| snapshots.get("anchor_rightarm").isPresent()
					|| snapshots.get("anchor_leftleg").isPresent()
					|| snapshots.get("anchor_rightleg").isPresent();

			if (!isIsolated && !hasAnchorBones) {
				var model = passInfo.model();
				float floorBoostY = bounds.centerY() < 0.85F ? 24.0F : 0.0F;
				for (var topBone : model.topLevelBones()) {
					String boneName = topBone.name();
					snapshots.ifPresent(boneName, s -> {
						AttachmentSlot slot = this.cosmetic.getAttachmentSlot();
						CosmeticCategory cat = this.cosmetic.getCategory();
						if (slot == AttachmentSlot.HEAD || cat == CosmeticCategory.HEADWEAR || cat == CosmeticCategory.FACE) {
							if (!isFloating) {
								s.setRotation(
										s.getRotX() - playerModel.head.pitch - s.getBone().baseRotX(),
										s.getRotY() - playerModel.head.yaw - s.getBone().baseRotY(),
										s.getRotZ() + playerModel.head.roll - s.getBone().baseRotZ()
								);
							} else {
								s.setRotation(
										s.getRotX() - s.getBone().baseRotX(),
										s.getRotY() - playerModel.head.yaw - s.getBone().baseRotY(),
										s.getRotZ() - s.getBone().baseRotZ()
								);
							}
							s.setTranslation(
									s.getTranslateX() + playerModel.head.originX,
									s.getTranslateY() - playerModel.head.originY + floorBoostY + customOffsetY + hoverBobY,
									s.getTranslateZ() + playerModel.head.originZ + customOffsetZ
							);
						} else if (slot == AttachmentSlot.ARMS || cat == CosmeticCategory.FISTS) {
							boolean left = boneName.toLowerCase().contains("left");
							var arm = left ? playerModel.leftArm : playerModel.rightArm;
							s.setRotation(
									s.getRotX() - arm.pitch - s.getBone().baseRotX(),
									s.getRotY() - arm.yaw - s.getBone().baseRotY(),
									s.getRotZ() + arm.roll - s.getBone().baseRotZ()
							);
							s.setTranslation(
									s.getTranslateX() + arm.originX + (left ? -5.0F : 5.0F),
									s.getTranslateY() + arm.originY - 2.0F + floorBoostY,
									s.getTranslateZ() + arm.originZ
							);
						} else if (slot == AttachmentSlot.LEGS || cat == CosmeticCategory.BOOTS) {
							boolean left = boneName.toLowerCase().contains("left");
							var leg = left ? playerModel.leftLeg : playerModel.rightLeg;
							s.setRotation(
									s.getRotX() - leg.pitch - s.getBone().baseRotX(),
									s.getRotY() - leg.yaw - s.getBone().baseRotY(),
									s.getRotZ() + leg.roll - s.getBone().baseRotZ()
							);
							s.setTranslation(
									s.getTranslateX() + leg.originX + (left ? -1.9F : 1.9F),
									s.getTranslateY() + leg.originY - 12.0F,
									s.getTranslateZ() + leg.originZ
							);
						} else if (isAuraOrPet || isFloating) {
							s.setTranslation(
									s.getTranslateX(),
									s.getTranslateY() - playerModel.body.originY + (cat == CosmeticCategory.PET ? floorBoostY : 0.0F) + customOffsetY + hoverBobY,
									s.getTranslateZ() + playerModel.body.originZ + customOffsetZ
							);
						} else {
							s.setRotation(
									s.getRotX() - playerModel.body.pitch - s.getBone().baseRotX(),
									s.getRotY() - playerModel.body.yaw - s.getBone().baseRotY(),
									s.getRotZ() + playerModel.body.roll - s.getBone().baseRotZ()
							);
							s.setTranslation(
									s.getTranslateX() + playerModel.body.originX,
									s.getTranslateY() - playerModel.body.originY + floorBoostY + customOffsetY,
									s.getTranslateZ() + playerModel.body.originZ + torsoClearanceZ + customOffsetZ + (cat == CosmeticCategory.BACK || cat == CosmeticCategory.WINGS ? 2.5F : 0.0F)
							);
						}
					});
				}
			}
		};

		performRenderPass(this.animatable, playerState, matrices, queue, camera, effectiveLight, 0, boneUpdater);
		//?} else if <=1.21.10 && >=1.21.5 {
		/*RenderModelPositioner<GeoRenderState> positioner = RenderModelPositioner.add(null, (renderState, bakedModel) -> {
			boolean isAuraOrPet = this.cosmetic.getAttachmentSlot() == AttachmentSlot.PET
					|| this.cosmetic.getCategory() == CosmeticCategory.PET
					|| this.cosmetic.getCategory() == CosmeticCategory.AURA;

			bakedModel.getBone("anchor_head").ifPresent(b -> {
				if (!isIsolated) {
					if (!isFloating) {
						b.setRotX(b.getRotX() - playerModel.head.pitch);
						b.setRotY(b.getRotY() - playerModel.head.yaw);
						b.setRotZ(b.getRotZ() + playerModel.head.roll);
					} else {
						b.setRotY(b.getRotY() - playerModel.head.yaw);
					}
					b.setPosX(b.getPosX() + playerModel.head.originX);
					b.setPosY(b.getPosY() - playerModel.head.originY + customOffsetY + hoverBobY);
					b.setPosZ(b.getPosZ() + playerModel.head.originZ + customOffsetZ);
				}
			});
			bakedModel.getBone("anchor_body").ifPresent(b -> {
				if (!isIsolated) {
					if (!isAuraOrPet && !isFloating) {
						b.setRotX(b.getRotX() - playerModel.body.pitch);
						b.setRotY(b.getRotY() - playerModel.body.yaw);
						b.setRotZ(b.getRotZ() + playerModel.body.roll);
						b.setPosX(b.getPosX() + playerModel.body.originX);
						b.setPosY(b.getPosY() - playerModel.body.originY + customOffsetY);
						b.setPosZ(b.getPosZ() + playerModel.body.originZ + customOffsetZ);
					} else {
						b.setPosY(b.getPosY() - playerModel.body.originY + customOffsetY + hoverBobY);
						b.setPosZ(b.getPosZ() + playerModel.body.originZ + customOffsetZ);
					}
				}
			});
			bakedModel.getBone("anchor_leftarm").ifPresent(b -> {
				if (!isIsolated) {
					b.setRotX(b.getRotX() - playerModel.leftArm.pitch);
					b.setRotY(b.getRotY() - playerModel.leftArm.yaw);
					b.setRotZ(b.getRotZ() + playerModel.leftArm.roll);
					b.setPosX(b.getPosX() + playerModel.leftArm.originX - 5.0F);
					b.setPosY(b.getPosY() + playerModel.leftArm.originY - 2.0F);
					b.setPosZ(b.getPosZ() + playerModel.leftArm.originZ);
				}
			});
			bakedModel.getBone("anchor_rightarm").ifPresent(b -> {
				if (!isIsolated) {
					b.setRotX(b.getRotX() - playerModel.rightArm.pitch);
					b.setRotY(b.getRotY() - playerModel.rightArm.yaw);
					b.setRotZ(b.getRotZ() + playerModel.rightArm.roll);
					b.setPosX(b.getPosX() + playerModel.rightArm.originX + 5.0F);
					b.setPosY(b.getPosY() + playerModel.rightArm.originY - 2.0F);
					b.setPosZ(b.getPosZ() + playerModel.rightArm.originZ);
				}
			});
			bakedModel.getBone("anchor_leftleg").ifPresent(b -> {
				if (!isIsolated) {
					b.setRotX(b.getRotX() - playerModel.leftLeg.pitch);
					b.setRotY(b.getRotY() - playerModel.leftLeg.yaw);
					b.setRotZ(b.getRotZ() + playerModel.leftLeg.roll);
					b.setPosX(b.getPosX() + playerModel.leftLeg.originX - 1.9F);
					b.setPosY(b.getPosY() + playerModel.leftLeg.originY - 12.0F);
					b.setPosZ(b.getPosZ() + playerModel.leftLeg.originZ);
				}
			});
			bakedModel.getBone("anchor_rightleg").ifPresent(b -> {
				if (!isIsolated) {
					b.setRotX(b.getRotX() - playerModel.rightLeg.pitch);
					b.setRotY(b.getRotY() - playerModel.rightLeg.yaw);
					b.setRotZ(b.getRotZ() + playerModel.rightLeg.roll);
					b.setPosX(b.getPosX() + playerModel.rightLeg.originX + 1.9F);
					b.setPosY(b.getPosY() + playerModel.rightLeg.originY - 12.0F);
					b.setPosZ(b.getPosZ() + playerModel.rightLeg.originZ);
				}
			});
		});
		submit(matrices, this.animatable, playerState, queue, camera, effectiveLight, 0, positioner);
		*///?}
	}
}
//?}
//?}
