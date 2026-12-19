package io.github.itsarcn.cozmetics.client.render;

import io.github.itsarcn.cozmetics.client.cosmetic.ClientCosmeticManager;
import io.github.itsarcn.cozmetics.client.render.dynamic.CosmeticRenderManager;
import io.github.itsarcn.cozmetics.cosmetic.Cosmetic;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticCategory;
import java.util.UUID;

//? if >=26.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;

public class CosmeticFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public CosmeticFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> context) {
		super(context);
	}

	@Override
	public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yRot, float xRot) {
		CosmeticRenderManager renderManager = CosmeticRenderManager.getInstance();

		if (state instanceof IsolatedCosmeticRenderState isolatedState) {
			Cosmetic cosmetic = isolatedState.getCosmetic();
			if (cosmetic != null) {
				renderManager.render(cosmetic, matrices, queue, null, light, state, this.getParentModel());
			}
			return;
		}

		if (state.isInvisible || state.isSpectator) {
			return;
		}

		ClientCosmeticManager manager = ClientCosmeticManager.getInstance();
		PlayerModel playerModel = this.getParentModel();
		io.github.itsarcn.cozmetics.client.cosmetic.PlayerCosmeticTracker tracker =
				io.github.itsarcn.cozmetics.client.cosmetic.PlayerCosmeticTracker.getInstance();

		Minecraft mc = Minecraft.getInstance();
		UUID playerUuid = null;
		Entity targetEntity = null;
		if (mc != null && mc.player != null && state.id == mc.player.getId()) {
			playerUuid = mc.player.getUUID();
			targetEntity = mc.player;
		} else if (mc != null && mc.level != null) {
			targetEntity = mc.level.getEntity(state.id);
			if (targetEntity != null) {
				playerUuid = targetEntity.getUUID();
			}
		}

		boolean isLocalPlayer = (playerUuid == null) || (mc != null && mc.player != null && playerUuid.equals(mc.player.getUUID()));
		if (!isLocalPlayer) {
			if (!manager.isShowOtherPlayers()) {
				return;
			}
			if (mc != null && mc.player != null && targetEntity != null) {
				double maxDist = manager.getRemoteMaxDistance();
				if (targetEntity.distanceToSqr(mc.player) > maxDist * maxDist) {
					return;
				}
			}
		}

		for (CosmeticCategory category : CosmeticCategory.values()) {
			if (!category.isEnabled()) {
				continue;
			}

			Cosmetic equipped = (playerUuid != null) ? tracker.getEquipped(playerUuid, category) : manager.getEquipped(category);
			if (equipped == null) {
				continue;
			}

			if (isLocalPlayer && !manager.isCosmeticVisible(equipped.getId())) {
				continue;
			}

			renderManager.render(equipped, matrices, queue, null, light, state, playerModel);
		}
	}
}*/
//?} else {
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
//? if >1.21.4 {
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;

public class CosmeticFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	public CosmeticFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
		CosmeticRenderManager renderManager = CosmeticRenderManager.getInstance();

		// 1. Isolated Preview Mode (Cosmetic-Only in Sidebar)
		if (state instanceof IsolatedCosmeticRenderState isolatedState) {
			Cosmetic cosmetic = isolatedState.getCosmetic();
			if (cosmetic != null) {
				renderManager.render(cosmetic, matrices, queue, null, light, state, this.getContextModel());
			}
			return;
		}

		if (state.invisible || state.spectator) {
			return;
		}

		ClientCosmeticManager manager = ClientCosmeticManager.getInstance();
		PlayerEntityModel playerModel = this.getContextModel();
		io.github.itsarcn.cozmetics.client.cosmetic.PlayerCosmeticTracker tracker =
				io.github.itsarcn.cozmetics.client.cosmetic.PlayerCosmeticTracker.getInstance();

		net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
		UUID playerUuid = null;
		net.minecraft.entity.Entity targetEntity = null;
		if (mc != null && mc.player != null && state.id == mc.player.getId()) {
			playerUuid = mc.player.getUuid();
			targetEntity = mc.player;
		} else if (mc != null && mc.world != null) {
			targetEntity = mc.world.getEntityById(state.id);
			if (targetEntity != null) {
				playerUuid = targetEntity.getUuid();
			}
		}

		boolean isLocalPlayer = (playerUuid == null) || (mc != null && mc.player != null && playerUuid.equals(mc.player.getUuid()));
		if (!isLocalPlayer) {
			if (!manager.isShowOtherPlayers()) {
				return;
			}
			if (mc != null && mc.player != null && targetEntity != null) {
				double maxDist = manager.getRemoteMaxDistance();
				if (targetEntity.squaredDistanceTo(mc.player) > maxDist * maxDist) {
					return;
				}
			}
		}

		for (CosmeticCategory category : CosmeticCategory.values()) {
			if (!category.isEnabled()) {
				continue;
			}

			Cosmetic equipped = (playerUuid != null) ? tracker.getEquipped(playerUuid, category) : manager.getEquipped(category);
			if (equipped == null) {
				continue;
			}

			// Local client item-level visibility toggle
			if (isLocalPlayer) {
				if (!manager.isCosmeticVisible(equipped.getId())) {
					continue;
				}
			}

			renderManager.render(equipped, matrices, queue, null, light, state, playerModel);
		}
	}
}
//?} else {
/*
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;

public class CosmeticFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	public CosmeticFeatureRenderer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
		super(context);
	}

	@Override
	public void render(
			MatrixStack matrices,
			VertexConsumerProvider queue,
			int light,
			AbstractClientPlayerEntity player,
			float limbAngle,
			float limbDistance,
			float tickDelta,
			float animationProgress,
			float headYaw,
			float headPitch
	) {
		if (player.isInvisible() || player.isSpectator()) {
			return;
		}

		CosmeticRenderManager renderManager = CosmeticRenderManager.getInstance();
		ClientCosmeticManager manager = ClientCosmeticManager.getInstance();
		PlayerEntityModel<AbstractClientPlayerEntity> playerModel = this.getContextModel();
		UUID playerUuid = player.getUuid();

		net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
		boolean isLocalPlayer = (mc != null && mc.player != null && playerUuid.equals(mc.player.getUuid()));
		if (!isLocalPlayer) {
			if (!manager.isShowOtherPlayers()) {
				return;
			}
			if (mc != null && mc.player != null) {
				double maxDist = manager.getRemoteMaxDistance();
				if (player.squaredDistanceTo(mc.player) > maxDist * maxDist) {
					return;
				}
			}
		}

		for (CosmeticCategory category : CosmeticCategory.values()) {
			if (!category.isEnabled()) {
				continue;
			}

			io.github.itsarcn.cozmetics.client.cosmetic.PlayerCosmeticTracker tracker =
					io.github.itsarcn.cozmetics.client.cosmetic.PlayerCosmeticTracker.getInstance();
			Cosmetic equipped = (playerUuid != null) ? tracker.getEquipped(playerUuid, category) : manager.getEquipped(category);
			if (equipped == null) {
				continue;
			}

			if (isLocalPlayer) {
				if (!manager.isCosmeticVisible(equipped.getId())) {
					continue;
				}
			}

			renderManager.render(equipped, matrices, queue, light, player, playerModel);
		}
	}
}
*///?}
//?}
