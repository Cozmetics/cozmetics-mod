package io.github.itsarcn.cozmetics.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.itsarcn.cozmetics.Cozmetics;
import io.github.itsarcn.cozmetics.catalog.CatalogItem;
import io.github.itsarcn.cozmetics.client.catalog.CosmeticCatalogManager;
import io.github.itsarcn.cozmetics.cosmetic.AttachmentSlot;
import io.github.itsarcn.cozmetics.cosmetic.AttachmentTransform;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticCategory;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticDefinition;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticRegistry;
import net.fabricmc.loader.api.FabricLoader;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;*/
//?} else {
import net.minecraft.util.Identifier;
//?}

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * High-performance, non-blocking HTTP networking client for Cozmetics mod.
 *
 * Handles live catalogue discovery, player equipment synchronization,
 * device linking, and bounded local disk caching.
 *
 * Network calls run exclusively on daemon worker threads and never block
 * the Minecraft render thread.
 */
public class HttpCosmeticsClient {
	public static final boolean USE_LOCALHOST = false;
	public static final String PRODUCTION_API_URL;
	public static final String LOCALHOST_API_URL;
	public static final String DEFAULT_API_BASE_URL;
	public static final String API_BASE_URL;

	static {
		PRODUCTION_API_URL = "https://cozmetics.arcn.online";
		LOCALHOST_API_URL = "http://localhost:3001";
		DEFAULT_API_BASE_URL = USE_LOCALHOST ? LOCALHOST_API_URL : PRODUCTION_API_URL;

		String configured = System.getProperty("cozmetics.api_url");
		if (configured == null || configured.isBlank()) {
			configured = System.getenv("COZMETICS_API_URL");
		}
		String resolved = (configured == null || configured.isBlank()) ? DEFAULT_API_BASE_URL : configured;
		API_BASE_URL = resolved.replaceAll("/+$", "");
	}

	private static HttpCosmeticsClient instance;

	private final String baseUrl;
	private final HttpClient httpClient;
	private final ExecutorService executor;
	private final Path cacheDir;

	// In-memory cache of player equipment: UUID -> Map<Category, Cosmetic ID>
	private final Map<UUID, Map<CosmeticCategory, String>> equippedCache = new ConcurrentHashMap<>();

	// Records
	public record DeviceLinkResponse(String code, int expiresInSeconds, String verificationUrl) {}

	public static synchronized HttpCosmeticsClient getInstance() {
		if (instance == null) {
			Path cache;
			try {
				cache = FabricLoader.getInstance().getGameDir().resolve(".cozmetics-cache");
			} catch (Throwable t) {
				cache = Path.of("build/tmp/cozmetics-cache");
			}

			instance = new HttpCosmeticsClient(API_BASE_URL, cache);
		}
		return instance;
	}

	/**
	 * Resolves a relative path or production URL against the active API base URL.
	 */
	public static String resolveUrl(String rawUrl) {
		if (rawUrl == null || rawUrl.isBlank()) {
			return rawUrl;
		}
		String activeBase = API_BASE_URL;
		if (instance != null) {
			activeBase = instance.getBaseUrl();
		}
		if (rawUrl.startsWith("/")) {
			return activeBase + rawUrl;
		}
		if (!activeBase.equals(PRODUCTION_API_URL)) {
			int schemeEnd = PRODUCTION_API_URL.indexOf("://");
			String prodHost = schemeEnd >= 0 ? PRODUCTION_API_URL.substring(schemeEnd + 3) : PRODUCTION_API_URL;
			int hostIdx = rawUrl.indexOf("://" + prodHost);
			if (hostIdx >= 0) {
				return activeBase + rawUrl.substring(hostIdx + 3 + prodHost.length());
			}
		}
		return rawUrl;
	}

	public HttpCosmeticsClient(String baseUrl, Path cacheDir) {
		this.baseUrl = baseUrl != null ? baseUrl.replaceAll("/+$", "") : DEFAULT_API_BASE_URL;
		this.cacheDir = cacheDir;
		try {
			Files.createDirectories(cacheDir);
		} catch (IOException ignored) {
		}

		this.executor = Executors.newFixedThreadPool(4, runnable -> {
			Thread thread = new Thread(runnable, "Cozmetics-Http-Worker");
			thread.setDaemon(true);
			return thread;
		});

		this.httpClient = HttpClient.newBuilder()
				.executor(this.executor)
				.connectTimeout(Duration.ofSeconds(10))
				.followRedirects(HttpClient.Redirect.NORMAL)
				.build();
	}

	public String getBaseUrl() {
		return baseUrl;
	}

	public Path getCacheDir() {
		return cacheDir;
	}

	/**
	 * Requests a device linking code for the specified Minecraft account.
	 *
	 * @param minecraftUsername Minecraft in-game username
	 * @param minecraftUuid Player unique UUID
	 * @return CompletableFuture with linking response containing code and URL
	 */
	public CompletableFuture<DeviceLinkResponse> requestDeviceLink(String minecraftUsername, UUID minecraftUuid) {
		JsonObject body = new JsonObject();
		body.addProperty("minecraftUsername", minecraftUsername);
		body.addProperty("minecraftUuid", minecraftUuid.toString());

		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(baseUrl + "/mod/link/code"))
				.header("Content-Type", "application/json")
				.header("Accept", "application/json")
				.timeout(Duration.ofSeconds(10))
				.POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
				.build();

		return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
				.thenApply(response -> {
					if (response.statusCode() >= 200 && response.statusCode() < 300) {
						JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
						String code = json.get("code").getAsString();
						int expiresInSeconds = json.has("expiresInSeconds") ? json.get("expiresInSeconds").getAsInt() : 600;
						String verificationUrl = json.has("verificationUrl") ? json.get("verificationUrl").getAsString() : "/link?code=" + code;
						return new DeviceLinkResponse(code, expiresInSeconds, verificationUrl);
					} else {
						throw new RuntimeException("API error: HTTP " + response.statusCode() + " - " + response.body());
					}
				});
	}

	/**
	 * Checks the confirmation status of a pending device linking code.
	 */
	public CompletableFuture<String> checkDeviceLinkStatus(String code) {
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(baseUrl + "/mod/link/status?code=" + code))
				.header("Accept", "application/json")
				.timeout(Duration.ofSeconds(5))
				.GET()
				.build();

		return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
				.thenApply(response -> {
					if (response.statusCode() == 200) {
						JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
						return json.has("status") ? json.get("status").getAsString() : "unknown";
					}
					return "unknown";
				});
	}

	/**
	 * Synchronizes the cosmetic catalogue from the backend API into the CosmeticRegistry.
	 *
	 * @return CompletableFuture with the number of successfully registered cosmetics
	 */
	public CompletableFuture<Integer> syncCatalogue() {
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(baseUrl + "/mod/catalogue"))
				.header("Accept", "application/json")
				.header("Accept-Encoding", "gzip")
				.timeout(Duration.ofSeconds(15))
				.GET()
				.build();

		return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray())
				.thenApply(response -> {
					if (response.statusCode() != 200) {
						Cozmetics.LOGGER.warn("Catalogue sync returned HTTP {}", response.statusCode());
						return 0;
					}

					String bodyStr;
					boolean isGzip = response.headers().firstValue("Content-Encoding")
							.map(v -> v.toLowerCase().contains("gzip")).orElse(false);
					if (isGzip) {
						try (var gzin = new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(response.body()))) {
							bodyStr = new String(gzin.readAllBytes(), StandardCharsets.UTF_8);
						} catch (IOException e) {
							Cozmetics.LOGGER.warn("Failed to decompress gzip catalogue: {}", e.getMessage());
							return 0;
						}
					} else {
						bodyStr = new String(response.body(), StandardCharsets.UTF_8);
					}

					JsonObject json = JsonParser.parseString(bodyStr).getAsJsonObject();
					if (!json.has("cosmetics") || !json.get("cosmetics").isJsonArray()) {
						return 0;
					}

					JsonArray array = json.getAsJsonArray("cosmetics");
					int count = 0;

					if (USE_LOCALHOST || baseUrl.contains("localhost") || baseUrl.contains("127.0.0.1")) {
						CosmeticCatalogManager.getInstance().clearItems();
					}

					for (JsonElement elem : array) {
						if (!elem.isJsonObject()) continue;
						JsonObject item = elem.getAsJsonObject();

						try {
							CatalogItem catalogItem = CatalogItem.fromJson(item);
							if (!catalogItem.category().isEnabled()) {
								continue;
							}

							CosmeticCatalogManager.getInstance().addItem(catalogItem);
							count++;
						} catch (Exception e) {
							Cozmetics.LOGGER.warn("Failed to parse mod cosmetic: {}", elem, e);
						}
					}

					CosmeticCatalogManager.getInstance().saveCachedCatalogue();
					Cozmetics.LOGGER.info("Synchronized {} cosmetics from backend API.", count);
					return count;
				})
				.exceptionally(ex -> {
					Cozmetics.LOGGER.warn("Could not connect to Cozmetics API at {}: {}", baseUrl, ex.getMessage());
					return 0;
				});
	}

	/**
	 * Fetches equipped cosmetics for the specified player UUID.
	 *
	 * @param playerUuid Player UUID
	 * @return CompletableFuture mapping each category to its equipped cosmetic ID
	 */
	public CompletableFuture<Map<CosmeticCategory, String>> fetchEquipped(UUID playerUuid) {
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(baseUrl + "/mod/players/" + playerUuid.toString() + "/equipped"))
				.header("Accept", "application/json")
				.timeout(Duration.ofSeconds(5))
				.GET()
				.build();

		return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
				.thenApply(response -> {
					Map<CosmeticCategory, String> result = new EnumMap<>(CosmeticCategory.class);
					if (response.statusCode() == 200) {
						JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
						if (json.has("equipped") && json.get("equipped").isJsonObject()) {
							JsonObject eq = json.getAsJsonObject("equipped");
							for (String key : eq.keySet()) {
								try {
									CosmeticCategory cat = CosmeticCategory.valueOf(key.toUpperCase());
									if (cat.isEnabled()) {
										result.put(cat, eq.get(key).getAsString());
									}
								} catch (Exception ignored) {
								}
							}
						}
						equippedCache.put(playerUuid, result);
					}
					return result;
				})
				.exceptionally(ex -> {
					Cozmetics.LOGGER.debug("Failed to fetch equipped cosmetics for {}: {}", playerUuid, ex.getMessage());
					return equippedCache.getOrDefault(playerUuid, Collections.emptyMap());
				});
	}

	/**
	 * Uploads the local player's equipped cosmetic IDs so other nearby mod users can see them.
	 * Works for both online and offline/non-premium accounts using a local clientToken.
	 */
	public CompletableFuture<Boolean> uploadEquipped(
			UUID playerUuid,
			String username,
			String clientToken,
			Map<CosmeticCategory, String> equipped
	) {
		JsonObject eqJson = new JsonObject();
		if (equipped != null) {
			for (Map.Entry<CosmeticCategory, String> e : equipped.entrySet()) {
				if (e.getKey() != null && e.getKey().isEnabled() && e.getValue() != null && !e.getValue().isBlank()) {
					eqJson.addProperty(e.getKey().name(), e.getValue());
				}
			}
		}

		JsonObject body = new JsonObject();
		body.addProperty("username", username != null ? username : "");
		body.addProperty("clientToken", clientToken != null ? clientToken : "");
		body.add("equipped", eqJson);

		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(baseUrl + "/mod/players/" + playerUuid.toString() + "/equipped"))
				.header("Content-Type", "application/json")
				.header("Accept", "application/json")
				.timeout(Duration.ofSeconds(8))
				.PUT(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
				.build();

		return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
				.thenApply(res -> res.statusCode() >= 200 && res.statusCode() < 300)
				.exceptionally(ex -> {
					Cozmetics.LOGGER.debug("Failed to upload equipped cosmetics for {}: {}", playerUuid, ex.getMessage());
					return false;
				});
	}

	/**
	 * Fetches equipped cosmetics for up to 50 nearby players in one batched request.
	 */
	public CompletableFuture<Map<UUID, Map<CosmeticCategory, String>>> fetchEquippedBatch(List<UUID> uuids) {
		if (uuids == null || uuids.isEmpty()) {
			return CompletableFuture.completedFuture(Collections.emptyMap());
		}

		JsonArray arr = new JsonArray();
		int limit = Math.min(50, uuids.size());
		for (int i = 0; i < limit; i++) {
			arr.add(uuids.get(i).toString());
		}
		JsonObject body = new JsonObject();
		body.add("uuids", arr);

		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(baseUrl + "/mod/players/equipped-batch"))
				.header("Content-Type", "application/json")
				.header("Accept", "application/json")
				.timeout(Duration.ofSeconds(8))
				.POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
				.build();

		return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
				.thenApply(response -> {
					Map<UUID, Map<CosmeticCategory, String>> out = new HashMap<>();
					if (response.statusCode() == 200) {
						JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
						if (json.has("players") && json.get("players").isJsonObject()) {
							JsonObject playersObj = json.getAsJsonObject("players");
							for (String uuidKey : playersObj.keySet()) {
								try {
									UUID u = UUID.fromString(uuidKey);
									JsonObject eq = playersObj.getAsJsonObject(uuidKey);
									Map<CosmeticCategory, String> eqMap = new EnumMap<>(CosmeticCategory.class);
									for (String catKey : eq.keySet()) {
										try {
											CosmeticCategory cat = CosmeticCategory.valueOf(catKey.toUpperCase());
											if (cat.isEnabled()) {
												eqMap.put(cat, eq.get(catKey).getAsString());
											}
										} catch (Exception ignored) {
										}
									}
									out.put(u, eqMap);
									equippedCache.put(u, eqMap);
								} catch (Exception ignored) {
								}
							}
						}
					}
					return out;
				})
				.exceptionally(ex -> {
					Cozmetics.LOGGER.debug("Failed to batch fetch equipped cosmetics: {}", ex.getMessage());
					return Collections.emptyMap();
				});
	}

	/**
	 * Downloads an asset by relative URL, using bounded SHA-256 disk caching.
	 *
	 * @param relativeUrl Relative path from base URL
	 * @return CompletableFuture containing downloaded asset bytes
	 */
	public CompletableFuture<byte[]> downloadAsset(String relativeUrl) {
		String fullUrl = relativeUrl.startsWith("http") ? relativeUrl : baseUrl + (relativeUrl.startsWith("/") ? "" : "/") + relativeUrl;
		String cacheKey = hashString(fullUrl);
		Path cachedFile = cacheDir.resolve(cacheKey);

		if (Files.exists(cachedFile)) {
			try {
				byte[] data = Files.readAllBytes(cachedFile);
				return CompletableFuture.completedFuture(data);
			} catch (IOException ignored) {
			}
		}

		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(fullUrl))
				.timeout(Duration.ofSeconds(10))
				.GET()
				.build();

		return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray())
				.thenApply(response -> {
					if (response.statusCode() == 200) {
						byte[] body = response.body();
						try {
							Files.write(cachedFile, body);
						} catch (IOException e) {
							Cozmetics.LOGGER.warn("Failed to write asset cache for {}", fullUrl, e);
						}
						return body;
					} else {
						throw new RuntimeException("Failed to download asset: HTTP " + response.statusCode());
					}
				});
	}

	private static String hashString(String input) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
			StringBuilder sb = new StringBuilder();
			for (byte b : digest) {
				sb.append(String.format("%02x", b));
			}
			return sb.toString();
		} catch (Exception e) {
			return Integer.toHexString(input.hashCode());
		}
	}
}

