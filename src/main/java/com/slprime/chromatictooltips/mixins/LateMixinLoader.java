package com.slprime.chromatictooltips.mixins;

import java.util.Collections;
import java.util.List;

import zone.rong.mixinbooter.ILateMixinLoader;
import zone.rong.mixinbooter.MixinLoader;

/**
 * Registers the mixins that target other mods (loaded after the mods are discovered).
 */
@MixinLoader
public class LateMixinLoader implements ILateMixinLoader {

    @Override
    public List<String> getMixinConfigs() {
        return Collections.singletonList("mixins.chromatictooltips.late.json");
    }

}
