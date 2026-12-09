package net.kyle.ironcube.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Placeholder GUI for the turrets' five ammo slots: the vanilla hopper background fits. */
public class AmmoScreen<T extends AmmoScreenHandler> extends HandledScreen<T> {
	private static final Identifier TEXTURE = Identifier.ofVanilla("textures/gui/container/hopper.png");

	public AmmoScreen(T handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		backgroundHeight = 133;
		playerInventoryTitleY = backgroundHeight - 94;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		int x = (width - backgroundWidth) / 2;
		int y = (height - backgroundHeight) / 2;
		context.drawTexture(TEXTURE, x, y, 0, 0, backgroundWidth, backgroundHeight);
	}
}
