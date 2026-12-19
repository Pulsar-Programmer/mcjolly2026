package net.christmasmc.christmas.advent;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public final class AdventDayTrigger extends SimpleCriterionTrigger<AdventDayTrigger.Instance> {
	public record Instance(Optional<Holder<LootItemCondition>> player, int minDay) implements SimpleInstance {
		private static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				LootItemCondition.CODEC.optionalFieldOf("player").forGetter(Instance::player),
				Codec.intRange(1, AdventSchedule.LAST_DAY).fieldOf("min_day").forGetter(Instance::minDay)
		).apply(instance, Instance::new));
	}

	@Override public Codec<Instance> codec() { return Instance.CODEC; }

	public void fire(ServerPlayer player, int day) {
		this.trigger(player, instance -> AdventSchedule.open(day, instance.minDay()));
	}
}
