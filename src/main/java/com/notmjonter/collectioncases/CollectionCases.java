package com.notmjonter.collectioncases;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.notmjonter.collectioncases.registry.ModBlockEntities;
import com.notmjonter.collectioncases.registry.ModBlocks;
import com.notmjonter.collectioncases.registry.ModDataComponents;
import com.notmjonter.collectioncases.registry.ModItems;
import com.notmjonter.collectioncases.registry.ModCreativeTabs;
import com.notmjonter.collectioncases.registry.ModSounds;

import com.notmjonter.collectioncases.config.ServerConfig;
import net.neoforged.fml.config.ModConfig;

import com.notmjonter.collectioncases.command.ModCommands;
import net.neoforged.neoforge.common.NeoForge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

import com.notmjonter.collectioncases.caseopening.CaseDefinitionManager;

@Mod(CollectionCases.MOD_ID)
public class CollectionCases {

    public static final String MOD_ID = "collectioncases";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CollectionCases(
            IEventBus modEventBus,
            ModContainer modContainer
    ) {

        ModDataComponents.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        com.notmjonter.collectioncases.registry.ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModSounds.register(modEventBus);
        com.notmjonter.collectioncases.registry.ModStats.register(modEventBus);
        
        ServerConfig.generateDefaultConfig();

        modContainer.registerConfig(
                ModConfig.Type.SERVER,
                ServerConfig.SPEC,
                "collectioncases-server.toml"
        );
        
        
        NeoForge.EVENT_BUS.addListener(
                ModCommands::onRegisterCommands
        );
        NeoForge.EVENT_BUS.addListener(
                CaseDefinitionManager::onAddReloadListeners
        );

        NeoForge.EVENT_BUS.addListener(
                com.notmjonter.collectioncases.shop.ShopDefinitionManager::onAddReloadListeners);

        LOGGER.info("Collection Cases loaded!");
    }
}
