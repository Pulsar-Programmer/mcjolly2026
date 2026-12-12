package net.christmasmc.christmas.advent;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

public record AdventLootCondition(int minimumDay) implements LootItemCondition {
	public static final MapCodec<AdventLootCondition> CODEC = Codec.intRange(1, AdventSchedule.LAST_DAY)
			.fieldOf("min_day").xmap(AdventLootCondition::new, AdventLootCondition::minimumDay);

	public static final LootItemConditionType TYPE = new LootItemConditionType(CODEC);

	@Override public LootItemConditionType getType() { return TYPE; }

	@Override public void validate(net.minecraft.world.level.storage.loot.ValidationContext context) {}


	@Override public boolean test(LootContext context) { return AdventSchedule.unlocked(context.getLevel(), minimumDay); }
}
