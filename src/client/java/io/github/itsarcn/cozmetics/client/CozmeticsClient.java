package io.github.itsarcn.cozmetics.client;

import io.github.itsarcn.cozmetics.Cozmetics;
import io.github.itsarcn.cozmetics.client.cosmetic.ClientCosmeticManager;
import io.github.itsarcn.cozmetics.client.gui.CosmeticsScreen;
import io.github.itsarcn.cozmetics.client.render.CosmeticFeatureRenderer;
import io.github.itsarcn.cozmetics.network.HttpCosmeticsClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.EntityType;
import net.minecraft.text.Text;

public class CozmeticsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Cozmetics.LOGGER.info("Initializing Cozmetics client...");

		// Register cosmetic feature renderer on all player renderers (default & slim)
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
			if (entityType == EntityType.PLAYER && entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
				registrationHelper.register(new CosmeticFeatureRenderer(playerRenderer));
			}
		});

		// Load saved cosmetic preferences early so pending equipped IDs are preserved immediately
		ClientCosmeticManager.getInstance();

		// Trigger non-blocking asynchronous catalogue sync on client startup, then restore any uncached equipped items
		HttpCosmeticsClient.getInstance().syncCatalogue().whenComplete((count, ex) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc != null && mc.getOverlay() == null) {
				ClientCosmeticManager.getInstance().restoreSavedAndRebakeAsync();
			}
		});

		// Restore saved cosmetics and re-bake dynamic models once initial resource load (or F3+T reload) finishes
		final boolean[] overlayWasActive = {false};
		final boolean[] initialRestoreTriggered = {false};
		final java.util.UUID[] activeWorldPlayerUuid = {null};
		final long[] lastNearbySyncMs = {0L};
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.getOverlay() != null) {
				overlayWasActive[0] = true;
			} else if (!initialRestoreTriggered[0] || overlayWasActive[0]) {
				initialRestoreTriggered[0] = true;
				overlayWasActive[0] = false;
				ClientCosmeticManager.getInstance().restoreSavedAndRebakeAsync();
			}

			// Sync local equipped cosmetics once per world join + batch-fetch nearby players every 10s
			if (client.world == null || client.player == null) {
				if (activeWorldPlayerUuid[0] != null) {
					activeWorldPlayerUuid[0] = null;
					io.github.itsarcn.cozmetics.client.cosmetic.PlayerCosmeticTracker.getInstance().clearAll();
				}
			} else {
				java.util.UUID localUuid = client.player.getUuid();
				if (!localUuid.equals(activeWorldPlayerUuid[0])) {
					activeWorldPlayerUuid[0] = localUuid;
					ClientCosmeticManager.getInstance().syncLocalEquippedToRemoteAsync();
				}

				long now = System.currentTimeMillis();
				if (ClientCosmeticManager.getInstance().isShowOtherPlayers() && (now - lastNearbySyncMs[0]) >= 10_000L) {
					lastNearbySyncMs[0] = now;
					double range = ClientCosmeticManager.getInstance().getRemoteMaxDistance() + 16.0;
					double maxSq = range * range;
					java.util.List<java.util.UUID> nearby = new java.util.ArrayList<>();
					for (var p : client.world.getPlayers()) {
						if (p != null && p != client.player && p.squaredDistanceTo(client.player) <= maxSq) {
							nearby.add(p.getUuid());
						}
					}
					if (!nearby.isEmpty()) {
						io.github.itsarcn.cozmetics.client.cosmetic.PlayerCosmeticTracker.getInstance().syncNearbyPlayers(nearby);
					}
				}
			}
		});

		// Add "Cozmetics" button dynamically in the pause menu (GameMenuScreen) and title screen (TitleScreen)
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof TitleScreen) {
				int buttonWidth = 200;
				int buttonHeight = 20;
				int buttonX = screen.width / 2 - 100;

				var buttons = Screens.getButtons(screen);
				ClickableWidget modsBtn = null;
				ClickableWidget realmsBtn = null;
				ClickableWidget mpBtn = null;
				ClickableWidget optionsBtn = null;

				for (ClickableWidget btn : buttons) {
					String text = btn.getMessage().getString().toLowerCase();
					if (text.contains("mods")) {
						modsBtn = btn;
					} else if (text.contains("realms")) {
						realmsBtn = btn;
					} else if (text.contains("multiplayer")) {
						mpBtn = btn;
					}
					if (text.contains("options")) {
						optionsBtn = btn;
					}
				}

				ClickableWidget anchorBtn = modsBtn != null ? modsBtn : (realmsBtn != null ? realmsBtn : mpBtn);

				int buttonY;
				if (anchorBtn != null) {
					buttonY = anchorBtn.getY() + 24;
				} else if (optionsBtn != null) {
					buttonY = optionsBtn.getY();
				} else {
					buttonY = screen.height / 4 + 48 + 72;
				}

				// Shift down any existing buttons that would overlap or collide below target Y
				for (ClickableWidget btn : buttons) {
					if (btn.getY() >= buttonY) {
						btn.setY(btn.getY() + 24);
					}
				}

				ButtonWidget cozmeticsButton = ButtonWidget.builder(
						Text.literal("Cozmetics"),
						btn -> client.setScreen(new CosmeticsScreen(screen))
				).dimensions(buttonX, buttonY, buttonWidth, buttonHeight).build();

				buttons.add(cozmeticsButton);
			} else if (screen instanceof GameMenuScreen) {
				int buttonWidth = 204;
				int buttonHeight = 20;
				int buttonX = screen.width / 2 - 102;

				var buttons = Screens.getButtons(screen);
				ClickableWidget modsBtn = null;
				ClickableWidget exitBtn = null;

				for (ClickableWidget btn : buttons) {
					String text = btn.getMessage().getString().toLowerCase();
					if (text.contains("mods")) {
						modsBtn = btn;
					} else if (text.contains("disconnect") || text.contains("title") || text.contains("quit")) {
						if (exitBtn == null || btn.getY() > exitBtn.getY()) {
							exitBtn = btn;
						}
					}
				}

				int buttonY;
				if (modsBtn != null) {
					buttonY = modsBtn.getY() + 24;
				} else if (exitBtn != null) {
					buttonY = exitBtn.getY();
				} else {
					buttonY = screen.height / 4 + 120;
				}

				for (ClickableWidget btn : buttons) {
					if (btn.getY() >= buttonY) {
						btn.setY(btn.getY() + 24);
					}
				}

				ButtonWidget cozmeticsButton = ButtonWidget.builder(
						Text.literal("Cozmetics"),
						btn -> client.setScreen(new CosmeticsScreen(screen))
				).dimensions(buttonX, buttonY, buttonWidth, buttonHeight).build();

				buttons.add(cozmeticsButton);
			}
		});
	}
}