package bountifulcrops.cooking;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;

/** 술의 도수. 마시면 취하고, 취했을 때 또 마시면 도수에 따라 탈이 날 수 있다. */
public enum Alcohol implements StringRepresentable {
	WEAK("weak", 10, new Trouble(MobEffects.HUNGER, 10)),
	MEDIUM("medium", 25, new Trouble(MobEffects.HUNGER, 15), new Trouble(MobEffects.NAUSEA, 8)),
	STRONG("strong", 50, new Trouble(MobEffects.NAUSEA, 10), new Trouble(MobEffects.POISON, 4));

	/** 취기가 이어지는 틱. 마실 때마다 처음부터 다시 센다. */
	static final int TIPSY_TIME = 1200;
	public static final Codec<Alcohol> CODEC = StringRepresentable.fromEnum(Alcohol::values);
	private static final StreamCodec<ByteBuf, Alcohol> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(id -> values()[id], Alcohol::ordinal);

	public static final Holder<MobEffect> TIPSY = Registry.registerForHolder(
		BuiltInRegistries.MOB_EFFECT, BountifulCooking.id("tipsy"), new MobEffect(MobEffectCategory.NEUTRAL, 0xF0B030) {
		}
	);
	/** 지금 또 마셨을 때 탈이 날 확률(%). 취기가 없으면 뜻이 없다. */
	static final AttachmentType<Integer> CHANCE = AttachmentRegistry.createPersistent(BountifulCooking.id("sickness_chance"), Codec.INT);

	private record Trouble(Holder<MobEffect> effect, int seconds) {
	}

	private final String id;
	/** 취했을 때 한 잔마다 오르는 확률(%). */
	final int chance;
	private final List<Trouble> troubles;

	Alcohol(final String id, final int chance, final Trouble... troubles) {
		this.id = id;
		this.chance = chance;
		this.troubles = List.of(troubles);
	}

	@Override
	public String getSerializedName() {
		return this.id;
	}

	/** 취하게 한다. 이미 취해 있었으면 탈이 날 확률을 올리고 그 확률로 부작용 하나를 준다. */
	private void drink(final LivingEntity user) {
		int total = 0;
		// 취기가 끝났거나 우유를 마셨으면 확률도 처음부터 다시 센다
		if (user.hasEffect(TIPSY)) {
			total = Math.min(100, user.getAttachedOrElse(CHANCE, 0) + this.chance);
			if (user.getRandom().nextInt(100) < total) {
				Trouble trouble = Util.getRandom(this.troubles, user.getRandom());
				user.addEffect(new MobEffectInstance(trouble.effect, trouble.seconds * 20));
			}
		}
		user.setAttached(CHANCE, total);
		user.addEffect(new MobEffectInstance(TIPSY, TIPSY_TIME));
	}

	/** 술을 다 마셨을 때 일어나는 일. */
	record DrinkEffect(Alcohol alcohol) implements ConsumeEffect {
		static final ConsumeEffect.Type<DrinkEffect> TYPE = Registry.register(
			BuiltInRegistries.CONSUME_EFFECT_TYPE,
			BountifulCooking.id("alcohol"),
			new ConsumeEffect.Type<>(
				Alcohol.CODEC.fieldOf("strength").xmap(DrinkEffect::new, DrinkEffect::alcohol),
				StreamCodec.<RegistryFriendlyByteBuf, DrinkEffect, Alcohol>composite(Alcohol.STREAM_CODEC, DrinkEffect::alcohol, DrinkEffect::new)
			)
		);

		@Override
		public ConsumeEffect.Type<DrinkEffect> getType() {
			return TYPE;
		}

		@Override
		public boolean apply(final Level level, final ItemStack stack, final LivingEntity user) {
			this.alcohol.drink(user);
			return true;
		}
	}
}
