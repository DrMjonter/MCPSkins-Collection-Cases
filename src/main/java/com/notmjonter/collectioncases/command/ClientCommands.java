package com.notmjonter.collectioncases.command;

import com.mojang.brigadier.Command;
import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.client.ClientOpenShopHandler;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import static net.minecraft.commands.Commands.literal;

@EventBusSubscriber(modid = CollectionCases.MOD_ID, value = Dist.CLIENT)
public final class ClientCommands {
    private ClientCommands() {}

    @SubscribeEvent
    public static void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(literal("collectioncases")
                .then(literal("shop").executes(context -> {
                    // Fetch the same server catalog used by the Exchange Terminal.
                    ClientOpenShopHandler.requestShop();
                    return Command.SINGLE_SUCCESS;
                })));
    }
}
