package grindset.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import grindset.Game;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.npc.villager.Villager;
import org.jspecify.annotations.Nullable;

/** 모든 등록소의 명단. {@link BookFile}이 월드와 함께 저장하므로 주민이나 등록소가 불러와지지 않은 동안에도 등록이 남는다. */
public class RegistryBook {
	/** 등록소 하나에 등록할 수 있는 주민 수. */
	public static final int LIMIT = 16;
	public static final Codec<RegistryBook> CODEC = Page.CODEC.listOf().xmap(RegistryBook::new, RegistryBook::pages);
	private final Map<GlobalPos, List<Member>> members = new HashMap<>();
	private final Map<UUID, GlobalPos> homes = new HashMap<>();
	/** 바뀔 때마다 부른다. */
	private Runnable onChange = () -> {};

	/** 이름과 레벨은 주민이 불러와지지 않았을 때 명단에 보여 주려고 마지막 모습을 적어 둔 것이다. */
	public record Member(UUID id, Component name, int level) {
		private static final Codec<Member> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(Member::id),
			Game.NAME_CODEC.fieldOf("name").forGetter(Member::name),
			Codec.INT.fieldOf("level").forGetter(Member::level)
		).apply(i, Member::new));

		static Member of(final Villager villager) {
			return new Member(villager.getUUID(), villager.getDisplayName().copy(), Game.tradeLevel(villager));
		}
	}

	private record Page(GlobalPos pos, List<Member> members) {
		/** 뒤 버전의 게임이 쓰는 것과 같은 모양. */
		private static final MapCodec<GlobalPos> PLACE = RecordCodecBuilder.mapCodec(i -> i.group(
			ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(GlobalPos::dimension),
			BlockPos.CODEC.fieldOf("pos").forGetter(GlobalPos::pos)
		).apply(i, GlobalPos::of));
		private static final Codec<Page> CODEC = RecordCodecBuilder.create(i -> i.group(
			PLACE.forGetter(Page::pos),
			Member.CODEC.listOf().fieldOf("members").forGetter(Page::members)
		).apply(i, Page::new));
	}

	RegistryBook() {
	}

	private RegistryBook(final List<Page> pages) {
		for (Page page : pages) {
			this.members.put(page.pos, new ArrayList<>(page.members));
			page.members.forEach(member -> this.homes.put(member.id, page.pos));
		}
	}

	private List<Page> pages() {
		return this.members.entrySet().stream().map(entry -> new Page(entry.getKey(), List.copyOf(entry.getValue()))).toList();
	}

	public static RegistryBook get(final MinecraftServer server) {
		return BookFile.open(server.overworld());
	}

	void onChange(final Runnable listener) {
		this.onChange = listener;
	}

	/** 이 주민이 등록된 등록소. */
	public @Nullable GlobalPos homeOf(final UUID villager) {
		return this.homes.get(villager);
	}

	public List<Member> members(final GlobalPos registry) {
		return List.copyOf(this.members.getOrDefault(registry, List.of()));
	}

	/** 다른 등록소에 있던 주민은 옮겨 온다. 이미 {@code limit}명이면 거짓이고 아무것도 바뀌지 않는다. */
	public boolean add(final GlobalPos registry, final Villager villager, final int limit) {
		if (this.members(registry).size() >= limit) {
			return false;
		}

		this.remove(villager.getUUID());
		this.members.computeIfAbsent(registry, key -> new ArrayList<>()).add(Member.of(villager));
		this.homes.put(villager.getUUID(), registry);
		this.onChange.run();
		return true;
	}

	public void remove(final UUID villager) {
		GlobalPos registry = this.homes.remove(villager);
		if (registry != null) {
			List<Member> list = this.members.get(registry);
			list.removeIf(member -> member.id.equals(villager));
			if (list.isEmpty()) {
				this.members.remove(registry);
			}

			this.onChange.run();
		}
	}

	public void removeAll(final GlobalPos registry) {
		this.members(registry).forEach(member -> this.remove(member.id));
	}

	/** 명단에 적어 둔 이름과 레벨을 지금 모습으로 고친다. */
	public void refresh(final Villager villager) {
		GlobalPos registry = this.homes.get(villager.getUUID());
		if (registry != null) {
			Member now = Member.of(villager);
			List<Member> list = this.members.get(registry);
			for (int i = 0; i < list.size(); i++) {
				if (list.get(i).id.equals(now.id) && !list.get(i).equals(now)) {
					list.set(i, now);
					this.onChange.run();
				}
			}
		}
	}
}
