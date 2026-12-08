package com.notmjonter.collectioncases.command;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat.SkinInfo;
import com.notmjonter.collectioncases.registry.ModDataComponents;
import com.notmjonter.collectioncases.registry.ModItems;
import com.notmjonter.collectioncases.caseopening.CaseDefinition;
import com.notmjonter.collectioncases.caseopening.CaseDefinitionManager;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class ModCommands {

    public static void onRegisterCommands(RegisterCommandsEvent event) {

        event.getDispatcher().register(
                Commands.literal("collectioncases")

                        .requires(source ->
                                source.hasPermission(2)
                        ).then(
                                Commands.literal("collections")
                                        .executes(context ->
                                                listCollections(
                                                        context.getSource()
                                                )
                                        )
                        ).then(
                                Commands.literal("give")

                                        .then(
                                                Commands.argument(
                                                        "player",
                                                        EntityArgument.player()
                                                )

                                                .then(
                                                        Commands.argument(
                                                                "collection",
                                                                StringArgumentType.greedyString()
                                                        )

                                                        .suggests(
                                                                (context, builder) ->
                                                                        SharedSuggestionProvider.suggest(
                                                                                MCPSkinsCompat.getCollectionNames(),
                                                                                builder
                                                                        )
                                                        )

                                                        .executes(context ->
                                                                giveCase(
                                                                        context.getSource(),
                                                                        EntityArgument.getPlayer(
                                                                                context,
                                                                                "player"
                                                                        ),
                                                                        StringArgumentType.getString(
                                                                                context,
                                                                                "collection"
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                        )
        );
    }

    private static int listCollections(
            CommandSourceStack source
    ) {

        Map<String, List<SkinInfo>> collections =
                MCPSkinsCompat.getCollections();

        if (collections.isEmpty()) {

            source.sendSuccess(
                    () -> Component.literal(
                            "ERROR: Currently has no named collections."
                    ),
                    false
            );

            return 0;
        }

        source.sendSuccess(
                () -> Component.literal(
                        "Skin collections ("
                                + collections.size()
                                + "):"
                ),
                false
        );

        collections.forEach((name, skins) -> {

            source.sendSuccess(
                    () -> Component.literal(
                            " - "
                                    + name
                                    + ": "
                                    + skins.size()
                                    + " skins"
                    ),
                    false
            );
        });

        return collections.size();
    }

    private static int giveCase(
            CommandSourceStack source,
            ServerPlayer player,
            String requestedCollection
    ) {

        Optional<String> resolvedCollection =
                MCPSkinsCompat.resolveCollection(
                        requestedCollection
                );

        if (resolvedCollection.isEmpty()) {

            source.sendFailure(
                    Component.literal(
                            "ERROR: Unknown collection: "
                                    + requestedCollection
                    )
            );

            return 0;
        }

        String collection = resolvedCollection.get();

        CaseDefinition definition =
                CaseDefinitionManager.INSTANCE
                        .getDefinition(collection);
        ItemStack stack =
                new ItemStack(
                        ModItems.COLLECTION_CASE.get()
                );

        stack.set(
                ModDataComponents.COLLECTION.get(),
                collection
        );
        stack.set(
                ModDataComponents.CASE_COLOR.get(),
                definition.caseColor()
        );

        boolean added =
                player.getInventory().add(stack);

        if (!added) {
            player.drop(stack, false);
        }

        return 1;
    }
    
    private ModCommands() {
    }
}