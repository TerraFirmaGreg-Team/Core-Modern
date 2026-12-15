package su.terrafirmagreg.core.common.effect;

import org.jetbrains.annotations.NotNull;

import net.dries007.tfc.client.ClientHelpers;
import net.dries007.tfc.common.capabilities.player.PlayerData;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import lombok.Getter;

@Getter
public class IntoxicatedEffect extends MobEffect {

    private final boolean affectsDriving;
    private final boolean affectsVision;

    /**
     * Constructor for TemperatureChangeEffect.
     * @param pCategory The category of the effect.
     * @param pColor The color of the effect.
     * @param affectsDriving Whether the effect affects driving.
     * @param affectsVision Whether the effect affects vision.
     */
    public IntoxicatedEffect(MobEffectCategory pCategory, int pColor, boolean affectsDriving, boolean affectsVision) {
        super(pCategory, pColor);
        this.affectsDriving = affectsDriving;
        this.affectsVision = affectsVision;
    }

    @Override
    public void applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        Player player = ClientHelpers.getPlayer();
        // Remove effect if intoxication level runs out.
        if (player != null && entity.is(player) && getPlayerIntoxicationLevel(player) <= 0) {
            player.removeEffect(this);
        }
    }

    public boolean affectsDriving() {
        return this.affectsDriving;
    }

    public boolean affectsVision() {
        return this.affectsVision;
    }

    /**
     * Returns the intoxication ticks of the player / max ticks for a normalized 0-1 range.
     * Note: all alcohol gives the same intoxication level. So we can't differentiate between "strengths" of alcohol,
     * just the amount in the player at a given time.
     * @param player Client player.
     * @return Intoxication level as a float between 0 and 1.
     */
    public static float getPlayerIntoxicationLevel(Player player) {
        PlayerData playerData = PlayerData.get(player);
        return Mth.clamp((float) playerData.getIntoxicatedTicks() / PlayerData.MAX_INTOXICATED_TICKS, 0.0f, 1.0f);
    }
}
