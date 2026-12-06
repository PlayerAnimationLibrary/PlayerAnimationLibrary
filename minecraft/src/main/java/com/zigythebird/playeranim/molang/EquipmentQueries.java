/*
 * MIT License
 *
 * Copyright (c) 2024 GeckoLib
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.zigythebird.playeranim.molang;

import com.google.j2objc.annotations.J2ObjCIncompatible;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.redlance.mocha.runtime.value.Function.Arguments;
import org.redlance.mocha.runtime.value.StringValue;
import org.redlance.mocha.runtime.value.Value;

import java.util.function.Predicate;

/**
 * What the avatar wears and holds, and how long it has used the held item, in seconds.
 * Items are named and tagged by namespaced ids, as {@code 'minecraft:bow'} and {@code 'minecraft:swords'}.
 */
@J2ObjCIncompatible
final class EquipmentQueries {
    // by Bedrock's armor slot index
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.BODY};

    private EquipmentQueries() {
    }

    static void register(AvatarQueries queries) {
        queries.setNumber("armor_damage_slot", (avatar, args) -> armorItem(avatar, args).getDamageValue());
        queries.setNumber("equipment_count", EquipmentQueries::armorPieces);
        queries.setBool("equipped_item_all_tags", (avatar, args) -> QueryArguments.allStrings(args, QueryArguments.asTag(Registries.ITEM, slotItem(avatar, args)::is)));
        queries.setBool("equipped_item_any_tag", (avatar, args) -> QueryArguments.anyString(args, QueryArguments.asTag(Registries.ITEM, slotItem(avatar, args)::is)));
        queries.setBool("has_armor_slot", (avatar, args) -> !armorItem(avatar, args).isEmpty());
        queries.setBool("has_head_gear", avatar -> !avatar.getItemBySlot(EquipmentSlot.HEAD).isEmpty());
        queries.setBool("is_item_equipped", (avatar, args) -> !heldItem(avatar, args).isEmpty());
        queries.setBool("is_item_name_any", EquipmentQueries::isItemNameAny);
        queries.setBool("is_saddled", avatar -> !avatar.getItemBySlot(EquipmentSlot.SADDLE).isEmpty());
        queries.setBool("is_using_item", LivingEntity::isUsingItem);
        queries.setBool("item_is_charged", (avatar, args) -> CrossbowItem.isCharged(heldItem(avatar, args)));
        queries.setInterpolated("item_in_use_duration", EquipmentQueries::itemInUseDuration);
        queries.setNumber("main_hand_item_max_duration", avatar -> avatar.getMainHandItem().getUseDuration(avatar));
        queries.setInterpolated("main_hand_item_use_duration", EquipmentQueries::mainHandItemUseDuration);
    }

    // the hands don't count
    private static int armorPieces(Avatar avatar) {
        int pieces = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.isArmor() && !avatar.getItemBySlot(slot).isEmpty()) pieces++;
        }
        return pieces;
    }

    // head 0, chest 1, legs 2, feet 3, body 4
    private static ItemStack armorItem(Avatar avatar, Arguments args) {
        int index = (int) args.next().eval().getAsNumber();
        return index >= 0 && index < ARMOR_SLOTS.length ? avatar.getItemBySlot(ARMOR_SLOTS[index]) : ItemStack.EMPTY;
    }

    // the item in the hand the argument names, by name or 0 main and 1 off hand; the main hand without one
    private static ItemStack heldItem(Avatar avatar, Arguments args) {
        Value hand = args.next().eval();
        if (hand instanceof StringValue name) {
            return switch (name.value()) {
                case "main_hand", "slot.weapon.mainhand" -> avatar.getMainHandItem();
                case "off_hand", "slot.weapon.offhand" -> avatar.getOffhandItem();
                case "right_hand" -> avatar.getItemHeldByArm(HumanoidArm.RIGHT);
                case "left_hand" -> avatar.getItemHeldByArm(HumanoidArm.LEFT);
                default -> ItemStack.EMPTY;
            };
        }
        return switch ((int) hand.getAsNumber()) {
            case 0 -> avatar.getMainHandItem();
            case 1 -> avatar.getOffhandItem();
            default -> ItemStack.EMPTY;
        };
    }

    // the item in the slot the argument names as Bedrock's replaceitem command does; slot.hotbar reads an index after it
    private static ItemStack slotItem(Avatar avatar, Arguments args) {
        return switch (args.next().eval().getAsString()) {
            case "slot.weapon.mainhand" -> avatar.getMainHandItem();
            case "slot.weapon.offhand" -> avatar.getOffhandItem();
            case "slot.armor.head" -> avatar.getItemBySlot(EquipmentSlot.HEAD);
            case "slot.armor.chest" -> avatar.getItemBySlot(EquipmentSlot.CHEST);
            case "slot.armor.legs" -> avatar.getItemBySlot(EquipmentSlot.LEGS);
            case "slot.armor.feet" -> avatar.getItemBySlot(EquipmentSlot.FEET);
            case "slot.armor.body" -> avatar.getItemBySlot(EquipmentSlot.BODY);
            case "slot.hotbar" -> hotbarItem(avatar, (int) args.next().eval().getAsNumber());
            default -> ItemStack.EMPTY;
        };
    }

    private static ItemStack hotbarItem(Avatar avatar, int index) {
        return avatar instanceof Player player && index >= 0 && index < Inventory.SELECTION_SIZE
                ? player.getInventory().getItem(index)
                : ItemStack.EMPTY;
    }

    // '' names an empty slot
    private static boolean isItemNameAny(Avatar avatar, Arguments args) {
        ItemStack item = slotItem(avatar, args);
        Predicate<String> isItem = QueryArguments.asId(item.typeHolder()::is);
        return QueryArguments.anyString(args, name -> name.isEmpty() ? item.isEmpty() : isItem.test(name));
    }

    // up to the item's longest use
    private static double itemInUseDuration(Avatar avatar, float partialTick) {
        return Math.min(avatar.getTicksUsingItem(partialTick), avatar.getUseItem().getUseDuration(avatar)) / SharedConstants.TICKS_PER_SECOND;
    }

    private static double mainHandItemUseDuration(Avatar avatar, float partialTick) {
        return avatar.getUsedItemHand() == InteractionHand.MAIN_HAND
                ? avatar.getTicksUsingItem(partialTick) / SharedConstants.TICKS_PER_SECOND
                : 0;
    }
}
