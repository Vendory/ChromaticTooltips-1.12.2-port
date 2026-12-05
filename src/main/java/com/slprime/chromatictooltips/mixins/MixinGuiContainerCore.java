package com.slprime.chromatictooltips.mixins;

import java.util.List;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraftforge.fml.client.config.GuiUtils;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CoFH Core / Thermal GUIs draw tooltips themselves and never fire a Forge event. The call is redirected to
 * {@code GuiUtils.drawHoveringText}, which fires RenderTooltipEvent.Pre, where ChromaticTooltips takes over.
 * Does nothing if the target class or method is missing.
 */
@Pseudo
@Mixin(targets = "cofh.core.gui.GuiContainerCore", remap = false)
public abstract class MixinGuiContainerCore extends GuiContainer {

    protected MixinGuiContainerCore(Container inventorySlotsIn) {
        super(inventorySlotsIn);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Inject(method = "drawTooltipHoveringText", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void chromatictooltips$drawTooltip(List list, int x, int y, FontRenderer font, CallbackInfo ci) {

        if (list == null || list.isEmpty()) {
            return;
        }

        try {
            GuiUtils.drawHoveringText((List<String>) list, x, y, this.width, this.height, -1, font);
            ci.cancel();
        } catch (RuntimeException | LinkageError e) {
            // fall back to the original drawing
        }
    }

}
