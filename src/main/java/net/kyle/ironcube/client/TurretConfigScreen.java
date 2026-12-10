package net.kyle.ironcube.client;

import net.kyle.ironcube.TurretConfig;
import net.kyle.ironcube.screen.TurretSettings;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

/** Opened from the mod list: which targets turrets may use. Locked on someone else's server, which decides that itself. */
public class TurretConfigScreen extends Screen {
	/** Translation key endings in TurretSettings order. */
	private static final String[] NAMES = {"phantoms", "hostiles", "players"};
	private static final int BUTTON_WIDTH = 220;

	private final Screen parent;

	public TurretConfigScreen(Screen parent) {
		super(Text.translatable("config.ironcube.title"));
		this.parent = parent;
	}

	private boolean isRemoteServer() {
		return client.world != null && !client.isIntegratedServerRunning();
	}

	@Override
	protected void init() {
		int left = (width - BUTTON_WIDTH) / 2;
		for (int kind = TurretSettings.PHANTOMS; kind <= TurretSettings.PLAYERS; kind++) {
			int id = kind;
			ButtonWidget button = addDrawableChild(ButtonWidget.builder(getLabel(kind), pressed -> {
				TurretConfig.setAllowed(id, !TurretConfig.isAllowed(id));
				pressed.setMessage(getLabel(id));
			}).dimensions(left, 50 + kind * 24, BUTTON_WIDTH, 20).build());
			button.active = !isRemoteServer();
		}
		addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, pressed -> close())
			.dimensions(left, height - 32, BUTTON_WIDTH, 20)
			.build());
	}

	/** A remote server's values are unknown here, so the local ones are not shown as if they were its own. */
	private Text getLabel(int kind) {
		Text value = isRemoteServer() ? Text.translatable("config.ironcube.server")
			: TurretConfig.isAllowed(kind) ? ScreenTexts.ON : ScreenTexts.OFF;
		return Text.translatable("config.ironcube.allow_" + NAMES[kind], value);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 20, 0xFFFFFF);
	}

	@Override
	public void close() {
		client.setScreen(parent);
	}
}
