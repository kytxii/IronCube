package net.kyle.ironcube.screen;

import net.kyle.ironcube.IronCube;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** The turrets' twelve ammo slots on a panel matching the machine, with a sidebar of setting toggles beside it. */
public class AmmoScreen<T extends AmmoScreenHandler> extends HandledScreen<T> {
	private static final int BUTTON_SIZE = 20;
	private static final int BUTTON_STEP = 22;
	private static final int SIDEBAR_GAP = 2;
	private static final int SIDEBAR_WIDTH = 62;
	/** Top of the first targeting button, under the sidebar's heading. */
	private static final int TARGETS_TOP = 18;
	/** Icons and names in TurretSettings order. */
	private static final Item[] ICONS = {Items.PHANTOM_MEMBRANE, Items.ZOMBIE_HEAD, Items.PLAYER_HEAD, Items.SHIELD};
	private static final String[] NAMES = {"phantoms", "hostiles", "players", "team_only"};
	/** Where the switch faces start in the texture: on, off, then both hovered, 22 apart. */
	private static final int SWITCH_V = 160;
	private static final int TEXT_COLOR = 0xE8E8DC;
	private static final int READOUT_COLOR = 0x6CFF7A;

	/** One texture per turret, named after its screen handler: main panel, sidebar and switch faces. */
	private final Identifier texture;

	private final ButtonWidget[] buttons = new ButtonWidget[ICONS.length];

	public AmmoScreen(T handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		texture = IronCube.id("textures/gui/container/" + Registries.SCREEN_HANDLER.getId(handler.getType()).getPath() + ".png");
		backgroundHeight = 151;
		titleX = 12;
		playerInventoryTitleY = backgroundHeight - 94;
	}

	/** A forbidden kind shows as off whatever the turret has saved. */
	private boolean isOn(int index) {
		return handler.getSetting(index) && !handler.isForbidden(index);
	}

	@Override
	protected void init() {
		super.init();
		for (int i = 0; i < buttons.length; i++) {
			int id = i;
			buttons[i] = addDrawableChild(ButtonWidget.builder(Text.empty(), button -> client.interactionManager.clickButton(handler.syncId, id))
				.dimensions(buttonX(i), buttonY(i), BUTTON_SIZE, BUTTON_SIZE)
				.build());
		}
	}

	private int sidebarX() {
		return x + backgroundWidth + SIDEBAR_GAP;
	}

	/** The targeting toggles stack on the sidebar's left; team access sits in its bottom right corner. */
	private int buttonX(int index) {
		return index == TurretSettings.TEAM_ONLY ? sidebarX() + SIDEBAR_WIDTH - BUTTON_SIZE - 6 : sidebarX() + 6;
	}

	private int buttonY(int index) {
		return index == TurretSettings.TEAM_ONLY ? y + backgroundHeight - BUTTON_SIZE - 6 : y + TARGETS_TOP + index * BUTTON_STEP;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		for (int i = 0; i < buttons.length; i++) {
			boolean forbidden = handler.isForbidden(i);
			boolean ownerOnly = handler.isOwnerOnly(i);
			buttons[i].active = !forbidden && !ownerOnly;
			MutableText tooltip = Text.translatable(isOn(i) ? "gui.ironcube.turret.on" : "gui.ironcube.turret.off",
				Text.translatable("gui.ironcube.turret." + NAMES[i]));
			if (forbidden) tooltip.append("\n").append(Text.translatable("gui.ironcube.turret.forbidden"));
			if (ownerOnly) tooltip.append("\n").append(Text.translatable("gui.ironcube.turret.owner_only"));
			buttons[i].setTooltip(Tooltip.of(tooltip));
		}
		super.render(context, mouseX, mouseY, delta);
		for (int i = 0; i < buttons.length; i++) {
			// Painted over the vanilla button, which is only there for its clicks and tooltip.
			int u = (isOn(i) ? 0 : 22) + (buttons[i].active && buttons[i].isHovered() ? 44 : 0);
			context.drawTexture(texture, buttons[i].getX(), buttons[i].getY(), u, SWITCH_V, BUTTON_SIZE, BUTTON_SIZE);
			context.drawItem(new ItemStack(ICONS[i]), buttons[i].getX() + 2, buttons[i].getY() + 2);
			if (handler.isForbidden(i)) {
				// Greyed out, above the item's own depth.
				context.fill(RenderLayer.getGuiOverlay(), buttons[i].getX() + 1, buttons[i].getY() + 1,
					buttons[i].getX() + BUTTON_SIZE - 1, buttons[i].getY() + BUTTON_SIZE - 1, 0xB0202020);
			}
		}
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	/** The sidebar sits outside the panel; without this, clicking it while holding a stack would throw it out. */
	@Override
	protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button) {
		boolean onSidebar = mouseX >= left + backgroundWidth && mouseX < left + backgroundWidth + SIDEBAR_GAP + SIDEBAR_WIDTH
			&& mouseY >= top && mouseY < top + backgroundHeight;
		return !onSidebar && super.isClickOutsideBounds(mouseX, mouseY, left, top, button);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, titleX, titleY, READOUT_COLOR, false);
		context.drawText(textRenderer, playerInventoryTitle, playerInventoryTitleX, playerInventoryTitleY, TEXT_COLOR, true);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		int x = (width - backgroundWidth) / 2;
		int y = (height - backgroundHeight) / 2;
		context.drawTexture(texture, x, y, 0, 0, backgroundWidth, backgroundHeight);
		context.drawTexture(texture, sidebarX(), y, backgroundWidth, 0, SIDEBAR_WIDTH, backgroundHeight);
		context.drawText(textRenderer, Text.translatable("gui.ironcube.turret.targeting"), sidebarX() + 6, y + 6, READOUT_COLOR, false);
	}
}
