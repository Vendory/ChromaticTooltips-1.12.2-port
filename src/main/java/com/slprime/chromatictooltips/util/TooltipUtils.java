package com.slprime.chromatictooltips.util;

import java.awt.Point;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.slprime.chromatictooltips.ChromaticTooltips;
import com.slprime.chromatictooltips.api.TooltipModifier;
import com.slprime.chromatictooltips.config.GeneralConfig;

import net.minecraftforge.fml.common.eventhandler.Event;

public class TooltipUtils {

    private static class GuiHook extends GuiScreen {

        public void incZLevel(float f) {
            this.zLevel += f;
        }

    }

    protected static Predicate<String> tooltipBlacklistLinesPattern = ln -> false;
    protected static final Pattern COLOR_CODES_PATTERN = Pattern
        .compile("^\\s*§([0-9A-F]).*", Pattern.CASE_INSENSITIVE);
    private static final int ALT_HASH = 1 << 27;
    private static final int SHIFT_HASH = 1 << 26;
    private static final int CTRL_HASH = 1 << 25;
    private static final GuiHook gui = new GuiHook();

    public static Minecraft mc() {
        return Minecraft.getMinecraft();
    }

    public static void bindTexture(ResourceLocation resourceLocation) {
        final net.minecraft.client.renderer.texture.TextureManager manager = mc() != null ? mc().getTextureManager()
            : null;

        if (manager != null) {
            manager.bindTexture(resourceLocation);
        }
    }

    public static String translate(String key, Object... params) {
        return I18n.format(ChromaticTooltips.MODID + "." + key, params);
    }

    public static boolean postEvent(Event event) {
        return MinecraftForge.EVENT_BUS.post(event);
    }

    public static void registerEventListener(Object listener) {
        MinecraftForge.EVENT_BUS.register(listener);
    }

    public static GuiContainer getGuiContainer() {
        return mc().currentScreen instanceof GuiContainer gui ? gui : null;
    }

    public static InventoryPlayer getPlayerInventory() {
        final EntityPlayerSP thePlayer = mc().player;
        return thePlayer == null ? null : thePlayer.inventory;
    }

    public static void incZLevel(float delta) {
        gui.incZLevel(delta);
        GlStateManager.translate(0f, 0f, delta);
    }

    public static RenderItem getItemRenderer() {
        return mc().getRenderItem();
    }

    public static Point getMousePosition() {
        final ScaledResolution res = getScaledResolution();
        final Minecraft mc = mc();
        return new Point(
            Mouse.getX() * res.getScaledWidth() / mc.displayWidth,
            res.getScaledHeight() - Mouse.getY() * res.getScaledHeight() / mc.displayHeight - 1);
    }

    public static ScaledResolution getScaledResolution() {
        final Minecraft mc = mc();
        return new ScaledResolution(mc);
    }

    public static int getTooltipScale() {
        return Math.max(1, getScaledResolution().getScaleFactor() + GeneralConfig.scaleFactor);
    }

    public static TooltipModifier getActiveModifier() {
        if (TooltipUtils.isShiftKeyDown()) {
            return TooltipModifier.SHIFT;
        } else if (TooltipUtils.isCtrlKeyDown()) {
            return TooltipModifier.CTRL;
        } else if (TooltipUtils.isAltKeyDown()) {
            return TooltipModifier.ALT;
        }
        return TooltipModifier.NONE;
    }

    public static String applyBaseColorIfAbsent(String str, TextFormatting baseColor) {

        if (!TooltipUtils.COLOR_CODES_PATTERN.matcher(str)
            .find()) {
            return baseColor + str;
        }

        return str;
    }

    public static int getColorCodeIndex(String str) {
        final Matcher matcher = COLOR_CODES_PATTERN.matcher(str);

        if (matcher.matches()) {
            return "0123456789abcdef".indexOf(
                matcher.group(1)
                    .toLowerCase());
        }

        return 15;
    }

    public static void reloadBlacklistPatterns() {
        TooltipUtils.tooltipBlacklistLinesPattern = ln -> false;

        for (String rule : GeneralConfig.tooltipBlacklistLines) {
            try {
                final Pattern pattern = Pattern.compile(rule, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
                TooltipUtils.tooltipBlacklistLinesPattern = TooltipUtils.tooltipBlacklistLinesPattern.or(
                    ln -> pattern.matcher(ln)
                        .find());
            } catch (Exception ignored) {}
        }

    }

    public static boolean isBlacklistedLine(String line) {
        return TooltipUtils.tooltipBlacklistLinesPattern.test(TextFormatting.getTextWithoutFormattingCodes(line));
    }

    public static boolean isAltKeyDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
    }

    public static boolean isShiftKeyDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    public static boolean isCtrlKeyDown() {
        if (Minecraft.IS_RUNNING_ON_MAC) {
            return Keyboard.isKeyDown(Keyboard.KEY_LMETA) || Keyboard.isKeyDown(Keyboard.KEY_RMETA);
        }
        return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
    }

    public static int getMetaHash() {
        int hash = 0;

        if (isAltKeyDown()) {
            hash = hash | ALT_HASH;
        }

        if (isShiftKeyDown()) {
            hash = hash | SHIFT_HASH;
        }

        if (isCtrlKeyDown()) {
            hash = hash | CTRL_HASH;
        }

        return hash;
    }

}
