package com.snowyrails.client.tv;

import com.snowyrails.SnowyRailsMod;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Client-only orientation preference; never changes source media or co-op peers. */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TvDisplaySettings {
    private static boolean loaded;
    private static boolean mirrored;
    private TvDisplaySettings() { }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("snowyrails/tv-display.properties");
    }

    public static boolean mirrored() {
        if (!loaded) {
            loaded = true;
            if (Files.isRegularFile(file())) {
                Properties p = new Properties();
                try (var in = Files.newInputStream(file())) {
                    p.load(in);
                    mirrored = Boolean.parseBoolean(p.getProperty("mirror", "false"));
                } catch (IOException ex) {
                    SnowyRailsMod.LOGGER.warn("Could not read TV display settings: {}", ex.toString());
                }
            }
        }
        return mirrored;
    }

    @SubscribeEvent
    public static void registerCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(LiteralArgumentBuilder.<CommandSourceStack>literal("tv")
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("mirror").executes(ctx -> {
                    mirrored = !mirrored();
                    Properties p = new Properties();
                    p.setProperty("mirror", Boolean.toString(mirrored));
                    boolean saved = true;
                    try {
                        Files.createDirectories(file().getParent());
                        try (var out = Files.newOutputStream(file())) {
                            p.store(out, "Snowy Rails TV: horizontal mirror (client only)");
                        }
                    } catch (IOException ex) {
                        saved = false;
                        SnowyRailsMod.LOGGER.warn("Could not save TV display settings: {}", ex.toString());
                    }
                    String message = mirrored ? "[ТВ] Зеркальное отражение: ВКЛ." : "[ТВ] Зеркальное отражение: ВЫКЛ.";
                    if (!saved) message += " Настройка действует до перезапуска: сохранить файл не удалось.";
                    final String feedback = message;
                    ctx.getSource().sendSuccess(() -> Component.literal(feedback), false);
                    return Command.SINGLE_SUCCESS;
                })));
    }
}
