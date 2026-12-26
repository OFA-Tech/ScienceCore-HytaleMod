package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import com.hypixel.hytale.builtin.triggervolumes.TriggerVolumesPlugin;
import com.hypixel.hytale.builtin.triggervolumes.effect.builtin.rules.NoDamageRule;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentRegistryProxy;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.component.system.RefChangeSystem;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.protocol.DrawType;
import com.hypixel.hytale.protocol.Opacity;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.InventoryChangeEvent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.EntityModule;
import com.hypixel.hytale.server.core.modules.entity.component.Intangible;
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.ofatech.controlcore.domain.guard.Failures;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.model.radiation.WholeHits;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.system.Log;
import org.joml.Vector3d;

public final class HytaleBodies implements Bodies {

    private static final String SICK = "SC_Radiation_Sick";
    static final String DAMAGE = "SC_Radiation";
    static final String DEATH = "sciencecore.death.radiation";

    private final ComponentRegistryProxy<EntityStore> registry;
    private final Log log;

    private final Map<UUID, WholeHits> hits = new ConcurrentHashMap<>();

    /** Read again after a change, and in another world, where the player is another entity. */
    private final Map<UUID, Carried> carried = new ConcurrentHashMap<>();

    private final AtomicBoolean carriedFailed = new AtomicBoolean();
    private final AtomicBoolean droppedFailed = new AtomicBoolean();
    private volatile boolean hearsChanges;
    private volatile HytaleHealing healing;

    /** Whose turn failed last time, so that a lasting fault is logged once and not every second. */
    private final Set<UUID> failing = ConcurrentHashMap.newKeySet();

    public HytaleBodies(ComponentRegistryProxy<EntityStore> registry, Log log) {
        this.registry = registry;
        this.log = log;
    }

    @Override
    public void everySecond(Consumer<Body> turn) {
        registry.registerSystem(new Turns(turn));
        try {
            registry.registerSystem(new InventoryChanges());
            hearsChanges = true;
        } catch (Throwable e) {
            carriedFails(e);
        }
    }

    @Override
    public void weakenHealing(Function<PlayerId, Healing> healing) {
        this.healing = new HytaleHealing(healing, log);
        this.healing.register(registry);
    }

    @Override
    public void forget(PlayerId player) {
        if (healing != null) {
            healing.forget(player.value());
        }
        carried.remove(player.value());
        hits.remove(player.value());
    }

    private void carriedFails(Throwable e) {
        if (carriedFailed.compareAndSet(false, true)) {
            log.error("What players carry could not be read, so it gives no radiation", e);
        }
        Failures.throwIfFatal(e);
    }

    private record Carried(Ref<EntityStore> entity, List<String> stacks) {}

    @Override
    public void onRevived(Consumer<PlayerId> listener) {
        registry.registerSystem(new Revivals(listener));
    }

    private final class Turns extends DelayedEntitySystem<EntityStore> {

        private final Consumer<Body> turn;

        Turns(Consumer<Body> turn) {
            super(1);
            this.turn = turn;
        }

        @Override
        public SystemGroup<EntityStore> getGroup() {
            return DamageModule.get().getGatherDamageGroup();
        }

        @Override
        public Query<EntityStore> getQuery() {
            return Query.and(
                    PlayerRef.getComponentType(),
                    EntityStatMap.getComponentType(),
                    EffectControllerComponent.getComponentType());
        }

        @Override
        public boolean isParallel(int chunkSize, int taskCount) {
            return false;
        }

        @Override
        public void tick(
                float seconds,
                int index,
                @Nonnull ArchetypeChunk<EntityStore> chunk,
                @Nonnull Store<EntityStore> store,
                @Nonnull CommandBuffer<EntityStore> commands) {
            UUID player =
                    chunk.getComponent(index, PlayerRef.getComponentType()).getUuid();
            try {
                turn.accept(new HytaleBody(player, index, chunk, commands));
                failing.remove(player);
            } catch (Throwable e) {
                if (failing.add(player)) {
                    log.error("The radiation of player " + player + " could not be worked out", e);
                }
                Failures.throwIfFatal(e);
            }
        }
    }

    private final class InventoryChanges extends EntityEventSystem<EntityStore, InventoryChangeEvent> {

        InventoryChanges() {
            super(InventoryChangeEvent.class);
        }

        @Override
        public Query<EntityStore> getQuery() {
            return PlayerRef.getComponentType();
        }

        @Override
        public void handle(
                int index,
                @Nonnull ArchetypeChunk<EntityStore> chunk,
                @Nonnull Store<EntityStore> store,
                @Nonnull CommandBuffer<EntityStore> commands,
                @Nonnull InventoryChangeEvent event) {
            carried.remove(
                    chunk.getComponent(index, PlayerRef.getComponentType()).getUuid());
        }
    }

    private final class Revivals extends RefChangeSystem<EntityStore, DeathComponent> {

        private final Consumer<PlayerId> listener;

        Revivals(Consumer<PlayerId> listener) {
            this.listener = listener;
        }

        @Override
        public ComponentType<EntityStore, DeathComponent> componentType() {
            return DeathComponent.getComponentType();
        }

        @Override
        public Query<EntityStore> getQuery() {
            return PlayerRef.getComponentType();
        }

        @Override
        public void onComponentAdded(
                @Nonnull Ref<EntityStore> ref,
                @Nonnull DeathComponent death,
                @Nonnull Store<EntityStore> store,
                @Nonnull CommandBuffer<EntityStore> commands) {}

        @Override
        public void onComponentSet(
                @Nonnull Ref<EntityStore> ref,
                @Nullable DeathComponent before,
                @Nonnull DeathComponent after,
                @Nonnull Store<EntityStore> store,
                @Nonnull CommandBuffer<EntityStore> commands) {}

        @Override
        public void onComponentRemoved(
                @Nonnull Ref<EntityStore> ref,
                @Nonnull DeathComponent death,
                @Nonnull Store<EntityStore> store,
                @Nonnull CommandBuffer<EntityStore> commands) {
            try {
                PlayerRef player = store.getComponent(ref, PlayerRef.getComponentType());
                if (player != null) {
                    listener.accept(PlayerId.of(player.getUuid()));
                }
            } catch (Throwable e) {
                // This runs inside Hytale's own change of the player.
                log.error("The dose of a player who came back from death could not be cleared", e);
                Failures.throwIfFatal(e);
            }
        }
    }

    private final class HytaleBody implements Body {

        private final UUID player;
        private final int index;
        private final ArchetypeChunk<EntityStore> chunk;
        private final CommandBuffer<EntityStore> commands;
        private final Ref<EntityStore> entity;
        private final EntityStatMap stats;
        private final EffectControllerComponent effects;
        private SectionReader blocks;

        HytaleBody(UUID player, int index, ArchetypeChunk<EntityStore> chunk, CommandBuffer<EntityStore> commands) {
            this.player = player;
            this.index = index;
            this.chunk = chunk;
            this.commands = commands;
            entity = chunk.getReferenceTo(index);
            stats = chunk.getComponent(index, EntityStatMap.getComponentType());
            effects = chunk.getComponent(index, EffectControllerComponent.getComponentType());
        }

        @Override
        public PlayerId player() {
            return PlayerId.of(player);
        }

        @Override
        public boolean dead() {
            return chunk.getArchetype().contains(DeathComponent.getComponentType());
        }

        @Override
        public boolean canBeHurt() {
            // The same questions as Hytale's own DamageSystems, which cancel every hit if one of them says no.
            Player self = chunk.getComponent(index, Player.getComponentType());
            return !chunk.getArchetype().contains(Invulnerable.getComponentType())
                    && !chunk.getArchetype().contains(Intangible.getComponentType())
                    && !effects.isInvulnerable()
                    && (self == null || !self.hasSpawnProtection())
                    && !commands.getExternalData()
                            .getWorld()
                            .getGameplayConfig()
                            .getCombatConfig()
                            .isPlayerIncomingDamageDisabled()
                    && !inNoDamageZone();
        }

        private boolean inNoDamageZone() {
            TriggerVolumesPlugin zones = TriggerVolumesPlugin.get();
            TransformComponent place = chunk.getComponent(index, TransformComponent.getComponentType());
            if (zones == null || place == null) {
                return false;
            }
            return commands
                    .getResource(zones.getManagerResourceType())
                    .getActiveRules(place.getPosition(), NoDamageRule.class)
                    .stream()
                    .anyMatch(rule -> !rule.isPvpOnly() && rule.protects("Player"));
        }

        @Override
        public List<String> carried() {
            if (!hearsChanges) {
                return List.of();
            }
            Carried last = carried.get(player);
            if (last == null || !last.entity().equals(entity)) {
                last = new Carried(entity, stacks());
                carried.put(player, last);
            }
            return last.stacks();
        }

        @Override
        public List<Dropped> dropped(int most) {
            if (droppedFailed.get()) {
                return List.of();
            }
            try {
                Eyes eyes = eyes();
                Vector3d from = new Vector3d(eyes.x(), eyes.y(), eyes.z());
                var index = commands.getResource(EntityModule.get().getItemSpatialResourceType())
                        .getSpatialStructure();
                List<Ref<EntityStore>> near = new ArrayList<>();
                // Hytale sorts all it finds, which is slow for thousands, so look further only while there are too few.
                for (double reach = 2; reach <= Emission.REACH && near.size() < most; reach *= 2) {
                    near.clear();
                    index.ordered(from, reach, near);
                }
                List<Dropped> stacks = new ArrayList<>();
                for (Ref<EntityStore> ref : near.subList(0, Math.min(most, near.size()))) {
                    // The index is as old as the last tick, so a stack may be gone by now.
                    if (!ref.isValid()) {
                        continue;
                    }
                    ItemComponent item = commands.getComponent(ref, ItemComponent.getComponentType());
                    TransformComponent place = commands.getComponent(ref, TransformComponent.getComponentType());
                    if (item != null && place != null && !ItemStack.isEmpty(item.getItemStack())) {
                        var at = place.getPosition();
                        stacks.add(new Dropped(
                                item.getItemStack().getItemId(),
                                new BlockSpot(eyes.world(), (int) Math.floor(at.x()), (int) Math.floor(at.y()), (int)
                                        Math.floor(at.z()))));
                    }
                }
                return stacks;
            } catch (Throwable e) {
                if (droppedFailed.compareAndSet(false, true)) {
                    log.error("Stacks on the ground could not be read, so they give no radiation", e);
                }
                Failures.throwIfFatal(e);
                return List.of();
            }
        }

        @Override
        public Eyes eyes() {
            var eyes = TargetUtil.getLook(entity, commands).getPosition();
            return new Eyes(commands.getExternalData().getWorld().getName(), eyes.x(), eyes.y(), eyes.z());
        }

        @Override
        public Optional<Block> block(BlockSpot spot) {
            if (blocks == null) {
                blocks = new SectionReader(commands.getExternalData().getWorld().getChunkStore());
            }
            // Only looks at land in memory; the calls that load it are the ones ending in Async.
            if (!blocks.hasStorageInMemory(spot.x(), spot.y(), spot.z())) {
                return Optional.empty();
            }
            int id = blocks.getBlock(spot.x(), spot.y(), spot.z());
            BlockType type =
                    id == BlockType.EMPTY_ID ? null : BlockType.getAssetMap().getAsset(id);
            int fluidId = blocks.getFluidId(spot.x(), spot.y(), spot.z());
            Fluid fluid = fluidId == Fluid.EMPTY_ID ? null : Fluid.getAssetMap().getAsset(fluidId);
            return Optional.of(new Block(
                    type == null || type.getItem() == null ? "" : type.getItem().getId(),
                    type != null && fills(type),
                    fluid == null ? "" : fluid.getId()));
        }

        private static boolean fills(BlockType type) {
            return type.getOpacity() == Opacity.Solid
                    && (type.getDrawType() == DrawType.Cube || type.getDrawType() == DrawType.CubeWithModel);
        }

        private List<String> stacks() {
            try {
                List<String> stacks = new ArrayList<>();
                for (var part : InventoryComponent.EVERYTHING) {
                    InventoryComponent inventory = chunk.getComponent(index, part);
                    if (inventory != null) {
                        inventory.getInventory().forEach((slot, stack) -> {
                            if (!ItemStack.isEmpty(stack)) {
                                stacks.add(stack.getItemId());
                            }
                        });
                    }
                }
                return List.copyOf(stacks);
            } catch (Throwable e) {
                carriedFails(e);
                return List.of();
            }
        }

        @Override
        public void takeHealth(double share, double floor) {
            DamageCause cause = DamageCause.getAssetMap().getAsset(DAMAGE);
            if (cause == null) {
                // Dying of a deadly dose matters more than the armour, which this one wears out.
                cause = DamageCause.getAssetMap().getAsset("Environment");
            }
            var health = stats.get(DefaultEntityStatTypes.getHealth());
            if (cause == null || health == null) {
                return;
            }
            int amount = hits.computeIfAbsent(player, id -> new WholeHits())
                    .next(health.get(), health.getMax(), share, floor);
            if (amount > 0) {
                var source = new Damage.EnvironmentSource(DEATH);
                DamageSystems.executeDamage(entity, commands, new Damage(source, cause, amount));
            }
        }

        @Override
        public void slow(boolean slow) {
            int index = EntityEffect.getAssetMap().getIndex(SICK);
            EntityEffect effect = EntityEffect.getAssetMap().getAsset(SICK);
            if (effect == null) {
                return;
            }
            if (slow) {
                effects.addEffect(entity, effect, effect.getDuration(), OverlapBehavior.OVERWRITE, commands);
            } else if (effects.hasEffect(index)) {
                effects.removeEffect(entity, index, commands);
            }
        }
    }
}
