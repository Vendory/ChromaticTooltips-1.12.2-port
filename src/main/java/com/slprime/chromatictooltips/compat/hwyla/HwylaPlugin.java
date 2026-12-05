package com.slprime.chromatictooltips.compat.hwyla;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;

import mcp.mobius.waila.api.IWailaPlugin;
import mcp.mobius.waila.api.IWailaRegistrar;
import mcp.mobius.waila.api.WailaPlugin;

/**
 * Hwyla plugin, discovered by Hwyla through the {@link WailaPlugin} annotation. It is never loaded when Hwyla is
 * absent.
 */
@WailaPlugin
public class HwylaPlugin implements IWailaPlugin {

    @Override
    public void register(IWailaRegistrar registrar) {
        final WawlaStyleProvider provider = new WawlaStyleProvider();

        registrar.registerBodyProvider(provider, Block.class);
        registrar.registerNBTProvider(provider, TileEntity.class);
    }

}
