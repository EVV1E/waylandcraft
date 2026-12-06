package dev.evvie.waylandcraft.grabs;

import dev.evvie.waylandcraft.bridge.WLCAbstractWindow.SurfaceGeometry;
import dev.evvie.waylandcraft.bridge.WLCToplevel;
import dev.evvie.waylandcraft.displays.WindowDisplay;
import dev.evvie.waylandcraft.displays.WindowDisplay.DisplayHitResult;
import dev.evvie.waylandcraft.grabs.PointerGrabMap.ImplicitGrab;
import dev.evvie.waylandcraft.utils.CursorShape;
import net.minecraft.world.phys.Vec3;

public class ResizeGrab extends PointerGrab {
	
	private final WindowDisplay window;
	private final WLCToplevel toplevel;
	private final Vec3 initialDisplayPos;
	
	private Vec3 initialSurfaceLocal;
	
	private final ResizeEdges edges;
	private final SurfaceGeometry initialGeometry;
	
	private int width;
	private int height;
	
	private boolean overrideCursor = false;
	
	public ResizeGrab(int button, WindowDisplay window, Vec3 startSurfaceLocal, ResizeEdges edges) {
		super(button);
		this.window = window;
		this.toplevel = (WLCToplevel) window.window;
		this.initialSurfaceLocal = startSurfaceLocal;
		this.edges = edges;
		this.initialGeometry = window.window.geometry;
		this.width = initialGeometry.width();
		this.height = initialGeometry.height();
		this.initialDisplayPos = window.origin();
	}
	
	public ResizeGrab(ImplicitGrab implicit, int edges) {
		this(implicit.button(), implicit.window(), implicit.startSurfaceLocal(), ResizeEdges.forNumber(edges));
	}
	
	public void setOverrideCursor() {
		overrideCursor = true;
	}
	
	@Override
	public void init() throws GrabDroppedException {
	}
	
	@Override
	public void release(boolean force) throws GrabDroppedException {
	}
	
	@Override
	public void moveWorld(Vec3 pos, Vec3 view, Vec3 up, float yRot, float xRot) throws GrabDroppedException {
		if(!window.isValid()) this.drop();
		if(overrideCursor) wlc.cursorShape = edges.getCursor();
		
		DisplayHitResult hitResult = window.intersect(pos, view);
		if(hitResult == null) return;
		
		int horizontal = edges.horizontalMult();
		int vertical = edges.verticalMult();
		
		Vec3 surfLocalInitial = window.worldToLocal(initialDisplayPos);
		Vec3 diff = hitResult.surfaceLocalOrigin.subtract(surfLocalInitial).subtract(initialSurfaceLocal);
		int dx = (int) diff.x * horizontal;
		int dy = (int) diff.y * vertical;
		
		int nwidth = initialGeometry.width() + dx;
		int nheight = initialGeometry.height() + dy;
		
		if(nwidth == width && nheight == height) return;
		if(nwidth < 1 || nheight < 1 || nwidth > 10000 || nheight > 10000) return;
		
		window.moveOrigin(initialDisplayPos);
		if(horizontal < 0) {
			window.pivot = window.pivot.add(window.localX().scale(-dx));
		}
		if(vertical < 0) {
			window.pivot = window.pivot.add(window.localY().scale(-dy));
		}
		
		wlc.bridge.resizeToplevelInteractive(toplevel, nwidth, nheight);
	}
	
	public static enum ResizeEdges {
		
		NONE(0, 0), TOP(0, -1), BOTTOM(0, 1), LEFT(-1, 0), TOP_LEFT(-1, -1), BOTTOM_LEFT(-1, 1), RIGHT(1, 0), TOP_RIGHT(1, -1), BOTTOM_RIGHT(1, 1);
		
		private int hor;
		private int ver;
		
		private ResizeEdges(int hor, int ver) {
			this.hor = hor;
			this.ver = ver;
		}
		
		/* I know these are supposed to be bitmasks. Too bad! */
		
		public static ResizeEdges forNumber(int num) {
			switch(num) {
			case 1: return TOP;
			case 2: return BOTTOM;
			case 4: return LEFT;
			case 5: return TOP_LEFT;
			case 6: return BOTTOM_LEFT;
			case 8: return RIGHT;
			case 9: return TOP_RIGHT;
			case 10: return BOTTOM_RIGHT;
			default: return NONE;
			}
		}
		
		public static ResizeEdges forFactors(int horizontal, int vertical) {
			int h = (horizontal == 0 ? 0 : (horizontal > 0 ? 1 : -1));
			int v = (vertical == 0 ? 0 : (vertical > 0 ? 1 : -1));
			
			for(ResizeEdges edges : ResizeEdges.values()) {
				if(edges.hor == h && edges.ver == v) return edges;
			}
			
			return ResizeEdges.NONE; // this really shouldn't happen
		}
		
		public CursorShape getCursor() {
			switch(this) {
			case TOP: return CursorShape.N_RESIZE;
			case BOTTOM: return CursorShape.S_RESIZE;
			case LEFT: return CursorShape.W_RESIZE;
			case TOP_LEFT: return CursorShape.NW_RESIZE;
			case BOTTOM_LEFT: return CursorShape.SW_RESIZE;
			case RIGHT: return CursorShape.E_RESIZE;
			case TOP_RIGHT: return CursorShape.NE_RESIZE;
			case BOTTOM_RIGHT: return CursorShape.SE_RESIZE;
			default: return CursorShape.DEFAULT;
			}
		}
		
		public int horizontalMult() {
			return hor;
		}
		
		public int verticalMult() {
			return ver;
		}
		
	}
	
}
