package mcp.mobius.waila.gui.screen;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import mcp.mobius.waila.buildconst.Tl;
import mcp.mobius.waila.gui.widget.ConfigListWidget;
import mcp.mobius.waila.gui.widget.value.ConfigValue;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;

import static mcp.mobius.waila.util.DisplayUtil.createButton;

public abstract class ConfigScreen extends YesIAmSureTheClientInstanceIsPresentByTheTimeIUseItScreen {

    protected final Screen parent;
    protected final @Nullable Runnable saver;
    protected final @Nullable Runnable canceller;

    private boolean showEscWarning = true;
    private long lastEscPressTime = 0;
    private int escPressed = 0;

    @SuppressWarnings("unchecked")
    private final List<GuiEventListener> children = (List<GuiEventListener>) children();
    protected ConfigListWidget options;

    private final List<FormattedCharSequence> tooltip = new ArrayList<>();

    protected boolean cancelled;

    public ConfigScreen(Screen parent, Component title, @Nullable Runnable saver, @Nullable Runnable canceller) {
        super(title);

        this.parent = parent;
        this.saver = saver;
        this.canceller = canceller;
    }

    public ConfigScreen(Screen parent, Component title) {
        this(parent, title, null, null);
    }

    @Override
    public void init() {
        super.init();

        if (options == null) {
            options = getOptions();
        }

        options.init();
        addWidget(options);

        if (saver != null && canceller != null) {
            addRenderableWidget(createButton(width / 2 - 102, height - 25, 100, 20, CommonComponents.GUI_DONE, w -> {
                if (options.save(false)) {
                    saver.run();
                    onClose();
                }
            }));
            addRenderableWidget(createButton(width / 2 + 2, height - 25, 100, 20, CommonComponents.GUI_CANCEL, w -> {
                cancelled = true;
                canceller.run();
                onClose();
            }));
        } else {
            addRenderableWidget(createButton(width / 2 - 50, height - 25, 100, 20, CommonComponents.GUI_DONE, w -> {
                if (options.save(false)) {
                    onClose();
                }
            }));
        }
    }

    @Override
    public void setInitialFocus(GuiEventListener widget) {
        super.setInitialFocus(widget);
    }

    protected void renderForeground(GuiGraphics ctx, int rowLeft, int rowWidth, int mouseX, int mouseY, float partialTicks) {
        ctx.drawString(font, title, rowLeft, 12, 0xFFFFFF);
    }

    @Override
    public void tick() {
        options.tick();
    }

    @Override
    public void render(@NotNull GuiGraphics ctx, int mouseX, int mouseY, float partialTicks) {
        super.render(ctx, mouseX, mouseY, partialTicks);

        options.render(ctx, mouseX, mouseY, partialTicks);
        renderForeground(ctx, options.getRowLeft(), options.getRowWidth(), mouseX, mouseY, partialTicks);

        var hovered = options.getChildAt(mouseX, mouseY).orElse(null);
        if (hovered instanceof ConfigValue<?, ?> value) {
            tooltip.clear();
            var x = options.getRowRight() + 5;
            if (width <= x + 200) {
                value.fillTooltip(tooltip, 250);
                ctx.renderTooltip(font, tooltip, mouseX, mouseY);
            } else {
                value.fillTooltip(tooltip, Math.min(250, width - x - 10));
                var rowTop = options.getRowTop(value.index());
                var y = (rowTop + (options.getRowBottom(value.index()) - rowTop) / 2) - (tooltip.size() * font.lineHeight / 2);
                y = Math.max(y, options.getY() + 5);
                y = Math.min(y, options.getBottom() - 5 - (tooltip.size() * font.lineHeight));
                var tipY = y;
                ctx.renderTooltip(font, tooltip, (guiWidth, guiHeight, mx, my, tooltipWidth, tooltipHeight) -> new Vector2i(x, tipY), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        if (showEscWarning) {
            var now = System.currentTimeMillis();
            if ((now - lastEscPressTime) > 2 * 1000) {
                escPressed = 0;
            }

            lastEscPressTime = now;
            escPressed++;
            if (escPressed > 5) {
                minecraft.getToastManager().addToast(new SystemToast(
                    SystemToast.SystemToastId.PACK_COPY_FAILURE,
                    Component.translatable(Tl.Gui.EscWarning.UMM),
                    Component.translatable(Tl.Gui.EscWarning.LMAO,
                        CommonComponents.GUI_DONE.copy().withStyle(ChatFormatting.GOLD),
                        CommonComponents.GUI_CANCEL.copy().withStyle(ChatFormatting.DARK_PURPLE))
                ));
                showEscWarning = false;
                escPressed = 0;
            }
        }

        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (options.enableSearchBox && Screen.hasControlDown() && keyCode == InputConstants.KEY_F) {
            options.search();
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) {
            showEscWarning = true;
        }

        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    public void addListener(GuiEventListener listener) {
        children.add(listener);
    }

    public abstract ConfigListWidget getOptions();

}
