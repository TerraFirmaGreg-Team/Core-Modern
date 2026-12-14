package su.terrafirmagreg.core.common.command;

import static net.minecraft.commands.Commands.literal;

import java.util.Optional;

import org.jetbrains.annotations.NotNull;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.DistExecutor;

public class DebugUnloadLangCommand {

    private static boolean rawModeEnabled = false;

    public static void register(LiteralArgumentBuilder<CommandSourceStack> debug) {
        debug.then(literal("unloadLang")
                .executes(c -> execute(c.getSource())));
    }

    private static int execute(CommandSourceStack source) {
        rawModeEnabled = !rawModeEnabled;
        boolean enableRaw = rawModeEnabled;

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Minecraft.getInstance().execute(() -> applyLangMode(enableRaw)));

        if (enableRaw) {
            source.sendSuccess(() -> Component.literal("§cUnloaded all language files, showing raw translation keys.§e Run again to restore§f."), false);
        } else {
            source.sendSuccess(() -> Component.literal("§aRestored language files§f."), false);
        }
        return Command.SINGLE_SUCCESS;
    }

    @OnlyIn(Dist.CLIENT)
    private static void applyLangMode(boolean enableRaw) {
        Minecraft mc = Minecraft.getInstance();

        if (enableRaw) {
            Language.inject(new RawKeyLanguage());
        } else {
            mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
        }

        if (mc.screen != null) {
            mc.screen.init(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        }
    }

    /**
     * A Language implementation that always returns the raw translation key.
     */
    private static class RawKeyLanguage extends Language {

        @Override
        public @NotNull String getOrDefault(@NotNull String id, @NotNull String defaultValue) {
            return id;
        }

        @Override
        public boolean has(@NotNull String id) {
            return false;
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return false;
        }

        @Override
        public @NotNull FormattedCharSequence getVisualOrder(@NotNull FormattedText text) {
            return sink -> text.visit((style, content) -> StringDecomposer.iterateFormatted(content, style, sink) ? Optional.empty() : FormattedText.STOP_ITERATION,
                    Style.EMPTY).isPresent();
        }
    }
}
