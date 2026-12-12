package net.christmasmc.christmas.advent;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.criterion.SimpleCriterionTrigger;
import net.minecraft.advancements.criterion.ContextAwarePredicate;
import net.minecraft.server.level.ServerPlayer;

public final class AdventDayTrigger extends SimpleCriterionTrigger<AdventDayTrigger.Instance> {
	public record Instance(Optional<ContextAwarePredicate> player, int minDay) implements SimpleInstance {
		private static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ContextAwarePredicate.CODEC.optionalFieldOf("player").forGetter(Instance::player),
				Codec.intRange(1, AdventSchedule.LAST_DAY).fieldOf("min_day").forGetter(Instance::minDay)
		).apply(instance, Instance::new));
	}

	@Override public Codec<Instance> codec() { return Instance.CODEC; }

	public void fire(ServerPlayer player, int day) {
		this.trigger(player, instance -> day >= instance.minDay());
	}
}
