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
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import javax.annotation.Nonnull;
import net.ofatech.controlcore.domain.guard.Failures;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.model.radiation.HealingWatch;
import net.ofatech.sciencecore.domain.ports.system.Log;

/**
 * Takes back a part of what heals a player. Hytale has no event for healing, and its switch that refuses it is reset by
 * its own systems in every tick. So health is compared before and after the two systems in which items and effects heal.
 */
final class HytaleHealing {

    private final Map<UUID, HealingWatch> watches = new ConcurrentHashMap<>();
    private final AtomicBoolean failed = new AtomicBoolean();
    private final Function<PlayerId, Healing> healing;
    private final Log log;

    HytaleHealing(Function<PlayerId, Healing> healing, Log log) {
        this.healing = healing;
        this.log = log;
    }

    void register(ComponentRegistryProxy<EntityStore> registry) {
        try {
            registry.registerSystem(new Hits());
            registry.registerSystem(new Before());
            registry.registerSystem(new After());
        } catch (Throwable e) {
            fails(e);
        }
    }

    void forget(UUID player) {
        watches.remove(player);
    }

    private void fails(Throwable e) {
        if (failed.compareAndSet(false, true)) {
            log.error("Radiation can't weaken healing, so food and potions heal as always", e);
        }
        Failures.throwIfFatal(e);
    }

    private HealingWatch watch(int index, ArchetypeChunk<EntityStore> chunk) {
        UUID player = chunk.getComponent(index, PlayerRef.getComponentType()).getUuid();
        return watches.computeIfAbsent(player, id -> new HealingWatch());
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
        if (failed.get()) {
            return;
        }
        try {
            var health =
                    chunk.getComponent(index, EntityStatMap.getComponentType()).get(DefaultEntityStatTypes.getHealth());
            if (health != null) {
                watch(index, chunk).before(health.get());
            }
        } catch (Throwable e) {
            fails(e);
        }
    }

    private void after(int index, ArchetypeChunk<EntityStore> chunk) {
        if (failed.get()) {
            return;
        }
        try {
            EntityStatMap stats = chunk.getComponent(index, EntityStatMap.getComponentType());
            int id = DefaultEntityStatTypes.getHealth();
            var health = stats.get(id);
            if (health == null) {
                return;
            }
            UUID player =
                    chunk.getComponent(index, PlayerRef.getComponentType()).getUuid();
            double back = watch(index, chunk).after(health.get(), () -> healing.apply(PlayerId.of(player)));
            if (back > 0) {
                stats.subtractStatValue(id, (float) back);
            }
        } catch (Throwable e) {
            fails(e);
        }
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
            if (failed.get() || damage.isCancelled()) {
                return;
            }
            try {
                watch(index, chunk).hit(damage.getAmount());
            } catch (Throwable e) {
                fails(e);
            }
        }
    }
}
