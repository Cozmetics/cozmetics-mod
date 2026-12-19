package io.github.itsarcn.cozmetics;

import net.fabricmc.api.ModInitializer;

import io.github.itsarcn.cozmetics.cosmetic.CosmeticRegistry;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;*/
//?} else {
import net.minecraft.util.Identifier;
//?}

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Cozmetics implements ModInitializer {
	public static final String MOD_ID = "cozmetics";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("Initializing Cozmetics common...");
		CosmeticRegistry.init();
		LOGGER.info("Registered {} cosmetics.", CosmeticRegistry.getAll().size());
	}

	public static Identifier id(String path) {
		return idOf(MOD_ID, path);
	}

	public static Identifier idOf(String namespace, String path) {
		//? if >=26.1 {
		/*return Identifier.fromNamespaceAndPath(namespace, path);*/
		//?} else {
		return Identifier.of(namespace, path);
		//?}
	}

	public static Identifier parseId(String full) {
		//? if >=26.1 {
		/*return Identifier.parse(full);*/
		//?} else {
		return Identifier.of(full);
		//?}
	}
}
