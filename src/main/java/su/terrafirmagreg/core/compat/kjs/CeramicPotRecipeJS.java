package su.terrafirmagreg.core.compat.kjs;

import java.util.function.Consumer;

public class CeramicPotRecipeJS extends CookingApplianceRecipeJS {
    @Override
    public CookingApplianceRecipeJS attachment(String type, Consumer<Object> consumer) {
        throw new IllegalArgumentException("Ceramic pot recipes do not support attachments");
    }
}
