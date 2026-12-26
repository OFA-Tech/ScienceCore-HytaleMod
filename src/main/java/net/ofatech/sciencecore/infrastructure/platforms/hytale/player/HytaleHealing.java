package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentRegistryProxy;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.modules.entity.livingentity.LivingEntityEffectSystem;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.interaction.system.InteractionSystems;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import javax.annotation.Nonnull;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.ports.system.Log;

/**
 * Takes back a part of what heals a player. Hytale has no event for healing, and its switch that refuses it is reset by
 * its own systems in every tick. So health is compared before and after the two systems in which items and effects heal.
 */
final class HytaleHealing {

    private final Function<PlayerId, Healing> healing;
    private final HealingWatches watches;

    HytaleHealing(Function<PlayerId, Healing> healing, Log log) {
        this.healing = healing;
        this.watches = new HealingWatches(log);
    }

    void register(ComponentRegistryProxy<EntityStore> registry) {
        watches.start(
                () -> registry.registerSystem(new Hits()),
                () -> registry.registerSystem(new Before()),
                () -> registry.registerSystem(new After()));
    }

    void forget(UUID player) {
        watches.forget(player);
    }

    private static UUID player(int index, ArchetypeChunk<EntityStore> chunk) {
        return chunk.getComponent(index, PlayerRef.getComponentType()).getUuid();
    }

    private static Query<EntityStore> players() {
        return Query.and(PlayerRef.getComponentType(), EntityStatMap.getComponentType());
    }

    private static Set<Dependency<EntityStore>> healers(Order side) {
        return Set.of(
                new SystemDependency<>(side, LivingEntityEffectSystem.class),
                new SystemDependency<>(side, InteractionSystems.TickInteractionManagerSystem.class));
    }

    private void before(int index, ArchetypeChunk<EntityStore> chunk) {
        watches.with(player(index, chunk), watch -> {
            var health =
                    chunk.getComponent(index, EntityStatMap.getComponentType()).get(DefaultEntityStatTypes.getHealth());
            if (health != null) {
                watch.before(health.get());
            }
        });
    }

    private void after(int index, ArchetypeChunk<EntityStore> chunk) {
        UUID player = player(index, chunk);
        watches.with(player, watch -> {
            EntityStatMap stats = chunk.getComponent(index, EntityStatMap.getComponentType());
            int id = DefaultEntityStatTypes.getHealth();
            var health = stats.get(id);
            if (health == null) {
                return;
            }
            double back = watch.after(health.get(), () -> healing.apply(PlayerId.of(player)));
            if (back > 0) {
                stats.subtractStatValue(id, (float) back);
            }
        });
    }

    private final class Before extends EntityTickingSystem<EntityStore> {

        @Override
        public SystemGroup<EntityStore> getGroup() {
            return DamageModule.get().getGatherDamageGroup();
        }

        @Override
        public Set<Dependency<EntityStore>> getDependencies() {
            return healers(Order.BEFORE);
        }

        @Override
        public Query<EntityStore> getQuery() {
            return players();
        }

        @Override
        public void tick(
                float seconds,
                int index,
                @Nonnull ArchetypeChunk<EntityStore> chunk,
                @Nonnull Store<EntityStore> store,
                @Nonnull CommandBuffer<EntityStore> commands) {
            before(index, chunk);
        }
    }

    private final class After extends EntityTickingSystem<EntityStore> {

        @Override
        public SystemGroup<EntityStore> getGroup() {
            return DamageModule.get().getGatherDamageGroup();
        }

        @Override
        public Set<Dependency<EntityStore>> getDependencies() {
            return healers(Order.AFTER);
        }

        @Override
        public Query<EntityStore> getQuery() {
            return players();
        }

        @Override
        public void tick(
                float seconds,
                int index,
                @Nonnull ArchetypeChunk<EntityStore> chunk,
                @Nonnull Store<EntityStore> store,
                @Nonnull CommandBuffer<EntityStore> commands) {
            after(index, chunk);
        }
    }

    private final class Hits extends DamageEventSystem {

        @Override
        public SystemGroup<EntityStore> getGroup() {
            return DamageModule.get().getInspectDamageGroup();
        }

        @Override
        public Query<EntityStore> getQuery() {
            return players();
        }

        @Override
        public void handle(
                int index,
                @Nonnull ArchetypeChunk<EntityStore> chunk,
                @Nonnull Store<EntityStore> store,
                @Nonnull CommandBuffer<EntityStore> commands,
                @Nonnull Damage damage) {
            if (!damage.isCancelled()) {
                watches.with(player(index, chunk), watch -> watch.hit(damage.getAmount()));
            }
        }
    }
}
