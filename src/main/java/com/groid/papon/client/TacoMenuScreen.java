package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The reformed Chef Papon's menu: a slate in a wooden frame under a string of papel picado (tools/tacos.py), four tacos, their prices crossed out, GRATIS after every one. Click
 * anywhere on one and he makes it (TacoVendorEntity#order); the board closes.
 */
public class TacoMenuScreen extends Screen {
    private static final ResourceLocation BOARD = PaponMod.id("textures/gui/taco_menu.png");
    private static final String[] PRICES = {"$45", "$55", "$40", "$35"};
    private static final int W = 256, H = 212, ROW_W = 236, ROW_H = 32, STEP = 33, FIRST = 52, BTN_W = 54, BTN_H = 16;
    private final int vendorId;
    private int left, top;

    public TacoMenuScreen(int vendorId) {
        super(Component.translatable("menu.papon.tacos.title"));
        this.vendorId = vendorId;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        for (int i = 0; i < ModItems.TACOS.size(); i++) addRenderableWidget(new Row(i));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.blit(BOARD, left, top, 0, 0, W, H, 512, 256);
        g.drawCenteredString(font, title.copy().withStyle(ChatFormatting.BOLD), left + W / 2, top + 27, 0xFFF4D35E);
        g.drawCenteredString(font, Component.translatable("menu.papon.tacos.subtitle"), left + W / 2, top + 39, 0xFFE8E4D8);
        g.pose().pushPose();
        g.pose().translate(left + W / 2F, top + 190, 0);
        g.pose().scale(0.88F, 0.88F, 1);
        g.drawCenteredString(font, Component.translatable("menu.papon.tacos.footer").withStyle(ChatFormatting.ITALIC), 0, 0, 0xFF9FB0A8);
        g.pose().popPose();
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    /** One of the see-through pieces beside the board on its sheet. */
    private static void chalk(GuiGraphics g, int x, int y, int v, int w, int h) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(BOARD, x, y, 260, v, w, h, 512, 256);
    }

    /** One of the four: the taco twice its size, what it is, what is in it, what it used to cost. */
    private class Row extends AbstractButton {
        private final int taco;
        private final ItemStack stack;
        /** How far it has come up to the mouse, 0 to 1. */
        private float up;

        Row(int taco) {
            super(left + (W - ROW_W) / 2, top + FIRST + taco * STEP, ROW_W, ROW_H, ModItems.TACOS.get(taco).get().getDescription());
            this.taco = taco;
            stack = new ItemStack(ModItems.TACOS.get(taco).get());
        }

        @Override
        public void onPress() {
            PaponNetwork.orderTaco(vendorId, taco);
            onClose();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            boolean on = isHoveredOrFocused();
            up += ((on ? 1 : 0) - up) * 0.35F;
            int x = getX(), y = getY();
            if (on) chalk(g, x, y, 0, ROW_W, ROW_H);
            float size = 2 + 0.25F * up, bob = up * Mth.sin((net.minecraft.Util.getMillis() % 100000L) / 160F);
            g.pose().pushPose();
            g.pose().translate(x + 21, y + 15 - up + bob, 0);
            g.pose().scale(size, size, 1);
            g.renderItem(stack, -8, -8);
            g.pose().popPose();
            int tx = x + 44;
            g.drawString(font, getMessage(), tx, y + 2, on ? 0xFFFFE9A6 : 0xFFFFFFFF);
            g.drawString(font, Component.translatable("menu.papon.tacos.in." + taco), tx, y + 12, 0xFFA9B8AF);
            // the old price, chalked out, and the new one
            g.drawString(font, PRICES[taco], tx, y + 22, 0xFF8E9A93);
            int pw = font.width(PRICES[taco]);
            g.fill(tx - 2, y + 25, tx + pw + 2, y + 26, 0xFFE05A4E);
            g.drawString(font, Component.translatable("menu.papon.tacos.free").withStyle(ChatFormatting.BOLD), tx + pw + 7, y + 22, 0xFF7BE06A);
            int bx = x + ROW_W - BTN_W - 6, by = y + (ROW_H - BTN_H) / 2;
            chalk(g, bx, by, on ? 60 : 40, BTN_W, BTN_H);
            Component order = Component.translatable("menu.papon.tacos.order");
            g.drawString(font, order, bx + (BTN_W - font.width(order)) / 2 + 1, by + 4, on ? 0xFF4A2A12 : 0xFFF0EBDC, false);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }
}
