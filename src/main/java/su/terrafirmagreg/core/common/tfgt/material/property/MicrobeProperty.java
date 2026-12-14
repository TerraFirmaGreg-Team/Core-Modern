package su.terrafirmagreg.core.common.tfgt.material.property;

import java.util.EnumSet;
import java.util.Set;

import com.gregtechceu.gtceu.api.data.chemical.material.properties.IMaterialProperty;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.MaterialProperties;

import lombok.Getter;

import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeCategory;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeTraits;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeTraits.CellSize;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeTraits.GrowthForm;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeTraits.Motility;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeTraits.Oxygen;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeTraits.Ph;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeTraits.Resistance;
import su.terrafirmagreg.core.common.tfgt.microbe.MicrobeTraits.Temperature;

/**
 * Definition of a microbe species, its metabolic category and its traits.
 * This is how item tags, tooltips and generated recipes read the properties from each microbe.
 */

@Getter
public final class MicrobeProperty implements IMaterialProperty {

    private final MicrobeCategory category;
    private final MicrobeTraits baseTraits;

    public MicrobeProperty(MicrobeCategory category, MicrobeTraits baseTraits) {
        this.category = category;
        this.baseTraits = baseTraits;
    }

    @Override
    public void verifyProperty(MaterialProperties properties) {
        // A microbe material needs no other property
    }

    public static Builder builder(MicrobeCategory category) {
        return new Builder(category);
    }

    public static final class Builder {

        private final MicrobeCategory category;
        private Temperature temperature = Temperature.MESOPHILE;
        private Ph ph = Ph.NEUTROPHILE;
        private Oxygen oxygen = Oxygen.FACULTATIVE;
        private CellSize cellSize = CellSize.MEDIUM;
        private GrowthForm growthForm = GrowthForm.FREE_LIVING;
        private Motility motility = Motility.NONE;
        private final Set<Resistance> resistances = EnumSet.noneOf(Resistance.class);

        private Builder(MicrobeCategory category) {
            this.category = category;
        }

        public Builder temperature(Temperature value) {
            this.temperature = value;
            return this;
        }

        public Builder ph(Ph value) {
            this.ph = value;
            return this;
        }

        public Builder oxygen(Oxygen value) {
            this.oxygen = value;
            return this;
        }

        public Builder cellSize(CellSize value) {
            this.cellSize = value;
            return this;
        }

        public Builder growthForm(GrowthForm value) {
            this.growthForm = value;
            return this;
        }

        public Builder motility(Motility value) {
            this.motility = value;
            return this;
        }

        public Builder resistantTo(Resistance... values) {
            resistances.addAll(Set.of(values));
            return this;
        }

        public MicrobeProperty build() {
            return new MicrobeProperty(category,
                    new MicrobeTraits(temperature, ph, oxygen, cellSize, growthForm, motility, resistances));
        }
    }
}
