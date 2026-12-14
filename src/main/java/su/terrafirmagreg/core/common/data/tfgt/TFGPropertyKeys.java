package su.terrafirmagreg.core.common.data.tfgt;

import com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey;

import su.terrafirmagreg.core.common.tfgt.material.property.MicrobeProperty;
import su.terrafirmagreg.core.common.tfgt.material.property.TFCProperty;

public final class TFGPropertyKeys {

    public static final PropertyKey<TFCProperty> TFC_PROPERTY = new PropertyKey<>("tfc", TFCProperty.class);
    public static final PropertyKey<MicrobeProperty> MICROBE = new PropertyKey<>("microbe", MicrobeProperty.class);

}
