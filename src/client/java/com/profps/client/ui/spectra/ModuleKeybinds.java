package com.profps.client.ui.spectra;

import com.profps.client.config.ProFPSConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Polls per-module toggle keys each tick while no screen is open and flips the bound {@link SpectraModules} module. */
public final class ModuleKeybinds {
	public static final String MODE_SWORD_BIND = SpectraModules.MODE_SWORD;
	public static final String MODE_AXE_BIND = SpectraModules.MODE_AXE;
	public static final String MODE_MACE_BIND = SpectraModules.MODE_MACE;

	private final ProFPSConfig config;
	private final List<SpectraModules.Category> categories;
	private final Set<Integer> heldKeys = new HashSet<>();

	public ModuleKeybinds(ProFPSConfig config, List<SpectraModules.Category> categories) {
		this.config = config;
		this.categories = categories;
	}

	public void tick(MinecraftClient client) {
		if (client.player == null || config.moduleKeybinds.isEmpty()) return;
		if (client.currentScreen != null) {
			// Keep a key held until physically released so closing a confirmation does not re-toggle.
			heldKeys.removeIf(key -> !InputUtil.isKeyPressed(client.getWindow(), key));
			return;
		}
		for (SpectraModules.Category category : categories) {
			for (SpectraModules.Module module : category.modules) {
				Integer key = config.moduleKeybinds.get(module.id);
				if (key == null || key <= 0) continue;
				boolean pressed = InputUtil.isKeyPressed(client.getWindow(), key);
				if (pressed && heldKeys.add(key)) {
					// Modules owned by an active combat mode cannot be toggled directly.
					String owner = SpectraModules.managedBy(config, module.id);
					if (owner != null) {
						notifyLocked(client, module, owner);
					} else {
						boolean enabled = !module.get.get();
						if (enabled && BlatantModuleWarning.requiresConfirmation(module.id)) {
							BlatantModuleWarning.show(client, null, module, () -> {
								module.set.accept(true);
								config.save();
								notifyToggle(client, module, true);
							});
							continue;
						}
						module.set.accept(enabled);
						config.save();
						notifyToggle(client, module, enabled);
					}
				} else if (!pressed) {
					heldKeys.remove(key);
				}
			}
		}
	}


	private void notifyLocked(MinecraftClient client, SpectraModules.Module module, String owner) {
		MutableText message = Text.empty();
		message.append(Text.literal("Spectra ").withColor(0xA78BFA));
		message.append(Text.literal(module.name + " ").withColor(0xEDEDF4));
		message.append(Text.literal("locked by " + owner).withColor(0xFBBF24));
		client.inGameHud.setOverlayMessage(message, false);
		client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 0.72F));
	}

	private void notifyToggle(MinecraftClient client, SpectraModules.Module module, boolean enabled) {
		MutableText message = Text.empty();
		message.append(Text.literal("Spectra ").withColor(0xA78BFA));
		message.append(Text.literal(module.name + " ").withColor(0xEDEDF4));
		message.append(Text.literal(enabled ? "ON" : "OFF").withColor(enabled ? 0x34D399 : 0xF87171));
		client.inGameHud.setOverlayMessage(message, false);
		client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, enabled ? 1.15F : 0.85F));
	}

}
