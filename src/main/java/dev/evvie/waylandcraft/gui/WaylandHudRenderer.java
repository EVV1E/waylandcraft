package dev.evvie.waylandcraft.gui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Optional;

import org.joml.Matrix3x2fStack;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.WaylandCraft.KeyboardCaptureMode;
import dev.evvie.waylandcraft.WaylandCraftCommon;
import dev.evvie.waylandcraft.bridge.WLCAbstractWindow.SurfaceGeometry;
import dev.evvie.waylandcraft.bridge.WLCToplevel;
import dev.evvie.waylandcraft.desktop.DesktopEntry;
import dev.evvie.waylandcraft.render.RenderUtils;
import dev.evvie.waylandcraft.render.WindowFramebuffer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class WaylandHudRenderer {
	
	private WaylandCraft wlc;
	private static final Identifier CAPTURE_TEXT = Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "capture-text");
	private static final Identifier APP_ICONS = Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "app-icons");
	private static final Identifier PINNED_TOPLEVEL = Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "pinned-toplevel");
	private static final Identifier DND_ICON = Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "dnd-icon");
	
	public WaylandHudRenderer(WaylandCraft wlc) {
		this.wlc = wlc;
	}
	
	public void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, APP_ICONS, this::extractAppIconsRenderState);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, CAPTURE_TEXT, this::extractCaptureTextRenderState);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, PINNED_TOPLEVEL, this::extractPinnedToplevelRenderState);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, DND_ICON, this::extractDNDIconRenderState);
	}
	
	private void extractCaptureTextRenderState(GuiGraphicsExtractor context, DeltaTracker deltaTracker) {
		Font font = Minecraft.getInstance().font;
		
		if(wlc.keyboardCaptureMode == KeyboardCaptureMode.CAPTURE) {
			String text = "KEYBOARD CAPTURED [PRESS ESCAPE]";
			context.text(font, text, context.guiWidth() - font.width(text) - 10, 30, Color.red.getRGB(), true);
		}
		else if(wlc.keyboardCaptureMode == KeyboardCaptureMode.HARD_CAPTURE) {
			String text = "KEYBOARD CAPTURED [PRESS ALT+Q]";
			context.text(font, text, context.guiWidth() - font.width(text) - 10, 30, Color.red.getRGB(), true);
		}
	}
	
	private void extractAppIconsRenderState(GuiGraphicsExtractor context, DeltaTracker deltaTracker) {
		int padding = 4;
		int iconSize = 16;
		int xpos = 2;
		int ypos = context.guiHeight() - iconSize - 4;
		Font font = Minecraft.getInstance().font;
		
		WLCToplevel[] toplevels = wlc.bridge.getMappedToplevels();
		if(toplevels.length == 0) return;
		
		ArrayList<HudAppIcon> icons = new ArrayList<HudAppIcon>();
		for(WLCToplevel toplevel : toplevels) {
			boolean focused = toplevel == wlc.bridge.getMostRecentFocus();
			Optional<HudAppIcon> opt = icons.stream().filter((i) -> i.appId.equals(toplevel.appID)).findFirst();
			if(opt.isPresent()) {
				HudAppIcon h = opt.get();
				h.count++;
				if(focused) h.focused = true;
			}
			else {
				String title = toplevel.title;
				Identifier ident = Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "textures/item/window.png");
				
				DesktopEntry entry = wlc.xdgManager.forAppId(toplevel.appID);
				if(entry != null) {
					if(title == null) title = entry.name;
					ident = entry.getIcon();
				}
				
				if(title == null) title = toplevel.appID;
				if(title == null) title = "<unknown>";
				
				HudAppIcon h = new HudAppIcon(toplevel.appID, title, ident);
				if(focused) h.focused = true;
				icons.add(h);
			}
		}
		
		int width = icons.size() * iconSize + (icons.size() - 1) * padding + 2;
		int color = Color.white.getRGB();
		context.fillGradient(xpos - 2, context.guiHeight() - 8, xpos + width + 2, context.guiHeight(), ARGB.color(0, color), ARGB.color(0.3f, color));
		
		for(HudAppIcon icon : icons) {
			context.blit(icon.identifier, xpos, ypos, xpos + iconSize, ypos + iconSize, 0.0f, 1.0f, 0.0f, 1.0f);
			if(icon.count > 1) {
				String count = "" + icon.count;
				int w = font.width(count);
				context.text(font, "" + icon.count, xpos + iconSize - w + padding + 1, context.guiHeight() - font.lineHeight, Color.white.getRGB(), false);
			}
			
			if(icon.focused) {
				context.fill(xpos + iconSize / 4, ypos + iconSize + 1, xpos + iconSize * 3 / 4, ypos + iconSize + 2, ARGB.color(0.7f, color));
			}
			
			xpos += iconSize + padding;
		}
	}
	
	private static class HudAppIcon {
		public String appId;
		@SuppressWarnings("unused")
		public String title;
		public Identifier identifier;
		public int count;
		public boolean focused = false;
		
		public HudAppIcon(String appId, String title, Identifier identifier) {
			this.appId = appId;
			this.title = title;
			this.identifier = identifier;
			this.count = 1;
		}
	}
	
	private void extractPinnedToplevelRenderState(GuiGraphicsExtractor context, DeltaTracker deltaTracker) {
		int guiScale = (int) Minecraft.getInstance().getWindow().getGuiScale();
		
		if(wlc.pinnedToplevel != null && !wlc.pinnedToplevel.isAlive()) wlc.pinnedToplevel = null;
		if(wlc.pinnedToplevel != null) {
			WindowFramebuffer buf = wlc.pinnedToplevel.getFramebuffer();
			if(buf == null) return;
			
			SurfaceGeometry geometry = wlc.pinnedToplevel.geometry;
			
			int x = -buf.getXOff() - geometry.x();
			int y = -buf.getYOff() - geometry.y();
			int w = buf.getWidth();
			int h = buf.getHeight();
			
			Matrix3x2fStack stack = context.pose();
			stack.pushMatrix();
			stack.scale(1.0f / guiScale * 0.5f, 1.0f / guiScale * 0.5f);
			RenderUtils.renderFramebuffer2D(context, buf, x, y, w, h);
			stack.popMatrix();
		}
	}
	
	private void extractDNDIconRenderState(GuiGraphicsExtractor context, DeltaTracker tracker) {
		int guiScale = (int) Minecraft.getInstance().getWindow().getGuiScale();
		
		if(wlc.dndIcon == null) return;
		if(!wlc.dndIcon.isAlive()) {
			wlc.dndIcon = null;
			return;
		}
		
		WindowFramebuffer buf = wlc.dndIcon.getFramebuffer();
		if(buf == null) return;
		
		int x = -buf.getXOff();
		int y = -buf.getYOff();
		int w = buf.getWidth();
		int h = buf.getHeight();
		
		Matrix3x2fStack stack = context.pose();
		stack.pushMatrix();
		stack.translate(context.guiWidth() / 2, context.guiHeight() / 2);
		stack.scale(1.0f / guiScale, 1.0f / guiScale);
		RenderUtils.renderFramebuffer2D(context, buf, x, y, w, h);
		stack.popMatrix();
	}
	
}
