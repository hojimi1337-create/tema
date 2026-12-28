package dev.artem.playerdog.client;

import dev.artem.playerdog.entity.PlayerDogEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class TemaStatusScreen extends Screen {
    public TemaStatusScreen() {
        super(Component.literal("Тема — состояние"));
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int bottom = this.height / 2 + 72;
        this.addRenderableWidget(Button.builder(Component.literal("Покормить (еда в руке)"), button -> sendCommand("tema feed"))
                .bounds(center - 100, bottom, 200, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> this.onClose())
                .bounds(center - 100, bottom + 25, 200, 20).build());
    }

    private void sendCommand(String command) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.connection.sendCommand(command);
        }
        client.setScreen(null);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // Draw an opaque menu background directly. Calling renderBackground here
        // triggers the 1.21.11 blur pipeline, which may only run once per frame.
        graphics.fill(0, 0, this.width, this.height, 0xD0101018);
        int panelWidth = 300;
        int panelHeight = 178;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2 - 5;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xFF202028);
        graphics.fill(left, top, left + panelWidth, top + 2, 0xFFB88A45);
        graphics.drawCenteredString(this.font, Component.literal("ТЕМА — СОСТОЯНИЕ"), this.width / 2, top + 12, 0xFFFFD27A);

        PlayerDogEntity tema = PlayerDogClient.findTema();
        if (tema == null) {
            graphics.drawCenteredString(this.font, Component.literal("Тема не найден рядом."), this.width / 2, top + 55, 0xFFFFFFFF);
            graphics.drawCenteredString(this.font, Component.literal("Проверь, что он существует в этом мире."), this.width / 2, top + 72, 0xFFB8B8B8);
        } else {
            int x = left + 22;
            int y = top + 40;
            graphics.drawString(this.font, Component.literal("Здоровье: " + Math.ceil(tema.getHealth()) + " / " + Math.ceil(tema.getMaxHealth())), x, y, 0xFFFFFFFF);
            drawBar(graphics, x, y + 13, 256, tema.getHealth() / Math.max(1.0F, tema.getMaxHealth()), 0xFFCB4545);
            graphics.drawString(this.font, Component.literal("Голод: " + tema.getHungerValue() + " / 100"), x, y + 34, 0xFFFFFFFF);
            drawBar(graphics, x, y + 47, 256, tema.getHungerValue() / 100.0F, 0xFFE5AD45);
            graphics.drawString(this.font, Component.literal("Энергия: " + tema.getEnergyValue() + " / 100"), x, y + 68, 0xFFFFFFFF);
            drawBar(graphics, x, y + 81, 256, tema.getEnergyValue() / 100.0F, 0xFF57B9DB);

            String state = tema.isCorpse() ? "Состояние: погиб — /tema wakeup"
                    : tema.isExhausted() ? "Состояние: без сил, нужно поесть и поспать"
                    : tema.isSleepingInAssignedBed() ? "Состояние: спит в своей кровати"
                    : "Состояние: " + tema.getWorkOrderName();
            graphics.drawString(this.font, Component.literal(state), x, y + 104, 0xFFFFD27A);
            graphics.drawString(this.font, Component.literal("Голод и энергия заканчиваются за 1,5 дня."), x, y + 121, 0xFFB8B8B8);
        }

        super.render(graphics, mouseX, mouseY, delta);
    }

    private static void drawBar(GuiGraphics graphics, int x, int y, int width, float value, int color) {
        graphics.fill(x, y, x + width, y + 7, 0xFF414149);
        int fill = Math.max(0, Math.min(width, Math.round(width * value)));
        if (fill > 0) {
            graphics.fill(x, y, x + fill, y + 7, color);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
