package com.pvpsense.gui;

import com.pvpsense.PvpSenseMod;
import com.pvpsense.core.Module;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Vanilla-styled config screen. Left panel: module list (name selects, ON/OFF toggles),
 * scrollable with the mouse wheel when it doesn't fit the window. Right panel: text
 * fields for the selected module's settings. Save applies fields + writes config.
 */
public class PvpSenseScreen extends Screen {

	private static final int ROW_HEIGHT = 24;
	private static final int NAME_WIDTH = 120;
	private static final int TOGGLE_WIDTH = 40;
	private static final int FIELD_WIDTH = 160;
	private static final int PANEL_TOP = 40;
	private static final int LEFT_X = 20;
	private static final int RIGHT_X = LEFT_X + NAME_WIDTH + TOGGLE_WIDTH + 40;
	private static final int FIELD_TOP = PANEL_TOP + 16;
	private static final int FIELD_SPACING = ROW_HEIGHT + 10;

	private final PvpSenseMod mod;
	private Module selected;
	// field <-> setting pairs of the currently shown right panel, applied on Save
	private final List<TextFieldWidget> fields = new ArrayList<>();
	private List<Module.Setting> shownSettings = List.of();

	// left-panel scroll: one pair of buttons per module, repositioned/hidden on scroll
	private final List<ClickableWidget> nameButtons = new ArrayList<>();
	private final List<ClickableWidget> toggleButtons = new ArrayList<>();
	private int scrollOffset = 0;
	private int listBottom;

	public PvpSenseScreen(PvpSenseMod mod) {
		super(Text.literal("PvPSense"));
		this.mod = mod;
		this.selected = mod.moduleManager.all().get(0);
	}

	@Override
	protected void init() {
		fields.clear();
		nameButtons.clear();
		toggleButtons.clear();
		listBottom = this.height - 40; // leave room for the Save button

		// left panel — module list, positioned by applyScroll() below
		for (Module module : mod.moduleManager.all()) {
			ButtonWidget nameButton = ButtonWidget.builder(nameLabel(module), b -> {
				selected = module;
				this.clearAndInit();
			}).dimensions(LEFT_X, PANEL_TOP, NAME_WIDTH, 20).build();

			ButtonWidget toggleButton = ButtonWidget.builder(toggleLabel(module), b -> {
				module.setEnabled(!module.isEnabled());
				b.setMessage(toggleLabel(module));
			}).dimensions(LEFT_X + NAME_WIDTH + 4, PANEL_TOP, TOGGLE_WIDTH, 20).build();

			this.addDrawableChild(nameButton);
			this.addDrawableChild(toggleButton);
			nameButtons.add(nameButton);
			toggleButtons.add(toggleButton);
		}
		clampScroll();
		applyScroll();

		// right panel — settings of selected module
		int fieldY = FIELD_TOP;
		shownSettings = selected.settings();
		for (Module.Setting setting : shownSettings) {
			TextFieldWidget field = new TextFieldWidget(this.textRenderer, RIGHT_X, fieldY, FIELD_WIDTH, 18, Text.literal(setting.label()));
			field.setText(setting.get().get());
			this.addDrawableChild(field);
			fields.add(field);
			fieldY += FIELD_SPACING;
		}

		// save button
		this.addDrawableChild(ButtonWidget.builder(Text.literal("Save"), b -> {
			applyFields();
			mod.config.save();
			this.close();
		}).dimensions((this.width - 100) / 2, this.height - 28, 100, 20).build());
	}

	private int maxScroll() {
		int contentHeight = mod.moduleManager.all().size() * ROW_HEIGHT;
		int visibleHeight = listBottom - PANEL_TOP;
		return Math.max(0, contentHeight - visibleHeight);
	}

	private void clampScroll() {
		scrollOffset = MathHelper.clamp(scrollOffset, 0, maxScroll());
	}

	/** Repositions/hides the module rows per scrollOffset. No scissor clip — just visible=false past the edges. */
	private void applyScroll() {
		for (int i = 0; i < nameButtons.size(); i++) {
			int y = PANEL_TOP + i * ROW_HEIGHT - scrollOffset;
			boolean visible = y + 20 > PANEL_TOP && y < listBottom;
			nameButtons.get(i).setY(y);
			toggleButtons.get(i).setY(y);
			nameButtons.get(i).visible = visible;
			toggleButtons.get(i).visible = visible;
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		boolean overList = mouseX >= LEFT_X && mouseX <= LEFT_X + NAME_WIDTH + TOGGLE_WIDTH + 4
				&& mouseY >= PANEL_TOP && mouseY <= listBottom;
		if (overList) {
			scrollOffset -= (int) (verticalAmount * (ROW_HEIGHT / 2.0));
			clampScroll();
			applyScroll();
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	private void applyFields() {
		for (int i = 0; i < fields.size(); i++) {
			shownSettings.get(i).set().accept(fields.get(i).getText());
		}
	}

	private Text nameLabel(Module module) {
		return Text.literal((module == selected ? "> " : "") + module.displayName());
	}

	private Text toggleLabel(Module module) {
		return Text.literal(module.isEnabled() ? "ON" : "OFF");
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		this.renderBackground(context, mouseX, mouseY, delta);
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 15, 0xFFFFFF);

		// scrollbar — only drawn when the list doesn't fit, so it doubles as a scroll hint
		int maxScroll = maxScroll();
		if (maxScroll > 0) {
			int trackX = LEFT_X + NAME_WIDTH + TOGGLE_WIDTH + 10;
			int visibleHeight = listBottom - PANEL_TOP;
			context.fill(trackX, PANEL_TOP, trackX + 2, listBottom, 0x55FFFFFF);
			int thumbHeight = Math.max(10, visibleHeight * visibleHeight / (visibleHeight + maxScroll));
			int thumbY = PANEL_TOP + (visibleHeight - thumbHeight) * scrollOffset / maxScroll;
			context.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, 0xFFFFFFFF);
		}

		// right panel header + labels above each field
		context.drawTextWithShadow(this.textRenderer, Text.literal(selected.displayName()), RIGHT_X, PANEL_TOP, 0xFFD700);
		int labelY = FIELD_TOP - 10;
		for (Module.Setting setting : shownSettings) {
			context.drawTextWithShadow(this.textRenderer, Text.literal(setting.label()), RIGHT_X, labelY, 0xAAAAAA);
			labelY += FIELD_SPACING;
		}
		if (shownSettings.isEmpty()) {
			context.drawTextWithShadow(this.textRenderer, Text.literal("No settings"), RIGHT_X, FIELD_TOP, 0x888888);
		}

		// hover tooltip describing the module under the cursor (Tweakeroo-style)
		for (int i = 0; i < nameButtons.size(); i++) {
			ClickableWidget btn = nameButtons.get(i);
			if (btn.visible && btn.isMouseOver(mouseX, mouseY)) {
				Text desc = mod.moduleManager.all().get(i).description();
				context.drawOrderedTooltip(this.textRenderer,
						this.textRenderer.wrapLines(desc, 220), mouseX, mouseY);
				break;
			}
		}
	}

	@Override
	public void removed() {
		mod.config.save(); // toggles persist even without pressing Save
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
