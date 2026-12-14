package su.terrafirmagreg.core.common.tfgt.geyser;

import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.dries007.tfc.util.calendar.Month;
import net.minecraft.server.level.ServerLevel;

/**
 * The multiplier speed up or slow down the pressure build up so eruptions comes more often in high season.
 * Winter is the high season and summer the dry season while spring and fall are transitions.
 */

public final class GeyserSeasons {

    // Month from January to December
    private static final float[] MONTHLY_MULTIPLIERS = {
            10.0F,
            5.F,
            1.0F,
            0.75F,
            0.5F,
            0.25F,
            0.25F,
            0.5F,
            0.75F,
            1.0F,
            5.F,
            10.0F
    };

    private GeyserSeasons() {
    }

    public static float getMultiplier(ServerLevel level) {
        var calendar = Calendars.get(level);
        Month month = ICalendar.getMonthOfYear(calendar.getCalendarTicks(), calendar.getCalendarDaysInMonth());
        return getMultiplier(month);
    }

    public static float getMultiplier(Month month) {
        return MONTHLY_MULTIPLIERS[month.ordinal()];
    }
}
