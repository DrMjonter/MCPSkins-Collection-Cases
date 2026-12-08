package com.notmjonter.collectioncases.config;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ServerConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue CASE_KEY_PRICE;
    public static final ModConfigSpec.BooleanValue ALLOW_CONVERSION;
    public static final ModConfigSpec.BooleanValue REQUIRES_KEY;

    public static final ModConfigSpec.ConfigValue<
            List<? extends String>
            > CURRENCY_ITEMS;


    static {

        // Choose defaults once; existing config values stay unchanged.
        List<String> defaultCurrencies = net.neoforged.fml.ModList.get().isLoaded("numismatics")
                ? List.of("numismatics:spur=1", "numismatics:bevel=8", "numismatics:sprocket=16",
                        "numismatics:cog=64", "numismatics:crown=512", "numismatics:sun=4096")
                : List.of("minecraft:emerald=8", "minecraft:diamond=64",
                        "minecraft:netherite_ingot=128", "minecraft:nether_star=256");

        ModConfigSpec.Builder builder =
                new ModConfigSpec.Builder();


        builder.push("shop");

        ALLOW_CONVERSION = builder
                .comment("Allow larger CU denominations to pay for purchases and return exact change. False requires exact payment.")
                .define("allowConversion", true);

        CASE_KEY_PRICE = builder
                .comment("Price of one Case Key in CU.")
                .defineInRange("case_key_price", 128, 1, Integer.MAX_VALUE);


        CURRENCY_ITEMS =
                builder
                        .comment(
                                "Currency items accepted by the Exchange Terminal.",
                                "Format: modid:item=value",
                                "Value is measured in currency units (CU)"
                        )
                        .defineList(
                                "currency_items",
                                defaultCurrencies,
                                () -> defaultCurrencies.getFirst(),
                                ServerConfig::isValidCurrencyEntry
                        );


        builder.pop();

        builder.push("case_opening");
        REQUIRES_KEY = builder
                .comment("Whether cases require keys. False disables key requirements globally.",
                        "When true, individual collections can still individually opt out with requiresKey=false in datapack.")
                .define("requires_key", true);
        builder.pop();


        SPEC =
                builder.build();
    }


    public static void generateDefaultConfig() {
        java.nio.file.Path path = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get()
                .resolve(net.neoforged.fml.loading.FMLConfig.defaultConfigPath())
                .resolve("collectioncases-server.toml");
        if (java.nio.file.Files.exists(path)) {
            return;
        }
        try {
            java.nio.file.Files.createDirectories(path.getParent());
            // Generate a template without binding it as the active world's config.
            try (var config = com.electronwill.nightconfig.core.file.CommentedFileConfig.builder(path).sync().build()) {
                SPEC.correct(config);
                config.save();
            }
        } catch (java.io.IOException | RuntimeException exception) {
            com.notmjonter.collectioncases.CollectionCases.LOGGER.error(
                    "Could not generate default server config at {}", path, exception);
        }
    }

    private ServerConfig() {}


    private static boolean isValidCurrencyEntry(
            Object object
    ) {

        if (!(object instanceof String value)) {
            return false;
        }


        int equals =
                value.lastIndexOf('=');


        if (equals <= 0
                || equals >= value.length() - 1) {

            return false;
        }


        String itemString =
                value.substring(
                        0,
                        equals
                ).trim();

        String amountString =
                value.substring(
                        equals + 1
                ).trim();


        if (ResourceLocation.tryParse(
                itemString
        ) == null) {

            return false;
        }


        try {

            return Integer.parseInt(
                    amountString
            ) > 0;

        } catch (NumberFormatException exception) {

            return false;
        }
    }
}
