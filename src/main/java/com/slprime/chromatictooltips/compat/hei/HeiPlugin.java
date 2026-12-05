package com.slprime.chromatictooltips.compat.hei;

import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JEIPlugin;

/**
 * HEI plugin, discovered by HEI through the {@link JEIPlugin} annotation. It is never loaded when HEI is absent.
 */
@JEIPlugin
public class HeiPlugin implements IModPlugin {

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        HeiCompat.setHoveredIngredientSupplier(() -> {
            Object ingredient = runtime.getIngredientListOverlay()
                .getIngredientUnderMouse();

            if (ingredient == null) {
                ingredient = runtime.getBookmarkOverlay()
                    .getIngredientUnderMouse();
            }

            if (ingredient == null) {
                ingredient = runtime.getRecipesGui()
                    .getIngredientUnderMouse();
            }

            return ingredient;
        });
        HeiCompat.setPinnedSupplier(point -> HeiPreviewComponent.forPinned(runtime, point));
        HeiCompat.setRecipeSlotSupplier(() -> HeiPreviewComponent.isRecipeSlotHovered(runtime));
        HeiCompat.setPreviewSupplier(() -> HeiPreviewComponent.forHovered(runtime));
        HeiCompat.logRuntime();
    }

}
