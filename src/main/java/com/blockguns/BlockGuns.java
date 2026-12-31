package com.blockguns;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.CreativeModeTabs;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class BlockGuns implements ModInitializer {
    public static Item GRAVITY, FREEZE, FIRE;

    public void onInitialize() {
        GRAVITY = add("gravity_gun", GunItem.Type.GRAVITY);
        FREEZE = add("freeze_gun", GunItem.Type.FREEZE);
        FIRE = add("fire_gun", GunItem.Type.FIRE);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
            output.accept(GRAVITY);
            output.accept(FREEZE);
            output.accept(FIRE);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> Effects.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Effects.clear());
    }

    private static Item add(String name, GunItem.Type type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("blockguns", name));
        return Registry.register(BuiltInRegistries.ITEM, key, new GunItem(type, new Item.Properties().setId(key).stacksTo(1)));
    }
}
