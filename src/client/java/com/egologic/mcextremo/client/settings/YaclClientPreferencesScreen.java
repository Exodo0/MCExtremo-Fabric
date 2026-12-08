package com.egologic.mcextremo.client.settings;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Loaded reflectively so YACL stays optional and is never required by a dedicated server. */
public final class YaclClientPreferencesScreen {
    private YaclClientPreferencesScreen() {}

    public static Screen create(Screen parent) {
        ClientPreferences preferences = ClientPreferences.get();
        ConfigCategory visuals = ConfigCategory.createBuilder()
            .name(Text.translatable("screen.mcextremo.client_preferences.visuals"))
            .tooltip(Text.translatable("screen.mcextremo.client_preferences.visuals.tooltip"))
            .option(Option.<Boolean>createBuilder()
                .name(Text.translatable("screen.mcextremo.client_preferences.blood_moon"))
                .description(OptionDescription.of(Text.translatable("screen.mcextremo.client_preferences.blood_moon.tooltip")))
                .binding(true, () -> preferences.bloodMoonPostEffect, value -> preferences.bloodMoonPostEffect = value)
                .controller(TickBoxControllerBuilder::create)
                .build())
            .option(Option.<Float>createBuilder()
                .name(Text.translatable("screen.mcextremo.client_preferences.blood_moon_intensity"))
                .description(OptionDescription.of(Text.translatable("screen.mcextremo.client_preferences.blood_moon_intensity.tooltip")))
                .binding(0.72f, () -> preferences.bloodMoonIntensity, value -> preferences.bloodMoonIntensity = value)
                .controller(option -> FloatSliderControllerBuilder.create(option)
                    .range(0.0f, 1.0f)
                    .step(0.05f)
                    .valueFormatter(value -> Text.literal(Math.round(value * 100) + "%")))
                .build())
            .option(Option.<Boolean>createBuilder()
                .name(Text.translatable("screen.mcextremo.client_preferences.cinematic_announcements"))
                .description(OptionDescription.of(Text.translatable("screen.mcextremo.client_preferences.cinematic_announcements.tooltip")))
                .binding(true, () -> preferences.cinematicAnnouncements, value -> preferences.cinematicAnnouncements = value)
                .controller(TickBoxControllerBuilder::create)
                .build())
            .option(Option.<Boolean>createBuilder()
                .name(Text.translatable("screen.mcextremo.client_preferences.reduce_motion"))
                .description(OptionDescription.of(Text.translatable("screen.mcextremo.client_preferences.reduce_motion.tooltip")))
                .binding(false, () -> preferences.reduceMotion, value -> preferences.reduceMotion = value)
                .controller(TickBoxControllerBuilder::create)
                .build())
            .build();

        return YetAnotherConfigLib.createBuilder()
            .title(Text.translatable("screen.mcextremo.client_preferences.title"))
            .category(visuals)
            .save(preferences::save)
            .build()
            .generateScreen(parent);
    }
}
