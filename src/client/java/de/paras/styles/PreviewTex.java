package de.paras.styles;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Macht aus Vorschau-Pixeln eine echte Textur (schnell zu zeichnen).
 * Klappt das nicht, gibt get() null zurück und die Oberfläche zeichnet die Pixel selbst.
 */
public final class PreviewTex {
	private PreviewTex() {}

	private static final Map<String, Identifier> IDS = new HashMap<>();
	private static boolean failed;
	private static int counter;

	/** Live-Texturen (Painter): key -> {Identifier, Textur, NativeImage, w, h}. */
	private static final Map<String, Object[]> LIVE = new HashMap<>();

	/** Textur, die sich ändern darf (z. B. die Malfläche). Bei gleicher Größe wird nur neu hochgeladen. */
	public static Identifier live(String key, int[] px, int w) {
		if (failed) return null;
		try {
			int h = px.length / w;
			Object[] e = LIVE.get(key);
			if (e != null && (int) e[3] == w && (int) e[4] == h) {
				NativeImage img = (NativeImage) e[2];
				for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setPixel(x, y, px[y * w + x]);
				((DynamicTexture) e[1]).upload();
				return (Identifier) e[0];
			}
			if (e != null) {
				try { Minecraft.getInstance().getTextureManager().release((Identifier) e[0]); } catch (Throwable ignored) {}
			}
			NativeImage img = new NativeImage(w, h, false);
			for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setPixel(x, y, px[y * w + x]);
			DynamicTexture tex = new DynamicTexture(() -> "parasstyles_live", img);
			Identifier id = Identifier.fromNamespaceAndPath("parasstyles", "live/" + (counter++));
			Minecraft.getInstance().getTextureManager().register(id, tex);
			LIVE.put(key, new Object[]{id, tex, img, w, h});
			return id;
		} catch (Throwable t) {
			failed = true;
			System.err.println("[Para Styles] Live-Textur nicht möglich, zeichne Pixel direkt: " + t);
			return null;
		}
	}

	public static boolean failed() { return failed; }

	public static Identifier get(String key, int[] px, int size) {
		if (failed) return null;
		Identifier id = IDS.get(key);
		if (id != null) return id;
		try {
			int h = px.length / size; // Animationen: mehrere Bilder untereinander
			NativeImage img = new NativeImage(size, h, false);
			for (int y = 0; y < h; y++) for (int x = 0; x < size; x++) img.setPixel(x, y, px[y * size + x]);
			DynamicTexture tex = new DynamicTexture(() -> "parasstyles_preview", img);
			id = Identifier.fromNamespaceAndPath("parasstyles", "preview/" + (counter++));
			Minecraft.getInstance().getTextureManager().register(id, tex);
			IDS.put(key, id);
			return id;
		} catch (Throwable t) {
			failed = true;
			System.err.println("[Para Styles] Vorschau-Texturen nicht möglich, zeichne Pixel direkt: " + t);
			return null;
		}
	}

	public static void clear() {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> {
			Map<String, Identifier> old = new HashMap<>(IDS);
			IDS.clear();
			for (Identifier id : old.values()) {
				try { mc.getTextureManager().release(id); } catch (Throwable ignored) {}
			}
		});
	}
}
