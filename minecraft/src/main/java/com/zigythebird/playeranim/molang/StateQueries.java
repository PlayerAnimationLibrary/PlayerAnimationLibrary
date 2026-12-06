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
import com.zigythebird.playeranim.PalVersionCompat;
import net.minecraft.SharedConstants;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The avatar's life, health and condition. Tick counters count down or up between ticks at the frame's partial tick.
 */
@J2ObjCIncompatible
final class StateQueries {
    private StateQueries() {
    }

    static void register(AvatarQueries queries) {
        queries.setBool("blocking", LivingEntity::isBlocking);
        queries.setInterpolated("death_ticks", (avatar, partialTick) -> avatar.deathTime == 0 ? 0 : avatar.deathTime + partialTick);
        queries.setNumber("get_actor_info_id", Entity::getId);
        queries.setBool("has_owner", avatar -> avatar instanceof OwnableEntity ownable && ownable.getOwnerReference() != null);
        queries.setBool("head_is_in_water", avatar -> avatar.isEyeInFluid(FluidTags.WATER));
        queries.setNumber("health", LivingEntity::getHealth);
        queries.setInterpolated("hurt_time", (avatar, partialTick) -> avatar.hurtTime == 0 ? 0 : avatar.hurtTime - partialTick);
        queries.setInterpolated("invulnerable_ticks", StateQueries::invulnerableTicks);
        queries.setBool("is_alive", Entity::isAlive);
        queries.setBool("is_angry", avatar -> avatar instanceof NeutralMob mob && mob.isAngry());
        queries.setBool("is_baby", LivingEntity::isBaby);
        queries.setBool("is_breathing", avatar -> avatar.getAirSupply() >= avatar.getMaxAirSupply());
        queries.setBool("is_fire_immune", Entity::fireImmune);
        queries.setBool("is_in_contact_with_water", Entity::isInWaterOrRain);
        queries.setBool("is_in_lava", Entity::isInLava);
        queries.setBool("is_in_water", Entity::isInWater);
        queries.setBool("is_in_water_or_rain", Entity::isInWaterOrRain);
        queries.setBool("is_invisible", Entity::isInvisible);
        queries.setBool("is_name_any", (avatar, args) -> QueryArguments.anyString(args, avatar.getName().getString()::equals));
        queries.setBool("is_on_fire", Entity::isOnFire);
        queries.setBool("is_onfire", Entity::isOnFire);
        queries.setBool("is_silent", Entity::isSilent);
        queries.setBool("is_sleeping", LivingEntity::isSleeping);
        queries.setBool("is_sneaking", Entity::isCrouching);
        queries.setBool("is_spectator", Entity::isSpectator);
        // the avatar's age in seconds, as Bedrock measures it
        queries.setInterpolated("life_time", (avatar, partialTick) -> (avatar.tickCount + partialTick) / SharedConstants.TICKS_PER_SECOND);
        queries.setNumber("max_health", LivingEntity::getMaxHealth);
        queries.setNumber("player_level", avatar -> avatar instanceof Player player ? player.experienceLevel : 0);
    }

    private static double invulnerableTicks(Avatar avatar, float partialTick) {
        int ticks = PalVersionCompat.INSTANCE.getInvulnerableTime(avatar);
        return ticks == 0 ? 0 : ticks - partialTick;
    }
}
