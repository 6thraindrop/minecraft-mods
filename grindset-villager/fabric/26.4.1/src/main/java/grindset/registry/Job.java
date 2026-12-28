package grindset.registry;

import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;

/** 등록소를 만들 수 있는 직업. 바닐라 직업은 바닐라의 이름 순서대로 두고, 다른 모드의 직업은 그 뒤에 둔다. */
public enum Job {
	ARMORER(VillagerProfession.ARMORER),
	BUTCHER(VillagerProfession.BUTCHER),
	CARTOGRAPHER(VillagerProfession.CARTOGRAPHER),
	CLERIC(VillagerProfession.CLERIC),
	FARMER(VillagerProfession.FARMER),
	FISHERMAN(VillagerProfession.FISHERMAN),
	FLETCHER(VillagerProfession.FLETCHER),
	LEATHERWORKER(VillagerProfession.LEATHERWORKER),
	LIBRARIAN(VillagerProfession.LIBRARIAN),
	MASON(VillagerProfession.MASON),
	SHEPHERD(VillagerProfession.SHEPHERD),
	TOOLSMITH(VillagerProfession.TOOLSMITH),
	WEAPONSMITH(VillagerProfession.WEAPONSMITH),
	/** 요리 모드의 요리사. */
	COOK(ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.fromNamespaceAndPath("bountiful_cooking", "cook")));

	public final ResourceKey<VillagerProfession> profession;

	Job(final ResourceKey<VillagerProfession> profession) {
		this.profession = profession;
	}

	public String blockName() {
		return this.name().toLowerCase(Locale.ROOT) + "_registry";
	}

	/** 이 직업이 있는 모드가 깔려 있는지. 없어도 등록소 블록은 남겨 두어, 그 모드를 잠시 빼도 월드에서 사라지지 않는다. */
	public boolean isAvailable() {
		return FabricLoader.getInstance().isModLoaded(this.profession.identifier().getNamespace());
	}

	public boolean isJobOf(final Villager villager) {
		Holder<VillagerProfession> current = villager.getVillagerData().profession();
		return !villager.isBaby() && current.is(this.profession);
	}
}
