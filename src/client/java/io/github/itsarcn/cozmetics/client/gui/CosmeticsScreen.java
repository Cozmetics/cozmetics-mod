package io.github.itsarcn.cozmetics.client.gui;

//? if >=26.1 {
/*import io.github.itsarcn.cozmetics.Cozmetics;
import io.github.itsarcn.cozmetics.catalog.CatalogItem;
import io.github.itsarcn.cozmetics.client.McCompat;
import io.github.itsarcn.cozmetics.client.catalog.CosmeticCatalogManager;
import io.github.itsarcn.cozmetics.client.cosmetic.ClientCosmeticManager;
import io.github.itsarcn.cozmetics.client.download.CosmeticAssetDownloader;
import io.github.itsarcn.cozmetics.client.texture.CosmeticTextureManager;
import io.github.itsarcn.cozmetics.cosmetic.Cosmetic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public class CosmeticsScreen extends Screen {
	private final Screen parent;

	private EquippedCosmeticListWidget listWidget;
	private int lastCosmeticRevision = -1;

	// 3D Orbital Rotation (Yaw + Pitch) and Zoom
	private float previewRotationYaw = 0.0f;
	private float previewRotationPitch = 0.0f;
	private float previewZoom = 1.0f;
	private boolean draggingPreview = false;
	private double lastMouseX = 0;
	private double lastMouseY = 0;

	// Bounding coordinates of character preview box
	private int previewLeft;
	private int previewRight;
	private int previewTop;
	private int previewBottom;

	public CosmeticsScreen(@Nullable Screen parent) {
		super(Component.literal("Cozmetics"));
		this.parent = parent;
	}

	private static void drawStroke(GuiGraphicsExtractor context, int x, int y, int w, int h, int color) {
		context.fill(x, y, x + w, y + 1, color);
		context.fill(x, y + h - 1, x + w, y + h, color);
		context.fill(x, y + 1, x + 1, y + h - 1, color);
		context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	@Override
	protected void init() {
		super.init();

		int margin = 10;
		int headerHeight = 36;

		int rightPanelWidth = Math.max(165, Math.min(280, (int) (this.width * 0.42f) - margin));
		rightPanelWidth = Math.min(rightPanelWidth, Math.max(120, this.width - 110));
		int previewAreaWidth = Math.max(80, this.width - rightPanelWidth - (margin * 3));
		int rightPanelX = margin + previewAreaWidth + margin;

		this.previewLeft = margin;
		this.previewTop = headerHeight;
		this.previewRight = margin + previewAreaWidth;
		this.previewBottom = this.height - margin;

		// 1. Top Action Bar above the equipped cosmetics list: [ Show All ] and [ Hide All ]
		int controlButtonY = headerHeight;
		int controlButtonW = (rightPanelWidth - 6) / 2;

		Button showAllBtn = Button.builder(Component.literal("Show All"), btn -> showAll())
				.bounds(rightPanelX, controlButtonY, controlButtonW, 18)
				.build();
		addRenderableWidget(showAllBtn);

		Button hideAllBtn = Button.builder(Component.literal("Hide All"), btn -> hideAll())
				.bounds(rightPanelX + controlButtonW + 6, controlButtonY, controlButtonW, 18)
				.build();
		addRenderableWidget(hideAllBtn);

		// 2. Equipped Cosmetics List Widget
		int listTop = controlButtonY + 22;
		int doneButtonHeight = 20;
		int catalogButtonY = this.height - margin - doneButtonHeight - 24;
		int doneButtonY = this.height - margin - doneButtonHeight;
		int listHeight = catalogButtonY - listTop - 6;

		this.listWidget = new EquippedCosmeticListWidget(
				this.minecraft,
				rightPanelWidth,
				listHeight,
				listTop,
				32
		);
		this.listWidget.updateSizeAndPosition(rightPanelWidth, listHeight, rightPanelX, listTop);
		addRenderableWidget(this.listWidget);
		this.lastCosmeticRevision = ClientCosmeticManager.getInstance().getRevision();
		this.listWidget.refresh();
		if (ClientCosmeticManager.getInstance().hasPendingEquipped()) {
			ClientCosmeticManager.getInstance().restoreSavedAndRebakeAsync();
		}

		// 3. Action Buttons at bottom of panel: [ Browse Catalog ] and [ Done ]
		Button catalogBtn = Button.builder(Component.literal("§e★ Browse Catalog"), btn -> openCatalog())
				.bounds(rightPanelX, catalogButtonY, rightPanelWidth, 20)
				.build();
		addRenderableWidget(catalogBtn);

		Button doneButton = Button.builder(Component.literal("Done"), btn -> onClose())
				.bounds(rightPanelX, doneButtonY, rightPanelWidth, doneButtonHeight)
				.build();
		addRenderableWidget(doneButton);
	}

	private void openCatalog() {
		if (this.minecraft != null) {
			McCompat.setScreen(this.minecraft, new CosmeticCatalogScreen(this));
		}
	}

	private void showAll() {
		ClientCosmeticManager.getInstance().showAll();
		if (this.listWidget != null) {
			this.listWidget.refresh();
		}
	}

	private void hideAll() {
		ClientCosmeticManager.getInstance().hideAll();
		if (this.listWidget != null) {
			this.listWidget.refresh();
		}
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			McCompat.setScreen(this.minecraft, this.parent);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
		// Rendered manually in extractRenderState to match 1.21.11 visuals without extra blur
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
		int currentRevision = ClientCosmeticManager.getInstance().getRevision();
		if (currentRevision != this.lastCosmeticRevision) {
			this.lastCosmeticRevision = currentRevision;
			if (this.listWidget != null) {
				this.listWidget.refresh();
			}
		}

		// 1. Dark ambient background tint
		context.fill(0, 0, this.width, this.height, 0xEE111115);

		// 2. Draw Title and Subtitle with solid alpha (0xFF)
		context.centeredText(this.font, this.title, this.width / 2, 8, 0xFFFFFFA0);
		String subtitle = "Drag to orbit 360° • Scroll to zoom • Click cosmetic to toggle";
		if (this.font.width(subtitle) > this.width - 16) {
			subtitle = "Drag to orbit • Scroll to zoom • Click to toggle";
		}
		if (this.font.width(subtitle) > this.width - 16) {
			subtitle = "Drag to orbit • Click to toggle";
		}
		context.centeredText(
				this.font,
				Component.literal(subtitle),
				this.width / 2,
				20,
				0xFF888888
		);

		// 3. Draw Large Player Character Preview Area
		int previewWidth = this.previewRight - this.previewLeft;
		int previewHeight = this.previewBottom - this.previewTop;

		context.fill(this.previewLeft, this.previewTop, this.previewRight, this.previewBottom, 0x55000000);
		drawStroke(context, this.previewLeft, this.previewTop, previewWidth, previewHeight, 0x44AAAAAA);

		context.text(
				this.font,
				Component.literal("Player Preview"),
				this.previewLeft + 8,
				this.previewTop + 8,
				0xFFBBBBBB
		);
		String orbitHint = "◀ 360° Orbit (Drag to rotate) ▶";
		if (this.font.width(orbitHint) > previewWidth - 16) {
			orbitHint = "Drag to rotate 360°";
		}
		if (this.font.width(orbitHint) > previewWidth - 16) {
			orbitHint = "Drag to rotate";
		}
		context.centeredText(
				this.font,
				Component.literal(orbitHint),
				this.previewLeft + previewWidth / 2,
				this.previewBottom - 16,
				0xFF666666
		);

		// Render Player Character & Equipped Animated Cosmetics
		renderPlayerPreview(context, delta);

		// 4. Render Child Widgets (Equipped Cosmetics List and Buttons)
		super.extractRenderState(context, mouseX, mouseY, delta);

		// 5. Render graceful empty state indicator when no cosmetics are equipped
		if (ClientCosmeticManager.getInstance().getAllEquipped().isEmpty()) {
			int rightPanelX = this.previewRight + 10;
			int rightPanelWidth = this.width - rightPanelX - 14;
			int centerY = (this.previewTop + this.previewBottom) / 2 - 12;
			if (ClientCosmeticManager.getInstance().hasPendingEquipped()) {
				context.centeredText(this.font, Component.literal("§eRestoring equipped cosmetics..."), rightPanelX + rightPanelWidth / 2, centerY, 0xFFFFDD66);
			} else {
				context.centeredText(this.font, Component.literal("§7No cosmetics equipped"), rightPanelX + rightPanelWidth / 2, centerY, 0xFFAAAAAA);
				context.centeredText(this.font, Component.literal("§8Items will appear here"), rightPanelX + rightPanelWidth / 2, centerY + 14, 0xFF666666);
				context.centeredText(this.font, Component.literal("§8when equipped from your account"), rightPanelX + rightPanelWidth / 2, centerY + 26, 0xFF555555);
			}
		}
	}

	private void renderPlayerPreview(GuiGraphicsExtractor context, float delta) {
		AvatarRenderState state = getOrCreateRenderState(delta);
		if (state == null) {
			return;
		}

		int previewHeight = this.previewBottom - this.previewTop;
		int baseSize = (int) (previewHeight / 3.25f);
		int previewSize = Math.max(25, Math.min(300, (int) (baseSize * this.previewZoom)));

		Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
		rotation.rotateX((float) Math.toRadians(this.previewRotationPitch));
		rotation.rotateY((float) Math.toRadians(this.previewRotationYaw));

		Vector3f offset = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F - 0.05F, 0.0F);

		context.entity(
				state,
				(float) previewSize,
				offset,
				rotation,
				new Quaternionf(),
				this.previewLeft + 2,
				this.previewTop + 2,
				this.previewRight - 2,
				this.previewBottom - 2
		);
	}

	private AvatarRenderState getOrCreateRenderState(float delta) {
		AvatarRenderState state = null;

		if (this.minecraft != null && this.minecraft.player != null) {
			try {
				EntityRenderState extracted = this.minecraft.getEntityRenderDispatcher().extractEntity(this.minecraft.player, delta);
				if (extracted instanceof AvatarRenderState avatarState) {
					state = avatarState;
				}
			} catch (Exception ignored) {
				state = null;
			}
		}

		if (state == null) {
			state = new AvatarRenderState();
			PlayerSkin skin = null;
			try {
				if (this.minecraft != null && this.minecraft.getGameProfile() != null) {
					var profile = this.minecraft.getGameProfile();
					skin = this.minecraft.getSkinManager().get(profile).getNow(Optional.empty()).orElse(null);
					if (skin == null) {
						skin = DefaultPlayerSkin.get(profile);
					}
				}
			} catch (Exception ignored) {
			}
			if (skin == null) {
				skin = DefaultPlayerSkin.getDefaultSkin();
			}
			state.entityType = McCompat.playerEntityType();
			state.skin = skin;
			state.boundingBoxWidth = 0.6f;
			state.boundingBoxHeight = 1.8f;
			state.scale = 1.0f;
			state.ageScale = 1.0f;
			state.eyeHeight = 1.62f;
			state.showHat = true;
			state.showJacket = true;
			state.showLeftPants = true;
			state.showRightPants = true;
			state.showLeftSleeve = true;
			state.showRightSleeve = true;
			state.leftArmPose = HumanoidModel.ArmPose.EMPTY;
			state.rightArmPose = HumanoidModel.ArmPose.EMPTY;
			state.mainArm = HumanoidArm.RIGHT;
		}

		state.ageInTicks = (System.currentTimeMillis() % 100000000L) / 50.0f;
		state.bodyRot = 180.0f;
		state.yRot = 0.0f;
		state.xRot = 0.0f;
		state.lightCoords = 0x00F000F0;
		state.shadowPieces.clear();
		state.shadowRadius = 0.0f;
		state.outlineColor = 0;
		state.nameTag = null;
		return state;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.x() >= this.previewLeft && event.x() <= this.previewRight
				&& event.y() >= this.previewTop && event.y() <= this.previewBottom) {
			if (doubleClick) {
				this.previewZoom = 1.0f;
				this.previewRotationYaw = 0.0f;
				this.previewRotationPitch = 0.0f;
				return true;
			}
			this.draggingPreview = true;
			this.lastMouseX = event.x();
			this.lastMouseY = event.y();
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.draggingPreview = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (this.draggingPreview) {
			this.previewRotationYaw += (float) (event.x() - this.lastMouseX) * 1.35f;
			this.previewRotationPitch = Math.max(-85.0f, Math.min(85.0f, this.previewRotationPitch + (float) (event.y() - this.lastMouseY) * 0.90f));
			this.lastMouseX = event.x();
			this.lastMouseY = event.y();
			return true;
		}
		return super.mouseDragged(event, deltaX, deltaY);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (mouseX >= this.previewLeft && mouseX <= this.previewRight
				&& mouseY >= this.previewTop && mouseY <= this.previewBottom) {
			this.previewZoom = (float) Math.max(0.35, Math.min(4.5, this.previewZoom + verticalAmount * 0.12));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	public class EquippedCosmeticListWidget extends ObjectSelectionList<EquippedCosmeticListWidget.Entry> {
		public EquippedCosmeticListWidget(Minecraft client, int width, int height, int y, int itemHeight) {
			super(client, width, height, y, itemHeight);
		}

		@Override
		public int getRowLeft() {
			return this.getX() + 2;
		}

		@Override
		public int getRowWidth() {
			return Math.max(80, this.getWidth() - 10);
		}

		@Override
		protected int scrollBarX() {
			return this.getX() + this.getWidth() - 6;
		}

		public void refresh() {
			clearEntries();
			List<Cosmetic> equipped = ClientCosmeticManager.getInstance().getAllEquipped();
			for (Cosmetic cosmetic : equipped) {
				addEntry(new Entry(cosmetic));
			}
		}

		public class Entry extends ObjectSelectionList.Entry<Entry> {
			private final Cosmetic cosmetic;

			public Entry(Cosmetic cosmetic) {
				this.cosmetic = cosmetic;
				Optional<CatalogItem> catalogItem = CosmeticCatalogManager.getInstance().getItem(cosmetic.getId());
				catalogItem.ifPresent(item -> CosmeticAssetDownloader.getInstance().loadThumbnailAsync(item));
			}

			@Override
			public Component getNarration() {
				return Component.literal(this.cosmetic.getName());
			}

			@Override
			public void extractContent(GuiGraphicsExtractor context, int mouseX, int mouseY, boolean hovered, float tickProgress) {
				int entryX = getX();
				int entryY = getY();
				int entryWidth = getWidth();
				int entryHeight = getHeight();

				boolean isSelected = EquippedCosmeticListWidget.this.getSelected() == this;
				boolean isVisible = ClientCosmeticManager.getInstance().isCosmeticVisible(this.cosmetic.getId());

				if (isSelected) {
					context.fill(entryX, entryY, entryX + entryWidth, entryY + entryHeight, 0x40335577);
				} else if (hovered) {
					context.fill(entryX, entryY, entryX + entryWidth, entryY + entryHeight, 0x25FFFFFF);
				}

				// 1. Interactive Checkbox at [entryX + 4, entryY + 8], size 14x14
				int checkX = entryX + 4;
				int checkY = entryY + 8;
				int checkSize = 14;

				context.fill(checkX, checkY, checkX + checkSize, checkY + checkSize, isVisible ? 0xFF1E5E22 : 0xFF242424);
				drawStroke(context, checkX, checkY, checkSize, checkSize, isVisible ? 0xFF44FF44 : 0xFF555555);
				if (isVisible) {
					context.centeredText(font, Component.literal("✔"), checkX + 7, checkY + 3, 0xFF44FF44);
				} else {
					context.centeredText(font, Component.literal("—"), checkX + 7, checkY + 3, 0xFF777777);
				}

				// 2. 2D Thumbnail box from backend at [entryX + 22, entryY + 4], size 24x24
				int thumbX = entryX + 22;
				int thumbY = entryY + 4;
				int thumbSize = 24;

				context.fill(thumbX, thumbY, thumbX + thumbSize, thumbY + thumbSize, 0x66111111);
				drawStroke(context, thumbX, thumbY, thumbSize, thumbSize, isVisible ? 0x8855FF55 : 0x44888888);

				Identifier thumbId = Cozmetics.idOf(this.cosmetic.getId().getNamespace(), "textures/thumbnails/" + this.cosmetic.getId().getPath());
				if (CosmeticTextureManager.getInstance().hasTexture(thumbId)) {
					Identifier activeThumb = CosmeticTextureManager.getInstance().getTexturePath(thumbId, System.currentTimeMillis());
					context.blit(
							RenderPipelines.GUI_TEXTURED,
							activeThumb,
							thumbX + 1,
							thumbY + 1,
							0.0F,
							0.0F,
							thumbSize - 2,
							thumbSize - 2,
							thumbSize - 2,
							thumbSize - 2
					);
				} else {
					context.centeredText(font, Component.literal("§8..."), thumbX + thumbSize / 2, thumbY + thumbSize / 2 - 4, 0xFF666666);
				}

				// 3. Dedicated "Solo" Button at far right
				int soloW = 32;
				int soloH = 16;
				int soloX = entryX + entryWidth - soloW - 4;
				int soloY = entryY + 8;

				context.fill(soloX, soloY, soloX + soloW, soloY + soloH, 0xAA223344);
				drawStroke(context, soloX, soloY, soloW, soloH, 0xAA5588AA);
				context.centeredText(font, Component.literal("Solo"), soloX + soloW / 2, soloY + 4, 0xFF99CCEE);

				// 4. Cosmetic Name beside thumbnail (safely trimmed before Solo button)
				int textX = thumbX + thumbSize + 6;
				int maxTextW = Math.max(20, soloX - textX - 4);
				String displayName = this.cosmetic.getName();
				if (font.width(displayName) > maxTextW) {
					displayName = font.plainSubstrByWidth(displayName, Math.max(10, maxTextW - 6)) + "...";
				}
				context.text(
						font,
						Component.literal(displayName),
						textX,
						entryY + 4,
						isVisible ? 0xFFFFFFFF : 0xFF888888
				);

				// 5. Category tag + Visibility indicator (safely trimmed)
				String status = isVisible ? "§a● Shown" : "§c○ Hidden";
				String categoryTag = "§7[" + this.cosmetic.getCategory().getDisplayName() + "] ";
				String statusLine = categoryTag + status;
				if (font.width(statusLine) > maxTextW) {
					statusLine = font.width(status) <= maxTextW ? status : (isVisible ? "§a●" : "§c○");
				}
				context.text(
						font,
						Component.literal(statusLine),
						textX,
						entryY + 16,
						isVisible ? 0xFFAAAAAA : 0xFF666666
				);
			}

			@Override
			public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
				int entryX = getX();
				int entryY = getY();
				int entryWidth = getWidth();
				int soloW = 32;
				int soloH = 16;
				int soloX = entryX + entryWidth - soloW - 4;
				int soloY = entryY + 8;

				if (doubleClick || (event.x() >= soloX && event.x() <= soloX + soloW
						&& event.y() >= soloY && event.y() <= soloY + soloH)) {
					ClientCosmeticManager.getInstance().solo(this.cosmetic.getId());
					EquippedCosmeticListWidget.this.setSelected(this);
					return true;
				}

				ClientCosmeticManager.getInstance().toggleCosmeticVisible(this.cosmetic.getId());
				EquippedCosmeticListWidget.this.setSelected(this);
				return true;
			}
		}
	}
}*/
//?} else {

import io.github.itsarcn.cozmetics.catalog.CatalogItem;
import io.github.itsarcn.cozmetics.client.catalog.CosmeticCatalogManager;
import io.github.itsarcn.cozmetics.client.cosmetic.ClientCosmeticManager;
import io.github.itsarcn.cozmetics.client.download.CosmeticAssetDownloader;
import io.github.itsarcn.cozmetics.client.texture.CosmeticTextureManager;
import io.github.itsarcn.cozmetics.cosmetic.Cosmetic;
import net.minecraft.client.MinecraftClient;
//? if >=1.21.10 {
import io.github.itsarcn.cozmetics.client.render.IsolatedCosmeticRenderState;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Arm;
//?}
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.AlwaysSelectedEntryListWidget;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jspecify.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

/**
 * Dedicated Cozmetics Wardrobe Screen.
 *
 * Focuses on a large, interactive 3D character preview displaying equipped cosmetics.
 * Equipped selection is managed externally (by website/backend); this screen solely
 * controls local rendering visibility (Show/Hide/Solo) for equipped cosmetics.
 */
public class CosmeticsScreen extends Screen {
	private final Screen parent;

	private EquippedCosmeticListWidget listWidget;
	private int lastCosmeticRevision = -1;

	// 3D Orbital Rotation (Yaw + Pitch) and Zoom
	private float previewRotationYaw = 0.0f;
	private float previewRotationPitch = 0.0f;
	private float previewZoom = 1.0f;
	private boolean draggingPreview = false;
	private double lastMouseX = 0;
	private double lastMouseY = 0;

	// Bounding coordinates of character preview box
	private int previewLeft;
	private int previewRight;
	private int previewTop;
	private int previewBottom;

	public CosmeticsScreen(@Nullable Screen parent) {
		super(Text.literal("Cozmetics"));
		this.parent = parent;
	}

	private static void drawStroke(DrawContext context, int x, int y, int w, int h, int color) {
		context.fill(x, y, x + w, y + 1, color);
		context.fill(x, y + h - 1, x + w, y + h, color);
		context.fill(x, y + 1, x + 1, y + h - 1, color);
		context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	@Override
	protected void init() {
		super.init();

		// Responsive layout: balanced preview and right panel across all GUI scales
		int margin = 10;
		int headerHeight = 36;

		int rightPanelWidth = Math.max(165, Math.min(280, (int) (this.width * 0.42f) - margin));
		rightPanelWidth = Math.min(rightPanelWidth, Math.max(120, this.width - 110));
		int previewAreaWidth = Math.max(80, this.width - rightPanelWidth - (margin * 3));
		int rightPanelX = margin + previewAreaWidth + margin;

		this.previewLeft = margin;
		this.previewTop = headerHeight;
		this.previewRight = margin + previewAreaWidth;
		this.previewBottom = this.height - margin;

		// 1. Top Action Bar above the equipped cosmetics list: [ Show All ] and [ Hide All ]
		int controlButtonY = headerHeight;
		int controlButtonW = (rightPanelWidth - 6) / 2;

		ButtonWidget showAllBtn = ButtonWidget.builder(Text.literal("Show All"), btn -> showAll())
				.dimensions(rightPanelX, controlButtonY, controlButtonW, 18)
				.build();
		addDrawableChild(showAllBtn);

		ButtonWidget hideAllBtn = ButtonWidget.builder(Text.literal("Hide All"), btn -> hideAll())
				.dimensions(rightPanelX + controlButtonW + 6, controlButtonY, controlButtonW, 18)
				.build();
		addDrawableChild(hideAllBtn);

		// 2. Equipped Cosmetics List Widget
		int listTop = controlButtonY + 22;
		int doneButtonHeight = 20;
		int catalogButtonY = this.height - margin - doneButtonHeight - 24;
		int doneButtonY = this.height - margin - doneButtonHeight;
		int listHeight = catalogButtonY - listTop - 6;

		this.listWidget = new EquippedCosmeticListWidget(
				this.client,
				rightPanelWidth,
				listHeight,
				listTop,
				32
		);
		this.listWidget.setDimensionsAndPosition(rightPanelWidth, listHeight, rightPanelX, listTop);
		addDrawableChild(this.listWidget);
		this.lastCosmeticRevision = ClientCosmeticManager.getInstance().getRevision();
		this.listWidget.refresh();
		if (ClientCosmeticManager.getInstance().hasPendingEquipped()) {
			ClientCosmeticManager.getInstance().restoreSavedAndRebakeAsync();
		}

		// 3. Action Buttons at bottom of panel: [ Browse Catalog ] and [ Done ]
		ButtonWidget catalogBtn = ButtonWidget.builder(Text.literal("§e★ Browse Catalog"), btn -> openCatalog())
				.dimensions(rightPanelX, catalogButtonY, rightPanelWidth, 20)
				.build();
		addDrawableChild(catalogBtn);

		ButtonWidget doneButton = ButtonWidget.builder(Text.literal("Done"), btn -> close())
				.dimensions(rightPanelX, doneButtonY, rightPanelWidth, doneButtonHeight)
				.build();
		addDrawableChild(doneButton);
	}

	private void openCatalog() {
		if (this.client != null) {
			this.client.setScreen(new CosmeticCatalogScreen(this));
		}
	}

	private void showAll() {
		ClientCosmeticManager.getInstance().showAll();
		if (this.listWidget != null) {
			this.listWidget.refresh();
		}
	}

	private void hideAll() {
		ClientCosmeticManager.getInstance().hideAll();
		if (this.listWidget != null) {
			this.listWidget.refresh();
		}
	}

	@Override
	public void close() {
		if (this.client != null) {
			this.client.setScreen(this.parent);
		}
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		int currentRevision = ClientCosmeticManager.getInstance().getRevision();
		if (currentRevision != this.lastCosmeticRevision) {
			this.lastCosmeticRevision = currentRevision;
			if (this.listWidget != null) {
				this.listWidget.refresh();
			}
		}

		// 1. Dark ambient background tint
		context.fill(0, 0, this.width, this.height, 0xEE111115);

		// 2. Draw Title and Subtitle with solid alpha (0xFF)
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 8, 0xFFFFFFA0);
		context.drawCenteredTextWithShadow(
				this.textRenderer,
				Text.literal("Drag to orbit 360° • Scroll to zoom • Click cosmetic to toggle"),
				this.width / 2,
				20,
				0xFF888888
		);

		// 2. Draw Large Player Character Preview Area
		int previewWidth = this.previewRight - this.previewLeft;
		int previewHeight = this.previewBottom - this.previewTop;

		// Preview background container
		context.fill(this.previewLeft, this.previewTop, this.previewRight, this.previewBottom, 0x55000000);
		drawStroke(context, this.previewLeft, this.previewTop, previewWidth, previewHeight, 0x44AAAAAA);

		// Preview badges & hints (solid alpha 0xFF)
		context.drawTextWithShadow(
				this.textRenderer,
				Text.literal("Player Preview"),
				this.previewLeft + 8,
				this.previewTop + 8,
				0xFFBBBBBB
		);
		String orbitHint = "◀ 360° Orbit (Drag to rotate) ▶";
		if (this.textRenderer.getWidth(orbitHint) > previewWidth - 16) {
			orbitHint = "Drag to rotate 360°";
		}
		if (this.textRenderer.getWidth(orbitHint) > previewWidth - 16) {
			orbitHint = "Drag to rotate";
		}
		context.drawCenteredTextWithShadow(
				this.textRenderer,
				Text.literal(orbitHint),
				this.previewLeft + previewWidth / 2,
				this.previewBottom - 16,
				0xFF666666
		);

		// Render Player Character & Equipped Animated Cosmetics
		renderPlayerPreview(context, delta);

		// 3. Render Child Widgets (Equipped Cosmetics List and Buttons)
		super.render(context, mouseX, mouseY, delta);

		// 4. Render graceful empty state indicator when no cosmetics are equipped
		if (ClientCosmeticManager.getInstance().getAllEquipped().isEmpty()) {
			int rightPanelX = this.previewRight + 10;
			int rightPanelWidth = this.width - rightPanelX - 14;
			int centerY = (this.previewTop + this.previewBottom) / 2 - 12;
			if (ClientCosmeticManager.getInstance().hasPendingEquipped()) {
				context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§eRestoring equipped cosmetics..."), rightPanelX + rightPanelWidth / 2, centerY, 0xFFFFDD66);
			} else {
				context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7No cosmetics equipped"), rightPanelX + rightPanelWidth / 2, centerY, 0xFFAAAAAA);
				context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§8Items will appear here"), rightPanelX + rightPanelWidth / 2, centerY + 14, 0xFF666666);
				context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§8when equipped from your account"), rightPanelX + rightPanelWidth / 2, centerY + 26, 0xFF555555);
			}
		}
	}

	//? if >=1.21.10 {
	private void renderPlayerPreview(DrawContext context, float delta) {
		PlayerEntityRenderState state = getOrCreateRenderState(delta);
		if (state == null) {
			return;
		}

		int previewHeight = this.previewBottom - this.previewTop;
		int baseSize = (int) (previewHeight / 3.25f);
		int previewSize = Math.max(25, Math.min(300, (int) (baseSize * this.previewZoom)));

		// Full 360-degree rotation: Pitch (vertical tilt) + Yaw (horizontal orbit)
		Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
		rotation.rotateX((float) Math.toRadians(this.previewRotationPitch));
		rotation.rotateY((float) Math.toRadians(this.previewRotationYaw));

		Vector3f offset = new Vector3f(0.0F, state.height / 2.0F - 0.05F, 0.0F);

		context.addEntity(
				state,
				(float) previewSize,
				offset,
				rotation,
				new Quaternionf(),
				this.previewLeft + 2,
				this.previewTop + 2,
				this.previewRight - 2,
				this.previewBottom - 2
		);
	}

	private PlayerEntityRenderState getOrCreateRenderState(float delta) {
		PlayerEntityRenderState state = null;

		if (this.client != null && this.client.player != null) {
			try {
				var renderer = this.client.getEntityRenderDispatcher().getRenderer(this.client.player);
				if (renderer != null) {
					state = (PlayerEntityRenderState) renderer.getAndUpdateRenderState(this.client.player, delta);
				}
			} catch (Exception ignored) {
				state = null;
			}
		}

		if (state == null) {
			state = new PlayerEntityRenderState();
			SkinTextures skin = null;
			try {
				if (this.client != null && this.client.getGameProfile() != null) {
					skin = this.client.getSkinProvider().supplySkinTextures(this.client.getGameProfile(), true).get();
				}
			} catch (Exception ignored) {
			}
			if (skin == null) {
				skin = DefaultSkinHelper.getSteve();
			}
			state.skinTextures = skin;
			state.width = 0.6f;
			state.height = 1.8f;
			state.baseScale = 1.0f;
			state.standingEyeHeight = 1.62f;
			state.hatVisible = true;
			state.jacketVisible = true;
			state.leftPantsLegVisible = true;
			state.rightPantsLegVisible = true;
			state.leftSleeveVisible = true;
			state.rightSleeveVisible = true;
			state.leftArmPose = BipedEntityModel.ArmPose.EMPTY;
			state.rightArmPose = BipedEntityModel.ArmPose.EMPTY;
			state.preferredArm = Arm.RIGHT;
		}

		// Ensure age advances smoothly in real time even when singleplayer is paused in GUI
		state.age = (System.currentTimeMillis() % 100000000L) / 50.0f;

		// Stable preview pose
		state.bodyYaw = 180.0f;
		state.relativeHeadYaw = 0.0f;
		state.pitch = 0.0f;
		state.light = 0x00F000F0;
		state.shadowPieces.clear();
		state.outlineColor = 0;
		return state;
	}

	@Override
	public boolean mouseClicked(Click click, boolean bl) {
		if (click.x() >= this.previewLeft && click.x() <= this.previewRight
				&& click.y() >= this.previewTop && click.y() <= this.previewBottom) {
			if (bl) { // double click resets zoom and orbit
				this.previewZoom = 1.0f;
				this.previewRotationYaw = 0.0f;
				this.previewRotationPitch = 0.0f;
				return true;
			}
			this.draggingPreview = true;
			this.lastMouseX = click.x();
			this.lastMouseY = click.y();
			return true;
		}

		return super.mouseClicked(click, bl);
	}

	@Override
	public boolean mouseReleased(Click click) {
		this.draggingPreview = false;
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseDragged(Click click, double deltaX, double deltaY) {
		if (this.draggingPreview) {
			// Responsive, smooth rotation sensitivity (1.35f yaw, 0.90f pitch)
			this.previewRotationYaw += (float) (click.x() - this.lastMouseX) * 1.35f;
			this.previewRotationPitch = Math.max(-85.0f, Math.min(85.0f, this.previewRotationPitch + (float) (click.y() - this.lastMouseY) * 0.90f));
			this.lastMouseX = click.x();
			this.lastMouseY = click.y();
			return true;
		}
		return super.mouseDragged(click, deltaX, deltaY);
	}
	//?} else {
	/*
	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		// Prevent super.render() from triggering unwanted blur / darkening over UI text on <=1.21.4
	}

	private void renderPlayerPreview(DrawContext context, float delta) {
		int previewWidth = this.previewRight - this.previewLeft;
		int previewHeight = this.previewBottom - this.previewTop;
		int centerX = this.previewLeft + previewWidth / 2;
		int centerY = this.previewTop + previewHeight / 2;
		int baseSize = (int) (previewHeight / 2.35f);
		int size = Math.max(25, Math.min(300, (int) (baseSize * this.previewZoom)));

		Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
		rotation.rotateX((float) Math.toRadians(this.previewRotationPitch));
		rotation.rotateY((float) Math.toRadians(this.previewRotationYaw));

		context.enableScissor(this.previewLeft + 2, this.previewTop + 2, this.previewRight - 2, this.previewBottom - 2);
		try {
			if (this.client != null && this.client.player != null) {
				int feetY = centerY + (int) (size * 0.78f);
				net.minecraft.client.gui.screen.ingame.InventoryScreen.drawEntity(
						context,
						(float) centerX,
						(float) feetY,
						(float) size,
						new Vector3f(0.0F, 0.0F, 0.0F),
						rotation,
						new Quaternionf(),
						this.client.player
				);
			} else if (this.client != null) {
				net.minecraft.client.util.SkinTextures skin = null;
				try {
					skin = this.client.getSkinProvider().getSkinTextures(this.client.getGameProfile());
				} catch (Throwable ignored) {}
				Identifier skinTex = (skin != null && skin.texture() != null) ? skin.texture() : net.minecraft.client.util.DefaultSkinHelper.getTexture();
				boolean slim = skin != null && "slim".equals(skin.model().getName());
				var layer = slim ? net.minecraft.client.render.entity.model.EntityModelLayers.PLAYER_SLIM : net.minecraft.client.render.entity.model.EntityModelLayers.PLAYER;
				var part = this.client.getEntityModelLoader().getModelPart(layer);
				var dummyModel = new net.minecraft.client.render.entity.model.PlayerEntityModel<>(part, slim);

				// Enable outer 3D layers and sync transformations
				dummyModel.setVisible(true);
				dummyModel.hat.copyTransform(dummyModel.head);
				dummyModel.jacket.copyTransform(dummyModel.body);
				dummyModel.leftSleeve.copyTransform(dummyModel.leftArm);
				dummyModel.rightSleeve.copyTransform(dummyModel.rightArm);
				dummyModel.leftPants.copyTransform(dummyModel.leftLeg);
				dummyModel.rightPants.copyTransform(dummyModel.rightLeg);

				// Natural stance with subtle breathing
				float age = (System.currentTimeMillis() % 100000000L) / 50.0F;
				dummyModel.leftArm.roll = -0.06F;
				dummyModel.rightArm.roll = 0.06F;
				dummyModel.leftArm.pitch = (float) Math.cos(age * 0.06F) * 0.04F;
				dummyModel.rightArm.pitch = -(float) Math.cos(age * 0.06F) * 0.04F;
				dummyModel.head.pitch = 0.0F;
				dummyModel.head.yaw = 0.0F;

				net.minecraft.client.util.math.MatrixStack matrices = context.getMatrices();
				matrices.push();
				matrices.translate(centerX, centerY, 150.0);
				matrices.scale(size, size, -size);
				matrices.multiply(rotation);
				matrices.scale(-1.0F, -1.0F, 1.0F);
				matrices.translate(0.0F, -0.75F, 0.0F);

				net.minecraft.client.render.DiffuseLighting.enableGuiDepthLighting();

				net.minecraft.client.render.VertexConsumer vc = context.getVertexConsumers().getBuffer(net.minecraft.client.render.RenderLayer.getEntityTranslucent(skinTex));
				dummyModel.head.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.hat.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.body.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.jacket.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.leftArm.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.leftSleeve.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.rightArm.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.rightSleeve.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.leftLeg.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.leftPants.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.rightLeg.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
				dummyModel.rightPants.render(matrices, vc, 0x00F000F0, net.minecraft.client.render.OverlayTexture.DEFAULT_UV);

				for (io.github.itsarcn.cozmetics.cosmetic.CosmeticCategory category : io.github.itsarcn.cozmetics.cosmetic.CosmeticCategory.values()) {
					io.github.itsarcn.cozmetics.cosmetic.Cosmetic cosmetic = io.github.itsarcn.cozmetics.client.cosmetic.ClientCosmeticManager.getInstance().getEquipped(category);
					if (cosmetic != null && io.github.itsarcn.cozmetics.client.cosmetic.ClientCosmeticManager.getInstance().isCosmeticVisible(cosmetic.getId())) {
						var renderer = io.github.itsarcn.cozmetics.client.render.dynamic.CosmeticRenderManager.getInstance().getRenderer(cosmetic);
						renderer.renderCosmetic(matrices, context.getVertexConsumers(), null, 0x00F000F0, null, dummyModel);
					}
				}
				context.getVertexConsumers().draw();
				net.minecraft.client.render.DiffuseLighting.disableGuiDepthLighting();
				matrices.pop();
			}
		} finally {
			context.disableScissor();
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (mouseX >= this.previewLeft && mouseX <= this.previewRight
				&& mouseY >= this.previewTop && mouseY <= this.previewBottom) {
			if (button == 0) {
				this.draggingPreview = true;
				this.lastMouseX = mouseX;
				this.lastMouseY = mouseY;
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		this.draggingPreview = false;
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		if (this.draggingPreview) {
			this.previewRotationYaw += (float) (mouseX - this.lastMouseX) * 1.35f;
			this.previewRotationPitch = Math.max(-85.0f, Math.min(85.0f, this.previewRotationPitch + (float) (mouseY - this.lastMouseY) * 0.90f));
			this.lastMouseX = mouseX;
			this.lastMouseY = mouseY;
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
	}
	*///?}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (mouseX >= this.previewLeft && mouseX <= this.previewRight
				&& mouseY >= this.previewTop && mouseY <= this.previewBottom) {
			this.previewZoom = (float) Math.max(0.35, Math.min(4.5, this.previewZoom + verticalAmount * 0.12));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	/**
	 * Compact list widget displaying currently equipped cosmetics with direct toggles & thumbnails.
	 */
	public class EquippedCosmeticListWidget extends AlwaysSelectedEntryListWidget<EquippedCosmeticListWidget.Entry> {
		public EquippedCosmeticListWidget(MinecraftClient client, int width, int height, int y, int itemHeight) {
			super(client, width, height, y, itemHeight);
		}

		@Override
		public int getRowLeft() {
			return this.getX() + 2;
		}

		@Override
		public int getRowWidth() {
			return Math.max(80, this.getWidth() - 10);
		}

		@Override
		protected int getScrollbarX() {
			return this.getX() + this.getWidth() - 6;
		}

		public void refresh() {
			clearEntries();
			List<Cosmetic> equipped = ClientCosmeticManager.getInstance().getAllEquipped();
			for (Cosmetic cosmetic : equipped) {
				addEntry(new Entry(cosmetic));
			}
		}

		public class Entry extends AlwaysSelectedEntryListWidget.Entry<Entry> {
			private final Cosmetic cosmetic;

			public Entry(Cosmetic cosmetic) {
				this.cosmetic = cosmetic;
				Optional<CatalogItem> catalogItem = CosmeticCatalogManager.getInstance().getItem(cosmetic.getId());
				catalogItem.ifPresent(item -> CosmeticAssetDownloader.getInstance().loadThumbnailAsync(item));
			}

			@Override
			public Text getNarration() {
				return Text.literal(this.cosmetic.getName());
			}

			//? if >=1.21.10 {
			@Override
			public void render(DrawContext context, int y, int x, boolean hovered, float tickProgress) {
				int entryX = getX();
				int entryY = getY();
				int entryWidth = getWidth();
				int entryHeight = getHeight();
			//?} else {
			/*@Override
			public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float tickProgress) {
				int entryX = x;
				int entryY = y;
			*///?}

				boolean isSelected = EquippedCosmeticListWidget.this.getSelectedOrNull() == this;
				boolean isVisible = ClientCosmeticManager.getInstance().isCosmeticVisible(this.cosmetic.getId());

				// Row hover and active highlights
				if (isSelected) {
					context.fill(entryX, entryY, entryX + entryWidth, entryY + entryHeight, 0x40335577);
				} else if (hovered) {
					context.fill(entryX, entryY, entryX + entryWidth, entryY + entryHeight, 0x25FFFFFF);
				}

				// 1. Interactive Checkbox at [entryX + 4, entryY + 8], size 14x14
				int checkX = entryX + 4;
				int checkY = entryY + 8;
				int checkSize = 14;

				context.fill(checkX, checkY, checkX + checkSize, checkY + checkSize, isVisible ? 0xFF1E5E22 : 0xFF242424);
				drawStroke(context, checkX, checkY, checkSize, checkSize, isVisible ? 0xFF44FF44 : 0xFF555555);
				if (isVisible) {
					context.drawCenteredTextWithShadow(textRenderer, Text.literal("✔"), checkX + 7, checkY + 3, 0xFF44FF44);
				} else {
					context.drawCenteredTextWithShadow(textRenderer, Text.literal("—"), checkX + 7, checkY + 3, 0xFF777777);
				}

				// 2. 2D Thumbnail box from backend at [entryX + 22, entryY + 4], size 24x24
				int thumbX = entryX + 22;
				int thumbY = entryY + 4;
				int thumbSize = 24;

				context.fill(thumbX, thumbY, thumbX + thumbSize, thumbY + thumbSize, 0x66111111);
				drawStroke(context, thumbX, thumbY, thumbSize, thumbSize, isVisible ? 0x8855FF55 : 0x44888888);

				Identifier thumbId = Identifier.of(this.cosmetic.getId().getNamespace(), "textures/thumbnails/" + this.cosmetic.getId().getPath());
				if (CosmeticTextureManager.getInstance().hasTexture(thumbId)) {
					Identifier activeThumb = CosmeticTextureManager.getInstance().getTexturePath(thumbId, System.currentTimeMillis());
					//? if >=1.21.10 {
					context.drawTexture(
							RenderPipelines.GUI_TEXTURED,
							activeThumb,
							thumbX + 1,
							thumbY + 1,
							0.0F,
							0.0F,
							thumbSize - 2,
							thumbSize - 2,
							thumbSize - 2,
							thumbSize - 2
					);
					//?} else {
					/*context.drawTexture(
							activeThumb,
							thumbX + 1,
							thumbY + 1,
							0.0F,
							0.0F,
							thumbSize - 2,
							thumbSize - 2,
							thumbSize - 2,
							thumbSize - 2
					);*///?}
				} else {
					context.drawCenteredTextWithShadow(textRenderer, Text.literal("§8..."), thumbX + thumbSize / 2, thumbY + thumbSize / 2 - 4, 0xFF666666);
				}

				// 3. Dedicated "Solo" Button at far right
				int soloW = 32;
				int soloH = 16;
				int soloX = entryX + entryWidth - soloW - 4;
				int soloY = entryY + 8;

				context.fill(soloX, soloY, soloX + soloW, soloY + soloH, 0xAA223344);
				drawStroke(context, soloX, soloY, soloW, soloH, 0xAA5588AA);
				context.drawCenteredTextWithShadow(textRenderer, Text.literal("Solo"), soloX + soloW / 2, soloY + 4, 0xFF99CCEE);

				// 4. Cosmetic Name beside thumbnail (safely trimmed before Solo button)
				int textX = thumbX + thumbSize + 6;
				int maxTextW = Math.max(20, soloX - textX - 4);
				String displayName = this.cosmetic.getName();
				if (textRenderer.getWidth(displayName) > maxTextW) {
					displayName = textRenderer.trimToWidth(displayName, Math.max(10, maxTextW - 6)) + "...";
				}
				context.drawTextWithShadow(
						textRenderer,
						Text.literal(displayName),
						textX,
						entryY + 4,
						isVisible ? 0xFFFFFFFF : 0xFF888888
				);

				// 5. Category tag + Visibility indicator (safely trimmed)
				String status = isVisible ? "§a● Shown" : "§c○ Hidden";
				String categoryTag = "§7[" + this.cosmetic.getCategory().getDisplayName() + "] ";
				String statusLine = categoryTag + status;
				if (textRenderer.getWidth(statusLine) > maxTextW) {
					statusLine = textRenderer.getWidth(status) <= maxTextW ? status : (isVisible ? "§a●" : "§c○");
				}
				context.drawTextWithShadow(
						textRenderer,
						Text.literal(statusLine),
						textX,
						entryY + 16,
						isVisible ? 0xFFAAAAAA : 0xFF666666
				);
			}

			//? if >=1.21.10 {
			@Override
			public boolean mouseClicked(Click click, boolean bl) {
				int entryX = getX();
				int entryY = getY();
				int entryWidth = getWidth();
				int soloW = 32;
				int soloH = 16;
				int soloX = entryX + entryWidth - soloW - 4;
				int soloY = entryY + 8;

				// If clicked Solo button or double-clicked the row -> Solo this cosmetic!
				if (bl || (click.x() >= soloX && click.x() <= soloX + soloW
						&& click.y() >= soloY && click.y() <= soloY + soloH)) {
					ClientCosmeticManager.getInstance().solo(this.cosmetic.getId());
					EquippedCosmeticListWidget.this.setSelected(this);
					return true;
				}

				// Otherwise, clicking ANYWHERE on the row (checkbox, icon, text) toggles visibility directly!
				ClientCosmeticManager.getInstance().toggleCosmeticVisible(this.cosmetic.getId());
				EquippedCosmeticListWidget.this.setSelected(this);
				return true;
			}
			//?} else {
			/*
			@Override
			public boolean mouseClicked(double mouseX, double mouseY, int button) {
				int index = EquippedCosmeticListWidget.this.children().indexOf(this);
				int entryX = EquippedCosmeticListWidget.this.getRowLeft();
				int entryY = EquippedCosmeticListWidget.this.getRowTop(index);
				int entryWidth = EquippedCosmeticListWidget.this.getRowWidth();
				int soloW = 32;
				int soloH = 16;
				int soloX = entryX + entryWidth - soloW - 4;
				int soloY = entryY + 8;

				if (mouseX >= soloX && mouseX <= soloX + soloW && mouseY >= soloY && mouseY <= soloY + soloH) {
					ClientCosmeticManager.getInstance().solo(this.cosmetic.getId());
					EquippedCosmeticListWidget.this.setSelected(this);
					return true;
				}

				ClientCosmeticManager.getInstance().toggleCosmeticVisible(this.cosmetic.getId());
				EquippedCosmeticListWidget.this.setSelected(this);
				return true;
			}
			*///?}
		}
	}
}
//?}
