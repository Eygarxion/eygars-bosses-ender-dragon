package com.eygarxion.eygarsbosses.enderdragon.boss;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who took part in the fight and how well armoured they were. Everyone counts once, with the best
 * armour they were seen in, and stays counted until the dragon goes back to sleep. Dying, leaving
 * or taking the armour off does not make the dragon weaker again.
 */
public final class PartyPower {
    /** 1 is a full set of netherite, 0 no armour, modded sets go up to 2. */
    private final Map<UUID, Float> seen = new HashMap<>();

    /** The attribute stops at 30 armour and 20 toughness, modded sets go higher. */
    private static double worn(LivingEntity e, Holder<Attribute> attribute) {
        AttributeInstance a = e.getAttribute(attribute);
        if (a == null) return 0;
        double flat = a.getBaseValue(), share = 1, total = 1;
        for (AttributeModifier m : a.getModifiers()) {
            switch (m.operation()) {
                case ADD_VALUE -> flat += m.amount();
                case ADD_MULTIPLIED_BASE -> share += m.amount();
                case ADD_MULTIPLIED_TOTAL -> total *= 1 + m.amount();
            }
        }
        return Math.max(0, flat * share * total);
    }

    public static float power(LivingEntity e) {
        double armour = worn(e, Attributes.ARMOR), tough = worn(e, Attributes.ARMOR_TOUGHNESS);
        return (float) Mth.clamp(0.7 * armour / 20.0 + 0.3 * tough / 12.0, 0, 2);
    }

    /** True when this player makes the dragon stronger than it was. */
    public boolean see(LivingEntity e) {
        float now = power(e);
        Float before = seen.get(e.getUUID());
        if (before != null && now <= before + 0.01f) return false;
        seen.put(e.getUUID(), now);
        return true;
    }

    public void clear() {
        seen.clear();
    }

    public int size() {
        return seen.size();
    }

    public double bonusHealth() {
        double min = DragonConfig.d(DragonConfig.PARTY_HEALTH_MIN, 25.0),
                full = DragonConfig.d(DragonConfig.PARTY_HEALTH_FULL, 200.0),
                sum = 0;
        for (float p : seen.values()) sum += p <= 1 ? min + (full - min) * p : full * p;
        return sum;
    }

    /** Share of the damage the dragon shrugs off. */
    public double resistance() {
        double full = DragonConfig.d(DragonConfig.PARTY_RESISTANCE, 0.08), sum = 0;
        for (float p : seen.values()) sum += full * (p <= 1 ? 0.125 + 0.875 * p : p);
        return Math.min(sum, DragonConfig.d(DragonConfig.PARTY_RESISTANCE_MAX, 0.6));
    }

    public ListTag save() {
        ListTag l = new ListTag();
        seen.forEach(
                (id, p) -> {
                    CompoundTag t = new CompoundTag();
                    t.putUUID("Id", id);
                    t.putFloat("Power", p);
                    l.add(t);
                });
        return l;
    }

    public void load(CompoundTag tag, String key) {
        seen.clear();
        for (Tag t : tag.getList(key, Tag.TAG_COMPOUND))
            if (t instanceof CompoundTag c && c.hasUUID("Id"))
                seen.put(c.getUUID("Id"), Mth.clamp(c.getFloat("Power"), 0, 2));
    }
}
