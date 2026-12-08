package com.notmjonter.collectioncases.registry;

import com.notmjonter.collectioncases.menu.WeaponDisplayMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.*;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "collectioncases");
    public static final DeferredHolder<MenuType<?>, MenuType<WeaponDisplayMenu>> WEAPON_DISPLAY =
            MENUS.register("weapon_display", () -> new MenuType<>(WeaponDisplayMenu::new, FeatureFlags.DEFAULT_FLAGS));
    private ModMenus() {}
}
