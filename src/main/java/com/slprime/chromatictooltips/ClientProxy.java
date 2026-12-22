package com.slprime.chromatictooltips;

import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent;
import net.minecraftforge.common.config.ConfigManager;

import org.lwjgl.input.Keyboard;

import com.slprime.chromatictooltips.converter.DividerConverter;
import com.slprime.chromatictooltips.converter.DividerTextConverter;
import com.slprime.chromatictooltips.converter.EnergyUnitConverter;
import com.slprime.chromatictooltips.converter.ModifierConverter;
import com.slprime.chromatictooltips.enricher.ContextInfoEnricher;
import com.slprime.chromatictooltips.enricher.EnchantmentEnricher;
import com.slprime.chromatictooltips.enricher.FluidInfoEnricher;
import com.slprime.chromatictooltips.enricher.HotkeyEnricher;
import com.slprime.chromatictooltips.enricher.ItemInfoEnricher;
import com.slprime.chromatictooltips.enricher.ItemStatsEnricher;
import com.slprime.chromatictooltips.enricher.KeyboardModifierEnricher;
import com.slprime.chromatictooltips.enricher.ModInfoEnricher;
import com.slprime.chromatictooltips.enricher.OreDictionaryEnricher;
import com.slprime.chromatictooltips.enricher.StackSizeEnricher;
import com.slprime.chromatictooltips.enricher.TitleEnricher;
import com.slprime.chromatictooltips.handlers.FoodEffectsHandler;
import com.slprime.chromatictooltips.compat.hwyla.HwylaCompat;
import com.slprime.chromatictooltips.compat.mekanism.GasCompat;
import com.slprime.chromatictooltips.handlers.FoodStatsHandler;
import com.slprime.chromatictooltips.handlers.StackTooltipHandler;
import com.slprime.chromatictooltips.util.TooltipUtils;
import com.slprime.chromatictooltips.util.color.ItemColorExtractor;

import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class ClientProxy extends CommonProxy implements IResourceManagerReloadListener {

    public static final KeyBinding nextPage = new KeyBinding(
        "key.chromatictooltips.next_page",
        Keyboard.KEY_Z,
        "key.categories.chromatictooltips");
    public static final KeyBinding previousPage = new KeyBinding(
        "key.chromatictooltips.previous_page",
        Keyboard.KEY_NONE,
        "key.categories.chromatictooltips");
    protected static boolean nextPageIsPressed = false;
    protected static boolean previousPageIsPressed = false;

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);

        TooltipUtils.registerEventListener(this);
        TooltipUtils.registerEventListener(new TooltipEventHandler());
        TooltipUtils.registerEventListener(new StackTooltipHandler());
        TooltipUtils.registerEventListener(new FoodEffectsHandler());
        TooltipUtils.registerEventListener(new FoodStatsHandler());

        if (HwylaCompat.isLoaded()) {
            HwylaCompat.register();
        }

        ClientRegistry.registerKeyBinding(nextPage);
        ClientRegistry.registerKeyBinding(previousPage);

        TooltipRegistry.addEnricher(new TitleEnricher());
        TooltipRegistry.addEnricher(new KeyboardModifierEnricher());
        TooltipRegistry.addEnricher(new ItemStatsEnricher(true));
        TooltipRegistry.addEnricher(new StackSizeEnricher());
        TooltipRegistry.addEnricher(new HotkeyEnricher());
        TooltipRegistry.addEnricher(new ItemInfoEnricher());
        TooltipRegistry.addEnricher(new FluidInfoEnricher());
        TooltipRegistry.addEnricher(new EnchantmentEnricher());
        TooltipRegistry.addEnricher(new ItemStatsEnricher(false));
        TooltipRegistry.addEnricher(new OreDictionaryEnricher());
        TooltipRegistry.addEnricher(new ContextInfoEnricher());
        TooltipRegistry.addEnricher(new ModInfoEnricher());

        TooltipHandler.setRendererClass(TooltipRenderer.class);

        TooltipRegistry.addLineConverter(ModifierConverter.PATTERN, new ModifierConverter());
        TooltipRegistry.addLineConverter(DividerTextConverter.PATTERN, new DividerTextConverter());
        TooltipRegistry.addLineConverter(DividerConverter.PATTERN, new DividerConverter());
        TooltipRegistry.addLineConverter(EnergyUnitConverter.PATTERN, new EnergyUnitConverter());
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);

        if (TooltipUtils.mc()
            .getResourceManager() instanceof IReloadableResourceManager manager) {
            manager.registerReloadListener(this);
        } else {
            TooltipHandler.reload();
        }
    }

    // LOWEST: draw after every other mod has had a chance to request a tooltip in this frame
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onScreenPostDraw(DrawScreenEvent.Post event) {
        TooltipHandler.drawLastTooltip();
        // other mods draw their GUI textures with whatever GL color is current, so never leave a palette color behind
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) return;

        final boolean nextPressed = GameSettings.isKeyDown(nextPage);
        final boolean previousPressed = GameSettings.isKeyDown(previousPage);

        if (nextPressed && !nextPageIsPressed) {
            TooltipHandler.nextTooltipPage();
        } else if (previousPressed && !previousPageIsPressed) {
            TooltipHandler.previousTooltipPage();
        }

        nextPageIsPressed = nextPressed;
        previousPageIsPressed = previousPressed;
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        ItemColorExtractor.clearCache();
        GasCompat.clearCache();
        TooltipUtils.reloadBlacklistPatterns();
        TooltipHandler.reload();
    }

    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (ChromaticTooltips.MODID.equals(event.getModID())) {
            ConfigManager.sync(ChromaticTooltips.MODID, net.minecraftforge.common.config.Config.Type.INSTANCE);
            TooltipUtils.reloadBlacklistPatterns();
            TooltipHandler.reload();
        }
    }

}
