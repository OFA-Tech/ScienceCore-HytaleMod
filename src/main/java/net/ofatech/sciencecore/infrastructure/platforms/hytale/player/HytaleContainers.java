package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import net.ofatech.controlcore.domain.guard.Failures;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.system.Log;
import org.joml.Vector3d;
import org.joml.Vector3i;

/** Chests and other container blocks, from Hytale's own index of the loaded ones. Never loads land. */
final class HytaleContainers {

    private final PlayerReads reads;
    private final Log log;
    private final AtomicBoolean lookFailed = new AtomicBoolean();

    /** @param reads switched off if this Hytale version has no way to look into a container */
    HytaleContainers(PlayerReads reads, Log log) {
        this.reads = reads;
        this.log = log;
    }

    List<Bodies.Container> near(World world, Bodies.Eyes eyes) {
        Store<ChunkStore> store = world.getChunkStore().getStore();
        List<Ref<ChunkStore>> found = new ArrayList<>();
        // The index holds a corner of each block, up to one block further away than its middle.
        store.getResource(BlockModule.get().getItemContainerSpatialResourceType())
                .getSpatialStructure()
                .collect(new Vector3d(eyes.x(), eyes.y(), eyes.z()), Emission.REACH + 1, found);
        List<Bodies.Container> containers = new ArrayList<>(found.size());
        for (Ref<ChunkStore> block : found) {
            containers.add(new Block(this, eyes.world(), block));
        }
        return containers;
    }

    /** Equal for the same block for as long as it stays loaded. */
    private record Block(HytaleContainers all, String world, Ref<ChunkStore> block) implements Bodies.Container {

        @Override
        public Optional<Bodies.Contents> look() {
            // Broken, or its land was unloaded.
            if (!block.isValid()) {
                return Optional.empty();
            }
            try {
                return contents();
            } catch (LinkageError e) {
                all.reads.switchOff(e);
                return Optional.empty();
            } catch (Throwable e) {
                // Only this container gives nothing. One log line for all, as there can be thousands.
                if (all.lookFailed.compareAndSet(false, true)) {
                    all.log.error("A container could not be read, so it gives no radiation until it can", e);
                }
                Failures.throwIfFatal(e);
                return Optional.empty();
            }
        }

        private Optional<Bodies.Contents> contents() {
            Store<ChunkStore> store = block.getStore();
            ItemContainerBlock container = store.getComponent(block, ItemContainerBlock.getComponentType());
            BlockModule.BlockStateInfo info = store.getComponent(block, BlockModule.BlockStateInfo.getComponentType());
            Vector3i at = new Vector3i();
            if (container == null || info == null || !info.fillWorldPos(store, at)) {
                return Optional.empty();
            }
            var inside = container.getItemContainer();
            // Hytale has not rolled its loot yet.
            if (container.getDroplist() != null && inside.isEmpty()) {
                return Optional.empty();
            }
            List<String> stacks = new ArrayList<>();
            inside.forEach((slot, stack) -> {
                if (!ItemStack.isEmpty(stack)) {
                    stacks.add(stack.getItemId());
                }
            });
            return Optional.of(new Bodies.Contents(new BlockSpot(world, at.x(), at.y(), at.z()), stacks));
        }
    }
}
