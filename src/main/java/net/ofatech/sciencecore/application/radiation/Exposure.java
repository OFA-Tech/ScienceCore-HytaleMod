package net.ofatech.sciencecore.application.radiation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.sciencecore.application.materials.MaterialService;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;
import net.ofatech.sciencecore.domain.model.radiation.BlockLine;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.Shield;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

/** What reaches a player from everything around and on them, before suit and race. */
public final class Exposure {

    /**
     * Spots with sources whose blocks in between are looked at for one player.
     * shortcut: behind this many stronger sources that are all walled off, an open one is missed; raise it if that happens.
     */
    public static final int MOST_LINES = 32;

    private static final int LOOK_AGAIN = 5;

    private final Sources sources;
    private final PlacedSources placed;
    private final FoundSources found;
    private final MaterialService materials;
    private final Map<PlayerId, Seen> seen = new ConcurrentHashMap<>();

    public Exposure(Sources sources, PlacedSources placed, FoundSources found, MaterialService materials) {
        this.sources = sources;
        this.placed = placed;
        this.found = found;
        this.materials = materials;
    }

    /** Call it once a second for each player, during their turn. */
    public List<Reaching> reaching(Bodies.Body body) {
        List<Reaching> reaching = new ArrayList<>();
        for (Sources.Stack stack : sources.of(body.carried())) {
            reaching.add(new Reaching(
                    stack.emission(),
                    Reaching.From.CARRIED,
                    stack.itemId(),
                    Optional.empty(),
                    Optional.of(body.player())));
        }
        Bodies.Eyes eyes = body.eyes();
        List<PlacedSources.Near> candidates = found.near(body, eyes);
        candidates.addAll(placed.near(eyes.world(), eyes.x(), eyes.y(), eyes.z(), MOST_LINES));
        if (candidates.isEmpty()) {
            seen.remove(body.player());
            return reaching;
        }
        Seen before = seen.compute(
                body.player(),
                (player, last) ->
                        last == null || last.seconds >= LOOK_AGAIN || !last.eyes.equals(eyes) ? new Seen(eyes) : last);
        before.seconds++;
        candidates.sort(Comparator.comparingDouble(PlacedSources.Near::rate).reversed());
        Set<BlockSpot> lines = new HashSet<>();
        for (PlacedSources.Near candidate : candidates) {
            lines.add(candidate.source().spot());
            if (lines.size() > MOST_LINES || Emission.full(Reaching.emissions(reaching), candidate.rate())) {
                break;
            }
            double rate = candidate.rate()
                    * before.passes.computeIfAbsent(candidate.source().spot(), spot -> passes(body, spot));
            if (rate > 0) {
                PlacedSources.Placed source = candidate.source();
                Emission whole = source.emission();
                reaching.add(new Reaching(
                        new Emission(whole.kind(), rate, whole.source()),
                        source.from(),
                        source.itemId().isEmpty()
                                ? before.names.computeIfAbsent(source.spot(), spot -> name(body, spot))
                                : source.itemId(),
                        Optional.of(source.spot()),
                        source.owner()));
            }
        }
        return reaching;
    }

    public void forget(PlayerId player) {
        seen.remove(player);
    }

    private static String name(Bodies.Body body, BlockSpot spot) {
        return body.block(spot).map(Bodies.Block::itemId).orElse("");
    }

    private double passes(Bodies.Body body, BlockSpot source) {
        Bodies.Eyes eyes = body.eyes();
        double share = 1;
        for (BlockSpot spot : BlockLine.between(eyes.x(), eyes.y(), eyes.z(), source)) {
            Optional<Bodies.Block> block = body.block(spot);
            if (block.isEmpty()) {
                return 0;
            }
            share *= passes(block.get());
        }
        return share;
    }

    private double passes(Bodies.Block block) {
        double otherwise = block.full() ? Shield.FULL_BLOCK : 1;
        double solid = materials
                .ofItem(block.itemId())
                .filter(of -> block.full() && of.form().equals("block"))
                .map(MaterialForm::materialId)
                .map(material -> Shield.of(material, otherwise))
                .orElse(otherwise);
        double liquid = materials
                .ofLiquid(block.liquidId())
                .map(material -> Shield.of(material, 1))
                .orElse(1.0);
        return solid * liquid;
    }

    /** What the blocks in between let through and what the sources are called, while the player stands still. */
    private static final class Seen {

        private final Bodies.Eyes eyes;
        private final Map<BlockSpot, Double> passes = new HashMap<>();
        private final Map<BlockSpot, String> names = new HashMap<>();
        private int seconds;

        Seen(Bodies.Eyes eyes) {
            this.eyes = eyes;
        }
    }
}
