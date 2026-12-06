package dev.evvie.waylandcraft.grabs;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import dev.evvie.waylandcraft.displays.WindowDisplay;
import dev.evvie.waylandcraft.utils.CursorShape;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public class WindowGrab extends PointerGrab {
	
	private final WindowDisplay window;
	private boolean suppressAltDown = false;
	private boolean wasAltDown;
	
	public WindowGrab(WindowDisplay window, int button) {
		super(button);
		this.window = window;
		window.anchorDistance = 2.0;
		this.wasAltDown = isAltDown();
	}
	
	public void supressFirstAltPress() {
		this.suppressAltDown = true;
	}
	
	private void checkValid() throws GrabDroppedException {
		if(!window.isValid()) {
			this.drop();
		}
	}
	
	@Override
	public void init() throws GrabDroppedException {
		this.checkValid();
	}
	
	@Override
	public void release(boolean force) throws GrabDroppedException {
		this.checkValid();
	}
	
	private boolean isAltDown() {
		return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_ALT);
	}
	
	@Override
	public void moveWorld(Vec3 pos, Vec3 view, Vec3 up, float yRot, float xRot) throws GrabDroppedException {
		this.checkValid();
		
		wlc.cursorShape = CursorShape.ALL_RESIZE;
		
		boolean altDown = isAltDown();
		if(wasAltDown && !altDown) {
			suppressAltDown = false;
		}
		wasAltDown = altDown;
		if(suppressAltDown) altDown = false;
		
		boolean ctrlDown = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL);
		window.doGrabMove(pos, view, up, yRot, altDown, ctrlDown);
	}

	@Override
	public void onScroll(double scrollX, double scrollY) throws GrabDroppedException {
		this.checkValid();

		window.adjustAnchorDistance(scrollY);
	}

}
