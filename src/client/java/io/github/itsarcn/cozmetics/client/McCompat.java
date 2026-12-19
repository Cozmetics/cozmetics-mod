package io.github.itsarcn.cozmetics.client;

//? if >=26.2 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;

public final class McCompat {
	private McCompat() {
	}

	public static void setScreen(Minecraft client, Screen screen) {
		client.gui.setScreen(screen);
	}

	public static boolean hasOverlay(Minecraft client) {
		return client.gui.overlay() != null;
	}

	public static EntityType<Player> playerEntityType() {
		return EntityTypes.PLAYER;
	}
}*/
//?} else if >=26.1 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

public final class McCompat {
	private McCompat() {
	}

	public static void setScreen(Minecraft client, Screen screen) {
		client.setScreen(screen);
	}

	public static boolean hasOverlay(Minecraft client) {
		return client.getOverlay() != null;
	}

	public static EntityType<Player> playerEntityType() {
		return EntityType.PLAYER;
	}
}*/
//?}
