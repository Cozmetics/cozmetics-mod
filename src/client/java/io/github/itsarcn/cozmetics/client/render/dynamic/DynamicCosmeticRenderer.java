package io.github.itsarcn.cozmetics.client.render.dynamic;

import io.github.itsarcn.cozmetics.cosmetic.AttachmentSlot;
import io.github.itsarcn.cozmetics.cosmetic.AttachmentTransform;
import io.github.itsarcn.cozmetics.cosmetic.Cosmetic;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticCategory;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.jspecify.annotations.Nullable;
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
		float customOffsetY = this.cosmetic.getTransform().translateY();
		BakedGeoModel bakedModel = getGeoModel().getBakedModel(getGeoModel().getModelResource(this.animatable));

		if (bakedModel != null) {
			if (playerModel != null) {
				bakedModel.getBone("anchor_head").ifPresent(b -> {
					b.setRotX(-playerModel.head.pitch);
					b.setRotY(-playerModel.head.yaw);
					b.setRotZ(playerModel.head.roll);
					b.setPosX(playerModel.head.pivotX);
					b.setPosY(playerModel.head.pivotY - customOffsetY);
					b.setPosZ(playerModel.head.pivotZ);
				});
				bakedModel.getBone("anchor_body").ifPresent(b -> {
					if (this.cosmetic.getAttachmentSlot() != AttachmentSlot.PET && this.cosmetic.getCategory() != CosmeticCategory.PET) {
						b.setRotX(-playerModel.body.pitch);
						b.setRotY(-playerModel.body.yaw);
						b.setRotZ(playerModel.body.roll);
						b.setPosX(playerModel.body.pivotX);
						b.setPosY(playerModel.body.pivotY - customOffsetY);
						b.setPosZ(playerModel.body.pivotZ);
					} else if (playerModel.body.pivotY != 0.0F || playerModel.body.pivotZ != 0.0F) {
						b.setPosX(0);
						b.setPosY(playerModel.body.pivotY - customOffsetY);
						b.setPosZ(playerModel.body.pivotZ);
					}
				});
				bakedModel.getBone("anchor_leftarm").ifPresent(b -> {
					b.setRotX(-playerModel.leftArm.pitch);
					b.setRotY(-playerModel.leftArm.yaw);
					b.setRotZ(playerModel.leftArm.roll);
					b.setPosX(playerModel.leftArm.pivotX - 5.0F);
					b.setPosY(playerModel.leftArm.pivotY - 2.0F);
					b.setPosZ(playerModel.leftArm.pivotZ);
				});
				bakedModel.getBone("anchor_rightarm").ifPresent(b -> {
					b.setRotX(-playerModel.rightArm.pitch);
					b.setRotY(-playerModel.rightArm.yaw);
					b.setRotZ(playerModel.rightArm.roll);
					b.setPosX(playerModel.rightArm.pivotX + 5.0F);
					b.setPosY(playerModel.rightArm.pivotY - 2.0F);
					b.setPosZ(playerModel.rightArm.pivotZ);
				});
				bakedModel.getBone("anchor_leftleg").ifPresent(b -> {
					b.setRotX(-playerModel.leftLeg.pitch);
					b.setRotY(-playerModel.leftLeg.yaw);
					b.setRotZ(playerModel.leftLeg.roll);
					b.setPosX(playerModel.leftLeg.pivotX - 1.9F);
					b.setPosY(playerModel.leftLeg.pivotY - 12.0F);
					b.setPosZ(playerModel.leftLeg.pivotZ);
				});
				bakedModel.getBone("anchor_rightleg").ifPresent(b -> {
					b.setRotX(-playerModel.rightLeg.pitch);
					b.setRotY(-playerModel.rightLeg.yaw);
					b.setRotZ(playerModel.rightLeg.roll);
					b.setPosX(playerModel.rightLeg.pivotX + 1.9F);
					b.setPosY(playerModel.rightLeg.pivotY - 12.0F);
					b.setPosZ(playerModel.rightLeg.pivotZ);
				});
			} else {
				for (String anchorName : new String[]{"anchor_head", "anchor_body", "anchor_leftarm", "anchor_rightarm", "anchor_leftleg", "anchor_rightleg"}) {
					bakedModel.getBone(anchorName).ifPresent(b -> {
						b.setRotX(0); b.setRotY(0); b.setRotZ(0);
						b.setPosX(0); b.setPosY(0); b.setPosZ(0);
					});
				}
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
		// Use entityTranslucent so semi-transparent alpha gradients (axes, wings, auras, bandanas)
		// render cleanly without black pixels or grazing-angle cutout fade.
		//? if >=1.21.11 {
		return RenderLayers.entityTranslucent(texture);
		//?} else {
		/*return RenderLayer.getEntityTranslucent(texture);*/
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
		float customOffsetY = this.cosmetic.getTransform().translateY();

		boolean isIsolated = playerState instanceof io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState;

		//? if =1.21.11 {
		RenderPassInfo.BoneUpdater<GeoRenderState> boneUpdater = (passInfo, snapshots) -> {
			boolean isAuraOrPet = this.cosmetic.getAttachmentSlot() == AttachmentSlot.PET
					|| this.cosmetic.getCategory() == CosmeticCategory.PET
					|| this.cosmetic.getCategory() == CosmeticCategory.AURA;

			// 1. Head (crowns, face masks, bandanas)
			snapshots.ifPresent("anchor_head", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else {
					s.setRotation(
							s.getRotX() - playerModel.head.pitch - s.getBone().baseRotX(),
							s.getRotY() - playerModel.head.yaw - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.head.roll - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.head.originX,
							s.getTranslateY() + playerModel.head.originY - customOffsetY,
							s.getTranslateZ() + playerModel.head.originZ
					);
				}
			});

			// 2. Torso (wings, scythe, aura, capes, back items)
			snapshots.ifPresent("anchor_body", s -> {
				if (isIsolated) {
					s.setRotation(s.getRotX(), s.getRotY(), s.getRotZ());
					s.setTranslation(s.getTranslateX(), s.getTranslateY(), s.getTranslateZ());
				} else if (!isAuraOrPet) {
					s.setRotation(
							s.getRotX() - playerModel.body.pitch - s.getBone().baseRotX(),
							s.getRotY() - playerModel.body.yaw - s.getBone().baseRotY(),
							s.getRotZ() + playerModel.body.roll - s.getBone().baseRotZ()
					);
					s.setTranslation(
							s.getTranslateX() + playerModel.body.originX,
							s.getTranslateY() + playerModel.body.originY - customOffsetY,
							s.getTranslateZ() + playerModel.body.originZ
					);
				} else {
					// Auras and pets keep their animated spin/orbit intact, tracking crouch/offset only
					s.setTranslation(
							s.getTranslateX(),
							s.getTranslateY() + playerModel.body.originY - customOffsetY,
							s.getTranslateZ() + playerModel.body.originZ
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

			// 5. Fallback for models without explicit anchor_* bones
			boolean hasAnchorBones = snapshots.get("anchor_head").isPresent()
					|| snapshots.get("anchor_body").isPresent()
					|| snapshots.get("anchor_leftarm").isPresent()
					|| snapshots.get("anchor_rightarm").isPresent()
					|| snapshots.get("anchor_leftleg").isPresent()
					|| snapshots.get("anchor_rightleg").isPresent();

			if (!isIsolated && !hasAnchorBones) {
				var model = passInfo.model();
				var bounds = io.github.itsarcn.cozmetics.client.render.CosmeticModelBounds.get(this.cosmetic);
				float floorBoostY = bounds.centerY() < 0.85F ? 24.0F : 0.0F;
				for (var topBone : model.topLevelBones()) {
					String boneName = topBone.name();
					snapshots.ifPresent(boneName, s -> {
						AttachmentSlot slot = this.cosmetic.getAttachmentSlot();
						CosmeticCategory cat = this.cosmetic.getCategory();
						if (slot == AttachmentSlot.HEAD || cat == CosmeticCategory.HEADWEAR || cat == CosmeticCategory.FACE) {
							s.setRotation(
									s.getRotX() - playerModel.head.pitch - s.getBone().baseRotX(),
									s.getRotY() - playerModel.head.yaw - s.getBone().baseRotY(),
									s.getRotZ() + playerModel.head.roll - s.getBone().baseRotZ()
							);
							s.setTranslation(
									s.getTranslateX() + playerModel.head.originX,
									s.getTranslateY() + playerModel.head.originY + floorBoostY - customOffsetY,
									s.getTranslateZ() + playerModel.head.originZ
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
						} else if (isAuraOrPet) {
							s.setTranslation(
									s.getTranslateX(),
									s.getTranslateY() + playerModel.body.originY + (cat == CosmeticCategory.PET ? floorBoostY : 0.0F) - customOffsetY,
									s.getTranslateZ() + playerModel.body.originZ
							);
						} else {
							s.setRotation(
									s.getRotX() - playerModel.body.pitch - s.getBone().baseRotX(),
									s.getRotY() - playerModel.body.yaw - s.getBone().baseRotY(),
									s.getRotZ() + playerModel.body.roll - s.getBone().baseRotZ()
							);
							s.setTranslation(
									s.getTranslateX() + playerModel.body.originX,
									s.getTranslateY() + playerModel.body.originY + floorBoostY - customOffsetY,
									s.getTranslateZ() + playerModel.body.originZ + (cat == CosmeticCategory.BACK || cat == CosmeticCategory.WINGS ? 2.5F : 0.0F)
							);
						}
					});
				}
			}
		};

		performRenderPass(this.animatable, playerState, matrices, queue, camera, effectiveLight, 0, boneUpdater);
		//?} else if <=1.21.10 && >=1.21.5 {
		/*RenderModelPositioner<GeoRenderState> positioner = RenderModelPositioner.add(null, (renderState, bakedModel) -> {
			bakedModel.getBone("anchor_head").ifPresent(b -> {
				if (isIsolated) {
					b.setRotX(0); b.setRotY(0); b.setRotZ(0);
					b.setPosX(0); b.setPosY(0); b.setPosZ(0);
				} else {
					b.setRotX(-playerModel.head.pitch);
					b.setRotY(-playerModel.head.yaw);
					b.setRotZ(playerModel.head.roll);
					b.setPosX(playerModel.head.originX);
					b.setPosY(playerModel.head.originY - customOffsetY);
					b.setPosZ(playerModel.head.originZ);
				}
			});
			bakedModel.getBone("anchor_body").ifPresent(b -> {
				if (isIsolated) {
					b.setRotX(0); b.setRotY(0); b.setRotZ(0);
					b.setPosX(0); b.setPosY(0); b.setPosZ(0);
				} else if (this.cosmetic.getAttachmentSlot() != AttachmentSlot.PET && this.cosmetic.getCategory() != CosmeticCategory.PET) {
					b.setRotX(-playerModel.body.pitch);
					b.setRotY(-playerModel.body.yaw);
					b.setRotZ(playerModel.body.roll);
					b.setPosX(playerModel.body.originX);
					b.setPosY(playerModel.body.originY - customOffsetY);
					b.setPosZ(playerModel.body.originZ);
				} else {
					if (playerModel.body.originY != 0.0F || playerModel.body.originZ != 0.0F) {
						b.setPosX(0);
						b.setPosY(playerModel.body.originY - customOffsetY);
						b.setPosZ(playerModel.body.originZ);
					}
				}
			});
			bakedModel.getBone("anchor_leftarm").ifPresent(b -> {
				if (isIsolated) {
					b.setRotX(0); b.setRotY(0); b.setRotZ(0);
					b.setPosX(0); b.setPosY(0); b.setPosZ(0);
				} else {
					b.setRotX(-playerModel.leftArm.pitch);
					b.setRotY(-playerModel.leftArm.yaw);
					b.setRotZ(playerModel.leftArm.roll);
					b.setPosX(playerModel.leftArm.originX - 5.0F);
					b.setPosY(playerModel.leftArm.originY - 2.0F);
					b.setPosZ(playerModel.leftArm.originZ);
				}
			});
			bakedModel.getBone("anchor_rightarm").ifPresent(b -> {
				if (isIsolated) {
					b.setRotX(0); b.setRotY(0); b.setRotZ(0);
					b.setPosX(0); b.setPosY(0); b.setPosZ(0);
				} else {
					b.setRotX(-playerModel.rightArm.pitch);
					b.setRotY(-playerModel.rightArm.yaw);
					b.setRotZ(playerModel.rightArm.roll);
					b.setPosX(playerModel.rightArm.originX + 5.0F);
					b.setPosY(playerModel.rightArm.originY - 2.0F);
					b.setPosZ(playerModel.rightArm.originZ);
				}
			});
			bakedModel.getBone("anchor_leftleg").ifPresent(b -> {
				if (isIsolated) {
					b.setRotX(0); b.setRotY(0); b.setRotZ(0);
					b.setPosX(0); b.setPosY(0); b.setPosZ(0);
				} else {
					b.setRotX(-playerModel.leftLeg.pitch);
					b.setRotY(-playerModel.leftLeg.yaw);
					b.setRotZ(playerModel.leftLeg.roll);
					b.setPosX(playerModel.leftLeg.originX - 1.9F);
					b.setPosY(playerModel.leftLeg.originY - 12.0F);
					b.setPosZ(playerModel.leftLeg.originZ);
				}
			});
			bakedModel.getBone("anchor_rightleg").ifPresent(b -> {
				if (isIsolated) {
					b.setRotX(0); b.setRotY(0); b.setRotZ(0);
					b.setPosX(0); b.setPosY(0); b.setPosZ(0);
				} else {
					b.setRotX(-playerModel.rightLeg.pitch);
					b.setRotY(-playerModel.rightLeg.yaw);
					b.setRotZ(playerModel.rightLeg.roll);
					b.setPosX(playerModel.rightLeg.originX + 1.9F);
					b.setPosY(playerModel.rightLeg.originY - 12.0F);
					b.setPosZ(playerModel.rightLeg.originZ);
				}
			});
		});
		submit(matrices, this.animatable, playerState, queue, camera, effectiveLight, 0, positioner);
		*///?}
	}
}
//?}
