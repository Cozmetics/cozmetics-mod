package io.github.itsarcn.cozmetics.client.cosmetic;

import io.github.itsarcn.cozmetics.Cozmetics;
import io.github.itsarcn.cozmetics.cache.CosmeticCacheManager;
import io.github.itsarcn.cozmetics.catalog.CatalogItem;
import io.github.itsarcn.cozmetics.client.catalog.CosmeticCatalogManager;
import io.github.itsarcn.cozmetics.client.config.CosmeticConfig;
import io.github.itsarcn.cozmetics.client.download.CosmeticAssetDownloader;
import io.github.itsarcn.cozmetics.client.render.dynamic.GeckoLibDynamicBakeHelper;
import io.github.itsarcn.cozmetics.cosmetic.Cosmetic;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticCategory;
import io.github.itsarcn.cozmetics.cosmetic.CosmeticRegistry;
import net.fabricmc.loader.api.FabricLoader;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;*/
//?} else {
import net.minecraft.util.Identifier;
//?}

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Client-side manager keeping track of equipped cosmetics and item visibility
 * for the local player. Automatically saves preferences to disk and restores them
 * on game launch.
 *
 * Equipped state represents what cosmetics the user owns/has selected (eventually
 * synchronized from the website/backend).
 * Visibility state represents local client toggles to show/hide equipped cosmetics
 * during rendering without altering equipped data.
 */
public class ClientCosmeticManager {
	private static final ClientCosmeticManager INSTANCE = new ClientCosmeticManager(resolveDefaultConfigFile());
	private final Path configFile;
	private final Map<CosmeticCategory, Cosmetic> equippedCosmetics = new EnumMap<>(CosmeticCategory.class);
	private final Map<CosmeticCategory, Identifier> pendingEquipped = new EnumMap<>(CosmeticCategory.class);
	private final Set<Identifier> hiddenCosmetics = new HashSet<>();
	private final Map<CosmeticCategory, Boolean> categoryVisibility = new EnumMap<>(CosmeticCategory.class);
	private String clientToken = "";
	private boolean showOtherPlayers = true;
	private int remoteMaxDistance = 48;
	private volatile int revision = 0;

	public ClientCosmeticManager(Path configFile) {
		this.configFile = configFile;
		reload();
	}

	private static Path resolveDefaultConfigFile() {
		try {
			return FabricLoader.getInstance().getConfigDir().resolve("cozmetics.json");
		} catch (Throwable t) {
			return Path.of("build/tmp/cozmetics-config/cozmetics.json");
		}
	}

	public static ClientCosmeticManager getInstance() {
		return INSTANCE;
	}

	public int getRevision() {
		return this.revision;
	}

	public synchronized boolean hasPendingEquipped() {
		return !this.pendingEquipped.isEmpty();
	}

	/**
	 * Reloads preferences from disk, restoring registered cosmetics immediately
	 * and keeping unloaded cosmetic IDs in pendingEquipped until their packages load.
	 */
	public synchronized void reload() {
		this.equippedCosmetics.clear();
		this.pendingEquipped.clear();
		this.categoryVisibility.clear();
		this.hiddenCosmetics.clear();

		CosmeticConfig config = CosmeticConfig.load(this.configFile);
		this.clientToken = (config.clientToken != null && !config.clientToken.isBlank())
				? config.clientToken : UUID.randomUUID().toString();
		this.showOtherPlayers = config.showOtherPlayers;
		this.remoteMaxDistance = Math.max(8, config.remoteMaxDistance);

		// Restore hidden cosmetics
		if (config.hiddenCosmetics != null) {
			for (String idStr : config.hiddenCosmetics) {
				try {
					this.hiddenCosmetics.add(Cozmetics.parseId(idStr));
				} catch (Exception ignored) {
				}
			}
		}

		// Restore category visibility (legacy)
		for (CosmeticCategory category : CosmeticCategory.values()) {
			if (!category.isEnabled()) {
				continue;
			}
			boolean visible = config.visibility.getOrDefault(category.name(), true);
			this.categoryVisibility.put(category, visible);
		}

		// Restore equipped cosmetics (keep unloaded IDs as pending so they aren't lost)
		for (Map.Entry<String, String> entry : config.equipped.entrySet()) {
			try {
				CosmeticCategory category = CosmeticCategory.valueOf(entry.getKey());
				if (!category.isEnabled()) {
					continue;
				}
				Identifier id = Cozmetics.parseId(entry.getValue());
				Optional<Cosmetic> cosmeticOpt = CosmeticRegistry.get(id);
				if (cosmeticOpt.isPresent()) {
					Cosmetic cosmetic = cosmeticOpt.get();
					if (cosmetic.getCategory() == category) {
						this.equippedCosmetics.put(category, cosmetic);
					} else {
						this.pendingEquipped.put(cosmetic.getCategory(), id);
					}
				} else {
					this.pendingEquipped.put(category, id);
				}
			} catch (Exception e) {
				Cozmetics.LOGGER.warn("Invalid config entry: {} -> {}", entry.getKey(), entry.getValue(), e);
			}
		}
		this.revision++;
	}

	/**
	 * Persists current equipped cosmetics (including still-loading pending entries)
	 * and visibility preferences to disk.
	 */
	public synchronized void save() {
		CosmeticConfig config = new CosmeticConfig();
		for (Map.Entry<CosmeticCategory, Identifier> entry : this.pendingEquipped.entrySet()) {
			if (entry.getKey().isEnabled() && entry.getValue() != null) {
				config.equipped.put(entry.getKey().name(), entry.getValue().toString());
			}
		}
		for (Map.Entry<CosmeticCategory, Cosmetic> entry : this.equippedCosmetics.entrySet()) {
			if (entry.getKey().isEnabled() && entry.getValue() != null) {
				config.equipped.put(entry.getKey().name(), entry.getValue().getId().toString());
			}
		}
		for (Map.Entry<CosmeticCategory, Boolean> entry : this.categoryVisibility.entrySet()) {
			if (entry.getKey().isEnabled()) {
				config.visibility.put(entry.getKey().name(), entry.getValue());
			}
		}
		for (Identifier id : this.hiddenCosmetics) {
			config.hiddenCosmetics.add(id.toString());
		}
		config.clientToken = this.clientToken;
		config.showOtherPlayers = this.showOtherPlayers;
		config.remoteMaxDistance = this.remoteMaxDistance;
		config.save(this.configFile);
	}

	/**
	 * Called when a dynamic cosmetic package finishes loading and registering.
	 * Promotes any matching pending equipped entry without altering visibility toggles.
	 */
	public synchronized void onCosmeticLoaded(Cosmetic cosmetic) {
		if (cosmetic == null || !cosmetic.getCategory().isEnabled()) {
			return;
		}
		if (this.pendingEquipped.isEmpty()) {
			return;
		}

		Identifier id = cosmetic.getId();
		boolean matched = false;
		boolean categoryChanged = false;
		Iterator<Map.Entry<CosmeticCategory, Identifier>> it = this.pendingEquipped.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<CosmeticCategory, Identifier> entry = it.next();
			if (id.equals(entry.getValue())) {
				if (entry.getKey() != cosmetic.getCategory()) {
					categoryChanged = true;
				}
				it.remove();
				matched = true;
			}
		}

		if (matched) {
			this.equippedCosmetics.put(cosmetic.getCategory(), cosmetic);
			this.revision++;
			if (categoryChanged) {
				save();
			}
			Cozmetics.LOGGER.info("Restored equipped cosmetic '{}' in category {}", id, cosmetic.getCategory());
		}
	}

	/**
	 * Loads any saved pending equipped cosmetics from disk cache or remote catalog,
	 * and re-bakes any registered cosmetics whose GeckoLib models were cleared (e.g. resource reload).
	 */
	public void restoreSavedAndRebakeAsync() {
		CosmeticCatalogManager catalogManager = CosmeticCatalogManager.getInstance();
		CosmeticAssetDownloader downloader = CosmeticAssetDownloader.getInstance();
		CosmeticCacheManager cacheManager = CosmeticCacheManager.getInstance();

		// 1. Re-bake any already-registered cosmetics if GeckoLib cache was reset (e.g. initial load / F3+T)
		for (Cosmetic c : CosmeticRegistry.getAll()) {
			if (!GeckoLibDynamicBakeHelper.hasBakedModel(c.getModelPath())) {
				Optional<CatalogItem> itemOpt = catalogManager.getItem(c.getId());
				if (itemOpt.isPresent()) {
					downloader.downloadAndLoadPackageAsync(itemOpt.get());
				} else {
					downloader.loadExtractedAsync(c.getId(), c.getName(), c.getCategory());
				}
			}
		}

		// 2. Restore any pending equipped items saved in config
		Map<CosmeticCategory, Identifier> pendingSnapshot;
		synchronized (this) {
			if (this.pendingEquipped.isEmpty()) {
				return;
			}
			pendingSnapshot = new EnumMap<>(this.pendingEquipped);
		}

		for (Map.Entry<CosmeticCategory, Identifier> entry : pendingSnapshot.entrySet()) {
			CosmeticCategory category = entry.getKey();
			Identifier id = entry.getValue();

			Optional<Cosmetic> existing = CosmeticRegistry.get(id);
			if (existing.isPresent() && GeckoLibDynamicBakeHelper.hasBakedModel(existing.get().getModelPath())) {
				onCosmeticLoaded(existing.get());
				continue;
			}

			Optional<CatalogItem> itemOpt = catalogManager.getItem(id);
			if (itemOpt.isPresent()) {
				downloader.downloadAndLoadPackageAsync(itemOpt.get()).thenAccept(this::onCosmeticLoaded);
			} else {
				Path extractedDir = cacheManager.getExtractedPackageDir(id);
				if (Files.exists(extractedDir.resolve("manifest.json"))) {
					String fallbackName = formatFallbackName(id);
					downloader.loadExtractedAsync(id, fallbackName, category).thenAccept(this::onCosmeticLoaded);
				}
			}
		}
	}

	private static String formatFallbackName(Identifier id) {
		String path = id.getPath();
		int slash = path.lastIndexOf('/');
		if (slash >= 0 && slash + 1 < path.length()) {
			path = path.substring(slash + 1);
		}
		return path.replace('_', ' ');
	}

	public synchronized boolean isCosmeticVisible(Identifier id) {
		return !this.hiddenCosmetics.contains(id);
	}

	public synchronized boolean isCosmeticVisible(Cosmetic cosmetic) {
		return cosmetic != null && isCosmeticVisible(cosmetic.getId());
	}

	public synchronized void setCosmeticVisible(Identifier id, boolean visible) {
		if (visible) {
			this.hiddenCosmetics.remove(id);
		} else {
			this.hiddenCosmetics.add(id);
		}
		this.revision++;
		save();
	}

	public synchronized void toggleCosmeticVisible(Identifier id) {
		setCosmeticVisible(id, !isCosmeticVisible(id));
	}

	public synchronized void showAll() {
		this.hiddenCosmetics.clear();
		this.revision++;
		save();
	}

	public synchronized void hideAll() {
		for (Cosmetic c : getAllEquipped()) {
			this.hiddenCosmetics.add(c.getId());
		}
		for (Identifier pendingId : this.pendingEquipped.values()) {
			this.hiddenCosmetics.add(pendingId);
		}
		this.revision++;
		save();
	}

	public synchronized void solo(Identifier id) {
		boolean onlyThisVisible = isCosmeticVisible(id)
				&& getAllEquipped().stream().filter(this::isCosmeticVisible).count() == 1;
		if (onlyThisVisible) {
			showAll();
			return;
		}

		this.hiddenCosmetics.clear();
		for (Cosmetic c : getAllEquipped()) {
			if (!c.getId().equals(id)) {
				this.hiddenCosmetics.add(c.getId());
			}
		}
		for (Identifier pendingId : this.pendingEquipped.values()) {
			if (!pendingId.equals(id)) {
				this.hiddenCosmetics.add(pendingId);
			}
		}
		this.revision++;
		save();
	}

	public synchronized List<Cosmetic> getAllEquipped() {
		List<Cosmetic> list = new ArrayList<>();
		for (CosmeticCategory cat : CosmeticCategory.values()) {
			Cosmetic c = this.equippedCosmetics.get(cat);
			if (c != null && cat.isEnabled()) {
				list.add(c);
			}
		}
		return list;
	}

	public synchronized boolean isCosmeticEquipped(Identifier id) {
		for (Cosmetic c : this.equippedCosmetics.values()) {
			if (c != null && c.getId().equals(id)) return true;
		}
		for (Identifier pendingId : this.pendingEquipped.values()) {
			if (id.equals(pendingId)) return true;
		}
		return false;
	}

	public synchronized void equip(Identifier id, CosmeticCategory category) {
		if (id == null) {
			return;
		}
		Cosmetic c = CosmeticRegistry.get(id).orElse(null);
		if (c != null) {
			equip(c);
		} else if (category != null && category.isEnabled()) {
			this.equippedCosmetics.remove(category);
			this.pendingEquipped.put(category, id);
			this.hiddenCosmetics.remove(id);
			this.revision++;
			save();
			syncLocalEquippedToRemoteAsync();
			restoreSavedAndRebakeAsync();
		}
	}

	public synchronized void equip(Cosmetic cosmetic) {
		if (cosmetic != null && cosmetic.getCategory().isEnabled()) {
			this.pendingEquipped.remove(cosmetic.getCategory());
			this.equippedCosmetics.put(cosmetic.getCategory(), cosmetic);
			this.hiddenCosmetics.remove(cosmetic.getId());
			this.revision++;
			save();
			syncLocalEquippedToRemoteAsync();
		}
	}

	public synchronized void unequip(CosmeticCategory category) {
		Cosmetic removed = this.equippedCosmetics.remove(category);
		Identifier removedPending = this.pendingEquipped.remove(category);
		if (removed != null) {
			this.hiddenCosmetics.remove(removed.getId());
		}
		if (removedPending != null) {
			this.hiddenCosmetics.remove(removedPending);
		}
		if (removed != null || removedPending != null) {
			this.revision++;
			save();
			syncLocalEquippedToRemoteAsync();
		}
	}

	public synchronized boolean isShowOtherPlayers() {
		return this.showOtherPlayers;
	}

	public synchronized void toggleShowOtherPlayers() {
		this.showOtherPlayers = !this.showOtherPlayers;
		this.revision++;
		save();
	}

	public synchronized int getRemoteMaxDistance() {
		return this.remoteMaxDistance;
	}

	public synchronized Map<CosmeticCategory, String> getEquippedIdSnapshot() {
		Map<CosmeticCategory, String> out = new EnumMap<>(CosmeticCategory.class);
		for (Map.Entry<CosmeticCategory, Identifier> e : this.pendingEquipped.entrySet()) {
			if (e.getKey().isEnabled() && e.getValue() != null) {
				out.put(e.getKey(), e.getValue().toString());
			}
		}
		for (Map.Entry<CosmeticCategory, Cosmetic> e : this.equippedCosmetics.entrySet()) {
			if (e.getKey().isEnabled() && e.getValue() != null) {
				out.put(e.getKey(), e.getValue().getId().toString());
			}
		}
		return out;
	}

	public void syncLocalEquippedToRemoteAsync() {
		try {
			//? if >=26.1 {
			/*net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
			if (mc == null) return;
			UUID activeUuid = mc.player != null
					? mc.player.getUUID()
					: (mc.getUser() != null ? mc.getUser().getProfileId() : null);
			if (activeUuid == null) return;
			String username = mc.player != null
					? mc.player.getName().getString()
					: (mc.getUser() != null ? mc.getUser().getName() : "Player");*/
			//?} else {
			net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
			if (mc == null) return;
			UUID activeUuid = mc.player != null
					? mc.player.getUuid()
					: (mc.getSession() != null ? mc.getSession().getUuidOrNull() : null);
			if (activeUuid == null) return;
			String username = mc.player != null
					? mc.player.getName().getString()
					: (mc.getSession() != null ? mc.getSession().getUsername() : "Player");
			//?}
			String token;
			Map<CosmeticCategory, String> snapshot;
			synchronized (this) {
				if (this.clientToken == null || this.clientToken.isBlank()) {
					this.clientToken = UUID.randomUUID().toString();
					save();
				}
				token = this.clientToken;
				snapshot = getEquippedIdSnapshot();
			}
			io.github.itsarcn.cozmetics.network.HttpCosmeticsClient.getInstance()
					.uploadEquipped(activeUuid, username, token, snapshot);
		} catch (Throwable ignored) {
		}
	}

	public synchronized Cosmetic getEquipped(CosmeticCategory category) {
		return this.equippedCosmetics.get(category);
	}

	public synchronized boolean hasEquipped(CosmeticCategory category) {
		return this.equippedCosmetics.containsKey(category) || this.pendingEquipped.containsKey(category);
	}

	public synchronized boolean isCategoryVisible(CosmeticCategory category) {
		return this.categoryVisibility.getOrDefault(category, true);
	}

	public synchronized void setCategoryVisible(CosmeticCategory category, boolean visible) {
		if (category.isEnabled()) {
			this.categoryVisibility.put(category, visible);
			this.revision++;
			save();
		}
	}

	public synchronized void toggleCategoryVisible(CosmeticCategory category) {
		setCategoryVisible(category, !isCategoryVisible(category));
	}
}
