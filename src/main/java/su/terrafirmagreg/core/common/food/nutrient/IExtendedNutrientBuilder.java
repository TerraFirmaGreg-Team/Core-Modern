package su.terrafirmagreg.core.common.food.nutrient;

/**
 * Interface for builders that support extended nutrients to expose methods to KubeJS.
 */
@SuppressWarnings("unused")
public interface IExtendedNutrientBuilder<T> {

    // --------- Negative Nutrients -----------
    T tfg$toxins(float value);

    T tfg$microplastics(float value);

    T tfg$parasites(float value);

    // --------- Transient Nutrients -----------
    T tfg$deadly(float value);

    T tfg$cooling(float value);

    T tfg$warming(float value);

    T tfg$freezing(float value);

    T tfg$blazing(float value);

    T tfg$radiating(float value);

    T tfg$nauseating(float value);

    T tfg$parching(float value);

    T tfg$quenching(float value);

    T tfg$bolstering(float value);

    T tfg$hearty(float value);

    T tfg$rejuvenating(float value);

    T tfg$sugary(float value);

    T tfg$spicy(float value);

    T tfg$fulfilling(float value);
}
