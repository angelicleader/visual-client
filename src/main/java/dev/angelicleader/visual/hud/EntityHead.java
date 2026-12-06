package dev.angelicleader.visual.hud;

import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Flat 2D head of an entity, as the reference Target HUD shows it (07:45): a player's skin face + hat layer, or the
 * face square (u 8..16, v 8..16 - the head cube's front in every humanoid / most mob textures) of a mob's texture.
 * A plain texture blit: no 3D picture-in-picture render (that path left stray magnified texture blocks on screen).
 */
public final class EntityHead {
	private EntityHead() {
	}

	/** Draws the head into the square (x, y, size); returns false when no texture could be resolved. */
	public static boolean draw(GuiGraphicsExtractor g, LivingEntity e, float x, float y, float size) {
		if (e instanceof AbstractClientPlayer player) {
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale(size / 8f, size / 8f);
			PlayerFaceExtractor.extractRenderState(g, player.getSkin(), 0, 0, 8);
			g.pose().popMatrix();
			return true;
		}
		Identifier tex = textureOf(e);
		if (tex == null) {
			return false;
		}
		int tw = 64;
		int th = 64;
		try {
			AbstractTexture t = Minecraft.getInstance().getTextureManager().getTexture(tex);
			GpuTexture gpu = t.getTexture();
			tw = gpu.getWidth(0);
			th = gpu.getHeight(0);
		} catch (RuntimeException ignored) {
			// texture not uploaded yet: assume the 64x64 humanoid layout
		}
		if (tw < 32 || th < 16) {
			return false;
		}
		// the head cube is 8 units wide in texture pixels at the layout's base size (64 px wide textures);
		// HD textures scale it up
		float unit = tw / 64f;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size / 64f, size / 64f);
		g.blit(tex, 0, 0, 64, 64, 8 * unit / tw, 16 * unit / tw, 8 * unit / th, 16 * unit / th);
		if (tw >= 64) {
			g.blit(tex, 0, 0, 64, 64, 40 * unit / tw, 48 * unit / tw, 8 * unit / th, 16 * unit / th);
		}
		g.pose().popMatrix();
		return true;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static @Nullable Identifier textureOf(LivingEntity e) {
		try {
			EntityRenderer<?, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
			if (renderer instanceof LivingEntityRenderer living) {
				Object state = ((EntityRenderer) living).createRenderState(e, 1f);
				return living.getTextureLocation((net.minecraft.client.renderer.entity.state.LivingEntityRenderState) state);
			}
		} catch (RuntimeException ignored) {
			// renderer without a single texture
		}
		return null;
	}
}
