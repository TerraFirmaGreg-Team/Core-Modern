package su.terrafirmagreg.core.common.tfgt.geyser;

import org.jetbrains.annotations.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

import lombok.Getter;
import lombok.Setter;

/**
 * The state of one geyser in the world is stored in {@link GeyserSavedData}.
 * It only moves forward when a Geyser Harvester ticks on top of it so a geyser in an unloaded chunk is frozen.
 * It belongs to the geyser and not to the machine so breaking and rebuilding the harvester does not reset it.
 * <p>
 * Cycle: DORMANT -> RUMBLING -> ERUPTING -> DORMANT.
 * <p>- Each eruption rolls its size (short or long) which will scale the eruption.
 * <p>- The dormant stage that follow is rolled once = minimum + exponential part around the mean of that size, we keep it cap though.
 * <p>- The dormant stage is then influenced by the season multiplier while it progresses.
 */

public class GeyserState {

    @Getter
    private GeyserType type;
    @Getter
    private GeyserPhase phase = GeyserPhase.DORMANT;
    @Getter
    private int phaseTicks = 0;
    @Getter
    private int phaseDuration = 0;
    @Getter
    private float dormancyProgress = 0F;
    @Getter
    private GeyserEruptionSize eruptionSize = GeyserEruptionSize.LONG;

    /**
     * We have to save the amount of geyser fluid so we can give the geothermal_silica_brine at a better scale 1/100
     * If it was 1=1, the actual bottleneck would be on it rather that the Geyser Fluid.
     */

    @Getter
    @Setter
    private int coProductCarry = 0;

    // Current eruption
    private long eruptionOffered = 0;
    private long eruptionCaptured = 0;
    private long eruptionCapturable = 0;

    // Last finished eruption
    @Getter
    private long lastOffered = 0;
    @Getter
    private long lastCaptured = 0;
    @Getter
    private long lastCapturable = 0;
    @Getter
    private long eruptionCount = 0;

    private GeyserState(GeyserType type) {
        this.type = type;
    }

    /**
     * A new geyser always starts dormant stage and if after an eruption of random size.
     */

    public static GeyserState create(GeyserType type, RandomSource random) {
        GeyserState state = new GeyserState(type);
        state.eruptionSize = rollEruptionSize(type, random);
        state.enterDormancy(random);
        return state;
    }

    public void tick(float seasonMultiplier, RandomSource random) {
        switch (phase) {
            case DORMANT -> {
                dormancyProgress += seasonMultiplier;
                if (dormancyProgress >= phaseDuration)
                    setPhase(GeyserPhase.RUMBLING, type.getRumbleTicks());
            }
            case RUMBLING -> {
                phaseTicks++;
                if (phaseTicks >= phaseDuration)
                    startEruption(random);
            }
            case ERUPTING -> {
                phaseTicks++;
                if (phaseTicks >= phaseDuration)
                    finishEruption(random);
            }
        }
    }

    public int getEruptionFlow() {
        double progress = (phaseTicks + 0.5) / phaseDuration;
        double peak = type.getEruptionPeakFlow() * eruptionSize.getPeakFactor();
        return Math.max(1, (int) (peak * Math.sin(Math.PI * progress)));
    }

    /**
     * Called every tick of an eruption by the harvester.
     *
     * @param offered    flow of the geyser this tick
     * @param captured   amount that entered the reserve
     * @param capturable most the hatch could have taken this tick
     */

    public void recordEruptionTick(int offered, int captured, int capturable) {
        if (phase != GeyserPhase.ERUPTING)
            return;
        eruptionOffered += offered;
        eruptionCaptured += captured;
        eruptionCapturable += Math.min(offered, capturable);
    }

    private static GeyserEruptionSize rollEruptionSize(GeyserType type, RandomSource random) {
        return random.nextFloat() < type.getShortEruptionChance() ? GeyserEruptionSize.SHORT
                : GeyserEruptionSize.LONG;
    }

    private void startEruption(RandomSource random) {
        eruptionSize = rollEruptionSize(type, random);
        eruptionOffered = 0;
        eruptionCaptured = 0;
        eruptionCapturable = 0;
        setPhase(GeyserPhase.ERUPTING, Math.max(1, Math.round(type.getEruptionTicks() * eruptionSize.getDurationFactor())));
    }

    private void finishEruption(RandomSource random) {
        lastOffered = eruptionOffered;
        lastCaptured = eruptionCaptured;
        lastCapturable = eruptionCapturable;
        eruptionCount++;
        enterDormancy(random);
    }

    private void enterDormancy(RandomSource random) {
        double exponential = -type.getDormancyMeanTicks(eruptionSize) * Math.log(1 - random.nextDouble());
        int duration = (int) Math.min(type.getMaxDormancyTicks(), type.getMinDormancyTicks() + exponential);
        setPhase(GeyserPhase.DORMANT, duration);
    }

    private void setPhase(GeyserPhase phase, int duration) {
        this.phase = phase;
        this.phaseTicks = 0;
        this.phaseDuration = duration;
        this.dormancyProgress = 0F;
    }

    /**
     * Save the state of this geyser as NBT.
     * Called by {@link GeyserSavedData} which stores every geyser by its position.
     * The state is linked to the geyser and isn't deleted if the harvester is being broken or rebuilt.
     */

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("type", type.name());
        tag.putString("phase", phase.name());
        tag.putInt("phaseTicks", phaseTicks);
        tag.putInt("phaseDuration", phaseDuration);
        tag.putFloat("dormancyProgress", dormancyProgress);
        tag.putString("eruptionSize", eruptionSize.name());
        tag.putInt("coProductCarry", coProductCarry);
        tag.putLong("eruptionOffered", eruptionOffered);
        tag.putLong("eruptionCaptured", eruptionCaptured);
        tag.putLong("eruptionCapturable", eruptionCapturable);
        tag.putLong("lastOffered", lastOffered);
        tag.putLong("lastCaptured", lastCaptured);
        tag.putLong("lastCapturable", lastCapturable);
        tag.putLong("eruptionCount", eruptionCount);
        return tag;
    }

    @Nullable
    public static GeyserState load(CompoundTag tag) {
        GeyserType type = GeyserType.byName(tag.getString("type"));
        if (type == null)
            return null;
        GeyserState state = new GeyserState(type);
        state.phase = GeyserPhase.byName(tag.getString("phase"));
        state.phaseTicks = tag.getInt("phaseTicks");
        state.phaseDuration = tag.getInt("phaseDuration");
        state.dormancyProgress = tag.getFloat("dormancyProgress");
        state.eruptionSize = GeyserEruptionSize.byName(tag.getString("eruptionSize"));
        state.coProductCarry = tag.getInt("coProductCarry");
        state.eruptionOffered = tag.getLong("eruptionOffered");
        state.eruptionCaptured = tag.getLong("eruptionCaptured");
        state.eruptionCapturable = tag.getLong("eruptionCapturable");
        state.lastOffered = tag.getLong("lastOffered");
        state.lastCaptured = tag.getLong("lastCaptured");
        state.lastCapturable = tag.getLong("lastCapturable");
        state.eruptionCount = tag.getLong("eruptionCount");
        return state;
    }
}
