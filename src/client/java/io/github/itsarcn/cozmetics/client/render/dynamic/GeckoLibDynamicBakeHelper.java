package io.github.itsarcn.cozmetics.client.render.dynamic;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.itsarcn.cozmetics.Cozmetics;
//? if >=26.1 {
/*import com.geckolib.cache.BakedAnimationCache;
import com.geckolib.cache.BakedModelCache;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import net.minecraft.resources.Identifier;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;*/
//?} else if =1.21.11 {
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.GeckoLibResources;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
//?} else if <=1.21.10 && >=1.21.5 {
/*import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.GeckoLibResources;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;*/
//?} else if <=1.21.4 {
/*import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;*/
//?}

/**
 * Utility helper to dynamically bake in-memory geometry and animations
 * into GeckoLib's runtime cache without restarting the client.
 */
public final class GeckoLibDynamicBakeHelper {

	private GeckoLibDynamicBakeHelper() {}

	public static boolean hasBakedModel(Identifier modelId) {
		try {
			//? if >=26.1 {
			/*return GeckoLibResources.getBakedModels() != null
					&& GeckoLibResources.getBakedModels().cache() != null
					&& GeckoLibResources.getBakedModels().cache().containsKey(modelId);*/
			//?} else if =1.21.11 {
			return GeckoLibResources.getBakedModels() != null
					&& GeckoLibResources.getBakedModels().cache() != null
					&& GeckoLibResources.getBakedModels().cache().containsKey(modelId);
			//?} else if <=1.21.10 && >=1.21.5 {
			/*return GeckoLibResources.getBakedModels() != null
					&& GeckoLibResources.getBakedModels().containsKey(modelId);*/
			//?} else if <=1.21.4 {
			/*return GeckoLibCache.getBakedModels() != null
					&& GeckoLibCache.getBakedModels().containsKey(modelId);*/
			//?}
		} catch (Throwable t) {
			return false;
		}
	}

	/**
	 * Clones and normalizes geometry JSON so 0-thickness flat quads render as a single
	 * double-sided face (with entityCutoutNoCull) instead of coplanar front+back Z-fighting
	 * or showing an unpainted back face.
	 */
	private static JsonObject normalizeFlatQuads(JsonObject src) {
		JsonObject copy = src.deepCopy();
		JsonArray geoList = null;
		if (copy.has("minecraft:geometry") && copy.get("minecraft:geometry").isJsonArray()) {
			geoList = copy.getAsJsonArray("minecraft:geometry");
		}
		if (geoList != null) {
			for (JsonElement gEl : geoList) {
				if (gEl.isJsonObject()) normalizeGeoBones(gEl.getAsJsonObject());
			}
		} else {
			for (var entry : copy.entrySet()) {
				if (entry.getKey().startsWith("geometry.") && entry.getValue().isJsonObject()) {
					normalizeGeoBones(entry.getValue().getAsJsonObject());
				}
			}
		}
		return copy;
	}

	private static void normalizeGeoBones(JsonObject geo) {
		if (!geo.has("bones") || !geo.get("bones").isJsonArray()) return;
		for (JsonElement bEl : geo.getAsJsonArray("bones")) {
			if (!bEl.isJsonObject()) continue;
			JsonObject bone = bEl.getAsJsonObject();
			if (!bone.has("cubes") || !bone.get("cubes").isJsonArray()) continue;
			for (JsonElement cEl : bone.getAsJsonArray("cubes")) {
				if (!cEl.isJsonObject()) continue;
				JsonObject cube = cEl.getAsJsonObject();
				if (!cube.has("size") || !cube.get("size").isJsonArray()) continue;
				JsonArray sz = cube.getAsJsonArray("size");
				if (sz.size() < 3) continue;

				double sx = sz.get(0).getAsDouble();
				double sy = sz.get(1).getAsDouble();
				double szVal = sz.get(2).getAsDouble();
				boolean zeroX = Math.abs(sx) < 0.001;
				boolean zeroY = Math.abs(sy) < 0.001;
				boolean zeroZ = Math.abs(szVal) < 0.001;
				if (!zeroX && !zeroY && !zeroZ) continue;

				JsonElement uvEl = cube.get("uv");
				if (uvEl == null || uvEl.isJsonNull()) continue;

				if (uvEl.isJsonArray()) {
					// Convert box_uv on 0-thickness cube into a single painted face using exact
					// Bedrock box_uv offsets so opposite faces don't Z-fight or sample atlas padding.
					JsonArray uvArr = uvEl.getAsJsonArray();
					if (uvArr.size() < 2) continue;
					double u = uvArr.get(0).getAsDouble();
					double v = uvArr.get(1).getAsDouble();
					String primaryFace = zeroZ ? "north" : (zeroX ? "east" : "up");
					double faceU = zeroY ? (u + szVal) : u;
					double faceV = zeroX ? (v + szVal) : v;
					double uvW = zeroZ ? sx : (zeroX ? szVal : sx);
					double uvH = zeroZ ? sy : (zeroX ? sy : szVal);

					JsonObject faceObj = new JsonObject();
					JsonArray fUv = new JsonArray();
					fUv.add(faceU);
					fUv.add(faceV);
					JsonArray fSize = new JsonArray();
					fSize.add(uvW);
					fSize.add(uvH);
					faceObj.add("uv", fUv);
					faceObj.add("uv_size", fSize);

					JsonObject perFace = new JsonObject();
					perFace.add(primaryFace, faceObj);
					cube.add("uv", perFace);
				} else if (uvEl.isJsonObject()) {
					// On 0-thickness per-face UV cubes, keep ALL faces (artists often paint only south/west/down
					// with transparent north/east/up) and separate them by 0.004 px to stop Z-fighting cleanly.
					int axis = zeroZ ? 2 : (zeroX ? 0 : 1);
					sz.set(axis, new com.google.gson.JsonPrimitive(0.004));
					if (cube.has("origin") && cube.get("origin").isJsonArray()) {
						JsonArray orig = cube.getAsJsonArray("origin");
						if (orig.size() >= 3) {
							orig.set(axis, new com.google.gson.JsonPrimitive(orig.get(axis).getAsDouble() - 0.002));
						}
					}
				}
			}
		}
	}

	//? if >=26.1 {
	/*private static synchronized void putBakedModel(Identifier modelId, BakedGeoModel baked) throws ReflectiveOperationException {
		BakedModelCache current = GeckoLibResources.getBakedModels();
		Map<Identifier, BakedGeoModel> cache = current != null ? current.cache() : null;
		if (cache != null) {
			try {
				cache.put(modelId, baked);
				return;
			} catch (UnsupportedOperationException ignored) {
				// GeckoLib 5.5.5+ stores an unmodifiable map after resource reload
			}
		}
		Map<Identifier, BakedGeoModel> mutable = cache != null ? new ConcurrentHashMap<>(cache) : new ConcurrentHashMap<>();
		mutable.put(modelId, baked);
		Field modelsField = GeckoLibResources.class.getDeclaredField("MODELS");
		modelsField.setAccessible(true);
		modelsField.set(null, new BakedModelCache(mutable));
	}

	private static synchronized void putBakedAnimations(Identifier animId, BakedAnimations baked) throws ReflectiveOperationException {
		BakedAnimationCache current = GeckoLibResources.getBakedAnimations();
		Map<Identifier, BakedAnimations> cache = current != null ? current.cache() : null;
		if (cache != null) {
			try {
				cache.put(animId, baked);
				return;
			} catch (UnsupportedOperationException ignored) {
				// GeckoLib 5.5.5+ stores an unmodifiable map after resource reload
			}
		}
		Map<Identifier, BakedAnimations> mutable = cache != null ? new ConcurrentHashMap<>(cache) : new ConcurrentHashMap<>();
		mutable.put(animId, baked);
		Field animationsField = GeckoLibResources.class.getDeclaredField("ANIMATIONS");
		animationsField.setAccessible(true);
		animationsField.set(null, new BakedAnimationCache(mutable));
	}*/
	//?}

	public static void bakeModel(Identifier modelId, JsonObject geometryJson) {
		try {
			JsonObject normalized = normalizeFlatQuads(geometryJson);
			//? if >=26.1 {
			/*var baked = new GeckoLibGsonLoader().bakeGeckoLibModelFile(modelId, normalized);
			putBakedModel(modelId, baked);*/
			//?} else if =1.21.11 {
			if (GeckoLibResources.getBakedModels() == null || GeckoLibResources.getBakedModels().cache() == null) {
				return;
			}
			Model model = GeckoLibResources.GSON.fromJson(normalized, Model.class);
			BakedGeoModel baked = BakedModelFactory.getForNamespace(modelId.getNamespace()).constructGeoModel(GeometryTree.fromModel(model));
			GeckoLibResources.getBakedModels().cache().put(modelId, baked);
			//?} else if <=1.21.10 && >=1.21.5 {
			/*if (GeckoLibResources.getBakedModels() == null) {
				return;
			}
			Model model = KeyFramesAdapter.GEO_GSON.fromJson(normalized, Model.class);
			BakedGeoModel baked = BakedModelFactory.getForNamespace(modelId.getNamespace()).constructGeoModel(GeometryTree.fromModel(model));
			GeckoLibResources.getBakedModels().put(modelId, baked);
			*///?} else if <=1.21.4 {
			/*if (GeckoLibCache.getBakedModels() == null) {
				return;
			}
			Model model = KeyFramesAdapter.GEO_GSON.fromJson(normalized, Model.class);
			BakedGeoModel baked = BakedModelFactory.getForNamespace(modelId.getNamespace()).constructGeoModel(GeometryTree.fromModel(model));
			GeckoLibCache.getBakedModels().put(modelId, baked);
			*///?}
			Cozmetics.LOGGER.info("Dynamically baked GeckoLib model for '{}'", modelId);
		} catch (Throwable t) {
			Cozmetics.LOGGER.warn("Could not bake dynamic GeckoLib model '{}': {}: {}", modelId, t.getClass().getSimpleName(), t.getMessage());
		}
	}

	public static void bakeAnimations(Identifier animId, JsonObject animationJson) {
		try {
			var animsObj = animationJson.has("animations") ? animationJson.getAsJsonObject("animations") : animationJson;
			//? if >=26.1 {
			/*var baked = new GeckoLibGsonLoader().bakeGeckoLibAnimationsFile(animId, animationJson, MathParser.create());
			putBakedAnimations(animId, baked);*/
			//?} else if =1.21.11 {
			if (GeckoLibResources.getBakedAnimations() == null || GeckoLibResources.getBakedAnimations().cache() == null) {
				return;
			}
			BakedAnimations baked = GeckoLibResources.GSON.fromJson(animsObj, BakedAnimations.class);
			GeckoLibResources.getBakedAnimations().cache().put(animId, baked);
			//?} else if <=1.21.10 && >=1.21.5 {
			/*if (GeckoLibResources.getBakedAnimations() == null) {
				return;
			}
			BakedAnimations baked = KeyFramesAdapter.GEO_GSON.fromJson(animsObj, BakedAnimations.class);
			GeckoLibResources.getBakedAnimations().put(animId, baked);
			*///?} else if <=1.21.4 {
			/*if (GeckoLibCache.getBakedAnimations() == null) {
				return;
			}
			BakedAnimations baked = KeyFramesAdapter.GEO_GSON.fromJson(animsObj, BakedAnimations.class);
			GeckoLibCache.getBakedAnimations().put(animId, baked);
			GeckoLibCache.getBakedAnimations().put(Identifier.of(animId.getNamespace(), "animations/" + animId.getPath() + ".animation.json"), baked);
			*///?}
			Cozmetics.LOGGER.info("Dynamically baked GeckoLib animations for '{}'", animId);
		} catch (Throwable t) {
			Cozmetics.LOGGER.warn("Could not bake dynamic GeckoLib animations '{}': {}: {}", animId, t.getClass().getSimpleName(), t.getMessage());
		}
	}
}
