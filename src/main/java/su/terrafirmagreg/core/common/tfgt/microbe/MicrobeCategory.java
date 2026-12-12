package su.terrafirmagreg.core.common.tfgt.microbe;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Energy
 * Where does the energy come from?
 * Photo- (needs light) / Chemo- (redox reactions)
 * Electrons
 * What donates the electrons?
 * Litho- (inorganic like Hydrogen, Iron, …) / Organo- (organic molecules)
 * Carbon
 * Where does the carbon come from?
 * Auto- (Inorganic CO₂) / Hetero- (organic carbon like sugar or other species)
 */

public enum MicrobeCategory implements StringRepresentable {

    PHOTOLITHOAUTOTROPH(true, true, true),
    PHOTOLITHOHETEROTROPH(true, true, false),
    PHOTOORGANOAUTOTROPH(true, false, true),
    PHOTOORGANOHETEROTROPH(true, false, false),
    CHEMOLITHOAUTOTROPH(false, true, true),
    CHEMOLITHOHETEROTROPH(false, true, false),
    CHEMOORGANOAUTOTROPH(false, false, true),
    CHEMOORGANOHETEROTROPH(false, false, false);

    private final boolean phototroph;
    private final boolean lithotroph;
    private final boolean autotroph;

    MicrobeCategory(boolean phototroph, boolean lithotroph, boolean autotroph) {
        this.phototroph = phototroph;
        this.lithotroph = lithotroph;
        this.autotroph = autotroph;
    }

    public boolean isPhototroph() {
        return phototroph;
    }

    public boolean isChemotroph() {
        return !phototroph;
    }

    public boolean isLithotroph() {
        return lithotroph;
    }

    public boolean isOrganotroph() {
        return !lithotroph;
    }

    public boolean isAutotroph() {
        return autotroph;
    }

    public boolean isHeterotroph() {
        return !autotroph;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "tfg.microbe.category." + getSerializedName();
    }
}
