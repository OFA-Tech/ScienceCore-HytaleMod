package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.entity.entities.player.hud.HudManager;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.controlcore.domain.guard.Failures;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.DoseLine;
import net.ofatech.sciencecore.domain.ports.system.Log;

public final class HytaleDoseLine implements DoseLine {

    private static final String KEY = "ScienceCore_Radiation";
    private static final String LAYOUT = "Pages/ScienceCore/DoseLine.ui";

    private final Log log;

    /** Who has the line, so that nothing is sent every second for everybody else. */
    private final Set<PlayerId> shown = ConcurrentHashMap.newKeySet();

    public HytaleDoseLine(Log log) {
        this.log = log;
    }

    @Override
    public void show(PlayerId player, Optional<String> text) {
        if (text.isPresent() || shown.contains(player)) {
            PlayerRef ref = Universe.get().getPlayer(player.value());
            Ref<EntityStore> entity = ref != null ? ref.getReference() : null;
            if (entity != null && entity.isValid()) {
                Store<EntityStore> store = entity.getStore();
                // Not at once, because this is called while the world goes through its players.
                store.getExternalData().getWorld().execute(() -> draw(player, ref, entity, store, text));
            }
        }
    }

    private void draw(
            PlayerId id, PlayerRef ref, Ref<EntityStore> entity, Store<EntityStore> store, Optional<String> text) {
        try {
            Player player = entity.isValid() ? store.getComponent(entity, Player.getComponentType()) : null;
            if (player == null) {
                return;
            }
            HudManager hud = player.getHudManager();
            if (text.isEmpty()) {
                hud.removeCustomHud(ref, KEY);
                // Only now: while the player changes worlds nothing is drawn, and the next second tries again.
                shown.remove(id);
            } else if (hud.getCustomHud(KEY) instanceof Line line) {
                line.text = text.get();
                UICommandBuilder commands = new UICommandBuilder();
                line.fill(commands);
                line.update(false, commands);
            } else {
                shown.add(id);
                hud.addCustomHud(ref, new Line(ref, text.get()));
            }
        } catch (Throwable e) {
            log.error("Could not draw the radiation line of " + ref.getUsername(), e);
            Failures.throwIfFatal(e);
        }
    }

    private static final class Line extends CustomUIHud {

        private volatile String text;

        Line(PlayerRef player, String text) {
            super(player, KEY);
            this.text = text;
        }

        @Override
        protected void build(UICommandBuilder commands) {
            commands.append(LAYOUT);
            fill(commands);
        }

        private void fill(UICommandBuilder commands) {
            commands.set("#ScienceCoreDose.Text", text);
        }
    }
}
