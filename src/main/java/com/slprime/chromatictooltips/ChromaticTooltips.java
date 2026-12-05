package com.slprime.chromatictooltips;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(
    modid = ChromaticTooltips.MODID,
    version = Tags.VERSION,
    name = ChromaticTooltips.NAME,
    clientSideOnly = true,
    acceptedMinecraftVersions = "[1.12.2]")
public class ChromaticTooltips {

    public static final String MODID = Tags.MODID;
    public static final String NAME = Tags.MODNAME;
    public static final Logger LOG = LogManager.getLogger(MODID);

    @SidedProxy(
        clientSide = "com.slprime.chromatictooltips.ClientProxy",
        serverSide = "com.slprime.chromatictooltips.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

}
