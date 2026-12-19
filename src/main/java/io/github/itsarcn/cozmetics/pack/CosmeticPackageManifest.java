package io.github.itsarcn.cozmetics.pack;

import io.github.itsarcn.cozmetics.Cozmetics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.itsarcn.cozmetics.cosmetic.AttachmentSlot;
import io.github.itsarcn.cozmetics.cosmetic.AttachmentTransform;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticCategory;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;*/
//?} else {
import net.minecraft.util.Identifier;
//?}
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Manifest definition contained inside a cosmetic ZIP package (manifest.json).
 *
 * Defines the package ID, version, paths to model/texture/animation files within the ZIP,
 * attachment slot, and rendering transforms.
 *
 * Notice: Presentation metadata like name, category, and thumbnail URL are decoupled
 * and managed by the remote catalogue metadata, so changing cosmetic display names
 * or thumbnails does not require re-downloading or modifying this package.
 */
public record CosmeticPackageManifest(
		Identifier id,
		String version,
		String modelPath,
		String texturePath,
		int textureFrames,
		int textureFrameDurationMs,
		@Nullable String animationPath,
		@Nullable String idleAnimationName,
		AttachmentSlot slot,
		AttachmentTransform transform
) {
	public CosmeticPackageManifest(
			Identifier id,
			String version,
			String modelPath,
			String texturePath,
			@Nullable String animationPath,
			@Nullable String idleAnimationName,
			AttachmentSlot slot,
			AttachmentTransform transform
	) {
		this(id, version, modelPath, texturePath, 1, 100, animationPath, idleAnimationName, slot, transform);
	}

	public static CosmeticPackageManifest parse(String jsonString) {
		JsonObject json = JsonParser.parseString(jsonString).getAsJsonObject();
		return parseJson(json);
	}

	public static CosmeticPackageManifest parse(InputStream inputStream) {
		JsonObject json = JsonParser.parseReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8)).getAsJsonObject();
		return parseJson(json);
	}

	public static CosmeticPackageManifest parseJson(JsonObject json) {
		String idStr = json.has("id") ? json.get("id").getAsString() : "";
		if (idStr.isBlank()) {
			throw new IllegalArgumentException("Manifest missing required 'id' field");
		}
		Identifier id = idStr.contains(":") ? Cozmetics.parseId(idStr) : Cozmetics.idOf("cozmetics", idStr);

		String version = json.has("version") ? json.get("version").getAsString() : "1.0.0";

		String modelPath = json.has("model") ? json.get("model").getAsString() : "";
		if (modelPath.isBlank()) {
			throw new IllegalArgumentException("Manifest missing required 'model' field");
		}

		String texturePath = json.has("texture") ? json.get("texture").getAsString() : "";
		if (texturePath.isBlank()) {
			throw new IllegalArgumentException("Manifest missing required 'texture' field");
		}

		int textureFrames = json.has("texture_frames") ? Math.max(1, json.get("texture_frames").getAsInt()) : 1;
		int textureFrameDurationMs = json.has("texture_frame_duration_ms")
				? Math.max(20, json.get("texture_frame_duration_ms").getAsInt()) : 100;

		String animationPath = json.has("animation") && !json.get("animation").isJsonNull()
				? json.get("animation").getAsString() : null;

		String idleAnim = json.has("idle_animation") && !json.get("idle_animation").isJsonNull()
				? json.get("idle_animation").getAsString() : null;

		AttachmentSlot slot = AttachmentSlot.BODY;
		if (json.has("slot") && !json.get("slot").isJsonNull()) {
			try {
				slot = AttachmentSlot.valueOf(json.get("slot").getAsString().toUpperCase());
			} catch (IllegalArgumentException ignored) {
			}
		}

		AttachmentTransform transform = AttachmentTransform.DEFAULT;
		if (json.has("transform") && json.get("transform").isJsonObject()) {
			JsonObject t = json.getAsJsonObject("transform");
			float translateY = t.has("translate_y") ? t.get("translate_y").getAsFloat() : 0.0f;
			float translateZ = t.has("translate_z") ? t.get("translate_z").getAsFloat() : 0.0f;
			float scale = t.has("scale") ? t.get("scale").getAsFloat() : 1.0f;
			boolean staticLighting = t.has("static_lighting") && t.get("static_lighting").getAsBoolean();
			boolean floating = t.has("floating") && t.get("floating").getAsBoolean();
			transform = new AttachmentTransform(translateY, translateZ, scale, staticLighting, floating);
		}

		return new CosmeticPackageManifest(
				id,
				version,
				modelPath,
				texturePath,
				textureFrames,
				textureFrameDurationMs,
				animationPath,
				idleAnim,
				slot,
				transform
		);
	}

	public JsonObject toJson() {
		JsonObject json = new JsonObject();
		json.addProperty("id", id.toString());
		json.addProperty("version", version);
		json.addProperty("model", modelPath);
		json.addProperty("texture", texturePath);
		if (textureFrames > 1) {
			json.addProperty("texture_frames", textureFrames);
			json.addProperty("texture_frame_duration_ms", textureFrameDurationMs);
		}
		if (animationPath != null) {
			json.addProperty("animation", animationPath);
		}
		if (idleAnimationName != null) {
			json.addProperty("idle_animation", idleAnimationName);
		}
		json.addProperty("slot", slot.name());

		JsonObject t = new JsonObject();
		t.addProperty("translate_y", transform.translateY());
		if (transform.translateZ() != 0.0f) {
			t.addProperty("translate_z", transform.translateZ());
		}
		t.addProperty("scale", transform.scale());
		t.addProperty("static_lighting", transform.staticLighting());
		if (transform.floating()) {
			t.addProperty("floating", true);
		}
		json.add("transform", t);

		return json;
	}
}
