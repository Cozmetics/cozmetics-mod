package io.github.itsarcn.cozmetics.client.render;

//? if >=26.1 {
/*import io.github.itsarcn.cozmetics.cosmetic.Cosmetic;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.HumanoidArm;

public class IsolatedCosmeticRenderState extends AvatarRenderState {
	private final Cosmetic cosmetic;
	private final boolean thumbnail;

	public IsolatedCosmeticRenderState(Cosmetic cosmetic) {
		this(cosmetic, false);
	}

	public IsolatedCosmeticRenderState(Cosmetic cosmetic, boolean thumbnail) {
		super();
		this.cosmetic = cosmetic;
		this.thumbnail = thumbnail;

		this.isInvisible = true;
		this.isInvisibleToPlayer = true;
		this.showHat = false;
		this.showJacket = false;
		this.showLeftPants = false;
		this.showRightPants = false;
		this.showLeftSleeve = false;
		this.showRightSleeve = false;

		this.skin = DefaultPlayerSkin.getDefaultSkin();
		this.boundingBoxWidth = 0.6f;
		this.boundingBoxHeight = 1.8f;
		this.scale = 1.0f;
		this.eyeHeight = 1.62f;
		this.leftArmPose = HumanoidModel.ArmPose.EMPTY;
		this.rightArmPose = HumanoidModel.ArmPose.EMPTY;
		this.mainArm = HumanoidArm.RIGHT;

		this.id = thumbnail
				? -100000 - Math.abs(cosmetic.getId().hashCode() % 100000)
				: 100000 + Math.abs(cosmetic.getId().hashCode() % 100000);

		this.ageInTicks = thumbnail ? 0.0f : (System.currentTimeMillis() % 100000000L) / 50.0f;
		this.bodyRot = 180.0f;
		this.yRot = 0.0f;
		this.xRot = 0.0f;
		this.lightCoords = 0x00F000F0;
		this.shadowPieces.clear();
		this.shadowRadius = 0.0f;
		this.nameTag = null;
	}

	public Cosmetic getCosmetic() {
		return this.cosmetic;
	}

	public boolean isThumbnail() {
		return this.thumbnail;
	}

	public org.joml.Vector3f getIsolatedPreviewOffset() {
		return new org.joml.Vector3f(0.0F, 0.0F, 0.0F);
	}
}*/
//?} else if >1.21.4 {
import io.github.itsarcn.cozmetics.cosmetic.Cosmetic;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.util.Arm;

/**
 * Dedicated render state for rendering a cosmetic in isolation (without a player body).
 *
 * Configures invisibility flags so that Minecraft's living entity renderer skips the
 * player skin and body completely, rendering only the targeted cosmetic at viewport center.
 */
public class IsolatedCosmeticRenderState extends PlayerEntityRenderState {
	private final Cosmetic cosmetic;
	private final boolean thumbnail;

	public IsolatedCosmeticRenderState(Cosmetic cosmetic) {
		this(cosmetic, false);
	}

	public IsolatedCosmeticRenderState(Cosmetic cosmetic, boolean thumbnail) {
		super();
		this.cosmetic = cosmetic;
		this.thumbnail = thumbnail;

		// Set player model completely invisible
		this.invisible = true;
		this.invisibleToPlayer = true;
		this.hatVisible = false;
		this.jacketVisible = false;
		this.leftPantsLegVisible = false;
		this.rightPantsLegVisible = false;
		this.leftSleeveVisible = false;
		this.rightSleeveVisible = false;

		this.skinTextures = DefaultSkinHelper.getSteve();
		this.width = 0.6f;
		this.height = 1.8f;
		this.baseScale = 1.0f;
		this.standingEyeHeight = 1.62f;
		this.leftArmPose = BipedEntityModel.ArmPose.EMPTY;
		this.rightArmPose = BipedEntityModel.ArmPose.EMPTY;
		this.preferredArm = Arm.RIGHT;

		// Distinct entity render IDs so GeckoLib instances and animation controllers
		// never clash or reset timelines between thumbnails and sidebar preview
		this.id = thumbnail
				? -100000 - Math.abs(cosmetic.getId().hashCode() % 100000)
				: 100000 + Math.abs(cosmetic.getId().hashCode() % 100000);

		// Real-time animation progress (frozen at frame 0 for static thumbnails)
		this.age = thumbnail ? 0.0f : (System.currentTimeMillis() % 100000000L) / 50.0f;
		this.bodyYaw = 180.0f;
		this.relativeHeadYaw = 0.0f;
		this.pitch = 0.0f;
		this.light = 0x00F000F0;
		this.shadowPieces.clear();
		this.outlineColor = 0;
	}

	public Cosmetic getCosmetic() {
		return cosmetic;
	}

	public boolean isThumbnail() {
		return thumbnail;
	}

	/**
	 * Returns the model-space offset point that should be centered at the viewport center
	 * and used as the pivot for 3D orbital mouse rotation.
	 *
	 * Since the isolated renderer centers the cosmetic directly at (0, 0, 0), the offset
	 * is (0, 0, 0) so the orbital rotation pivots precisely around the cosmetic's center.
	 */
	public org.joml.Vector3f getIsolatedPreviewOffset() {
		return new org.joml.Vector3f(0.0F, 0.0F, 0.0F);
	}
}
//?}

