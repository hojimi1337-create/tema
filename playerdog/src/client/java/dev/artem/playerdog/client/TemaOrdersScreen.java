package dev.artem.playerdog.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class TemaOrdersScreen extends Screen {
    public TemaOrdersScreen() {
        super(Component.literal("Приказы для Темы"));
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int y = Math.max(35, this.height / 2 - 88);
        addOrderButton(center, y, "Добудь дерево", "tema task wood");
        addOrderButton(center, y + 28, "Добудь еды", "tema task food");
        addOrderButton(center, y + 56, "Сходи в шахту", "tema task mine");
        addOrderButton(center, y + 84, "Это твоя кровать (смотри на неё)", "tema bed");
        addOrderButton(center, y + 112, "Покормить (еда в руке)", "tema feed");
        addOrderButton(center, y + 140, "Вернись ко мне", "tema follow");
        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> this.onClose())
                .bounds(center - 100, y + 168, 200, 20).build());
    }

    private void addOrderButton(int center, int y, String label, String command) {
        this.addRenderableWidget(Button.builder(Component.literal(label), button -> sendCommand(command))
                .bounds(center - 120, y, 240, 22).build());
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
        // Avoid the once-per-frame blur pipeline on 1.21.11.
        graphics.fill(0, 0, this.width, this.height, 0xD0101018);
        graphics.drawCenteredString(this.font, Component.literal("ПРИКАЗЫ ДЛЯ ТЕМЫ"), this.width / 2, 17, 0xFFFFD27A);
        graphics.drawCenteredString(this.font, Component.literal("Для кровати: наведи прицел на неё и нажми кнопку."), this.width / 2, this.height - 18, 0xFFDDDDDD);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
