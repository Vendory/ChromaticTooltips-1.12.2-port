package com.slprime.chromatictooltips.enricher;

import java.util.EnumSet;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;

import com.slprime.chromatictooltips.compat.mekanism.GasCompat;
import com.slprime.chromatictooltips.api.EnricherPlace;
import com.slprime.chromatictooltips.api.ITooltipEnricher;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipLines;
import com.slprime.chromatictooltips.api.TooltipModifier;
import com.slprime.chromatictooltips.api.TooltipTarget;
import com.slprime.chromatictooltips.config.EnricherConfig;
import com.slprime.chromatictooltips.event.ModInfoEnricherEvent;
import com.slprime.chromatictooltips.util.TooltipUtils;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

public class ModInfoEnricher implements ITooltipEnricher {

    protected static final String DEFAULT_MOD_NAME = "Minecraft";
    protected static final UniqueIdentifier UNKNOWN_IDENTIFIER = new UniqueIdentifier("Unknown", "unknown");

    protected static final class UniqueIdentifier {

        public final String modId;
        public final String name;

        public UniqueIdentifier(String modId, String name) {
            this.modId = modId;
            this.name = name;
        }
    }
    protected static volatile Map<String, ModContainer> namedMods = null;

    @Override
    public String sectionId() {
        return "modInfo";
    }

    @Override
    public EnricherPlace place() {
        return EnricherPlace.FOOTER;
    }

    @Override
    public EnumSet<TooltipModifier> mode() {
        return EnumSet.of(TooltipModifier.NONE);
    }

    @Override
    public TooltipLines build(TooltipContext context) {

        final TooltipTarget target = context.getTarget();
        UniqueIdentifier identifier = UNKNOWN_IDENTIFIER;

        if (target.isItem()) {
            identifier = getIdentifier(target.getItem());
        } else if (target.isFluid()) {
            final String fluidModId = FluidRegistry.getModId(target.getFluid());

            identifier = new UniqueIdentifier(
                fluidModId != null ? fluidModId : "minecraft",
                target.getFluid()
                    .getFluid()
                    .getName());
        } else if (target.isGas()) {
            identifier = new UniqueIdentifier(GasCompat.MOD_ID, target.getGasName());
        } else {
            return null;
        }

        final ModInfoEnricherEvent event = new ModInfoEnricherEvent(
            target,
            nameFromIdentifier(identifier),
            identifier.modId,
            identifier.name);
        TooltipUtils.postEvent(event);

        final TooltipLines components = new TooltipLines();
        // always add the item string id when adv tooltips is enabled
        if (TooltipUtils.mc().gameSettings.advancedItemTooltips) {
            components.line(TooltipUtils.translate("enricher.modinfo.identifier", event.modId, event.itemId));
        }

        // only add mod name if the enricher is enabled.
        if (EnricherConfig.modInfo.isEnabled()) {
            components.line(TooltipUtils.translate("enricher.modinfo.modname", event.modName));
        }

        return components.isEmpty() ? null : components;
    }

    /** Display name of the mod that registered the item, the same one the enricher shows. */
    public static String getModName(ItemStack stack) {
        return nameFromIdentifier(getIdentifier(stack));
    }

    protected static UniqueIdentifier getIdentifier(ItemStack stack) {
        final net.minecraft.util.ResourceLocation id = stack.getItem()
            .getRegistryName();
        return id != null ? new UniqueIdentifier(id.getNamespace(), id.getPath()) : UNKNOWN_IDENTIFIER;
    }

    protected static String nameFromIdentifier(UniqueIdentifier identifier) {

        if (namedMods == null) {
            namedMods = Loader.instance()
                .getIndexedModList();
        }

        final ModContainer modContainer = namedMods.get(identifier.modId);
        return modContainer != null ? modContainer.getName() : DEFAULT_MOD_NAME;
    }

}
