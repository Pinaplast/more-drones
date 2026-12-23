package sahed.compat;

import arc.Events;
import arc.util.Log;
import mindustry.content.TechTree;
import mindustry.content.TechTree.TechNode;
import mindustry.game.EventType.ContentInitEvent;
import mindustry.game.Objectives.Produce;
import mindustry.game.Objectives.Research;
import mindustry.ctype.UnlockableContent;
import mindustry.type.ItemStack;
import mindustry.world.Block;
import sahed.content.SBlocks;
import sahed.content.SItems;
import sahed.content.SUnitTypes;

import static mindustry.type.ItemStack.with;

/**
 * Attaches our production chain to vanilla research nodes. Only public
 * TechTree nodes are created; nothing inside ECLIPSE is patched or modified.
 */
public final class EclipseTree{
    private static boolean loaded;

    private EclipseTree(){}

    public static void register(){
        Events.on(ContentInitEvent.class, e -> load());
    }

    static void load(){
        if(loaded) return;
        loaded = true;

        // Plastic factory skips ECLIPSE's polyethylene chain: it is a mid-game
        // route after the vanilla oil extractor, additionally gated on spore
        // pods. The research is deliberately expensive because it bypasses the
        // plastanium/ECLIPSE route.
        TechNode plasticFactory = attach(
            "oil-extractor",
            SBlocks.plasticFactory,
            with(mindustry.content.Items.copper, 300, mindustry.content.Items.lead, 240, mindustry.content.Items.graphite, 180, mindustry.content.Items.silicon, 120, mindustry.content.Items.metaglass, 60)
        );
        plasticFactory.objectives.add(new Research(mindustry.content.Items.sporePod));
        node(plasticFactory, SItems.plastic, with());

        //battery line is gated by the vanilla large battery, and paid mostly in titanium
        TechNode batteryFactory = attach(
            "battery-large",
            SBlocks.batteryFactory,
            with(mindustry.content.Items.titanium, 500, mindustry.content.Items.lead, 1000, mindustry.content.Items.silicon, 500)
        );
        node(batteryFactory, SItems.batteryEmpty, with());

        TechNode charger = node(
            batteryFactory,
            SBlocks.batteryCharger,
            with(mindustry.content.Items.titanium, 250, mindustry.content.Items.lead, 600, mindustry.content.Items.silicon, 300)
        );
        node(charger, SItems.batteryCharged, with());
        node(charger, SBlocks.electroStation, with(mindustry.content.Items.titanium, 300, mindustry.content.Items.lead, 700, mindustry.content.Items.silicon, 350, mindustry.content.Items.metaglass, 200));

        //the Shahed branch stays on the vanilla air factory and only opens after
        //our plastic factory and its plastic item have been researched
        TechNode shahedFactory = attach(
            "air-factory",
            SBlocks.shahedFactory,
            with(mindustry.content.Items.copper, 120, mindustry.content.Items.lead, 110, mindustry.content.Items.silicon, 90, mindustry.content.Items.titanium, 90, mindustry.content.Items.metaglass, 60)
        );
        shahedFactory.objectives.add(new Research(SBlocks.plasticFactory));
        shahedFactory.objectives.add(new Research(SItems.plastic));
        node(shahedFactory, SItems.payload, with());

        TechNode warheadFactory = attach(
            "pyratite-mixer",
            SBlocks.warheadFactory,
            with(mindustry.content.Items.copper, 130, mindustry.content.Items.lead, 110, mindustry.content.Items.silicon, 90, mindustry.content.Items.titanium, 80, mindustry.content.Items.metaglass, 60)
        );
        node(warheadFactory, SItems.warhead, with());

        TechNode launcher = node(
            shahedFactory,
            SBlocks.launcher,
            with(mindustry.content.Items.copper, 150, mindustry.content.Items.lead, 130, mindustry.content.Items.silicon, 100, mindustry.content.Items.titanium, 90, mindustry.content.Items.metaglass, 60)
        );
        node(launcher, SUnitTypes.drone, with(mindustry.content.Items.silicon, 50, mindustry.content.Items.titanium, 40));

        //cargo line: the factory follows the Shahed branch. The stations are
        //shown next to the titanium conveyor / pulse conduit, but their research
        //is deliberately huge and stays locked until the first cargo drone kit
        //has actually been produced - the stations are what launch the drone.
        TechNode droneFactory = node(
            shahedFactory,
            SBlocks.droneFactory,
            with(mindustry.content.Items.titanium, 700, mindustry.content.Items.lead, 1100, mindustry.content.Items.silicon, 550, mindustry.content.Items.metaglass, 220)
        );
        node(droneFactory, SItems.droneKit, with(mindustry.content.Items.silicon, 100, mindustry.content.Items.titanium, 80));

        TechNode cargoStation = attach(
            "titanium-conveyor",
            SBlocks.cargoStation,
            with(mindustry.content.Items.titanium, 1800, mindustry.content.Items.lead, 3000, mindustry.content.Items.silicon, 1200, mindustry.content.Items.metaglass, 500)
        );
        cargoStation.objectives.add(new Produce(SItems.droneKit));

        TechNode liquidStation = attach(
            "pulse-conduit",
            SBlocks.liquidStation,
            with(mindustry.content.Items.titanium, 1800, mindustry.content.Items.lead, 3000, mindustry.content.Items.silicon, 1200, mindustry.content.Items.metaglass, 700)
        );
        liquidStation.objectives.add(new Produce(SItems.droneKit));

        Log.info("more-drones: tech tree attached");
    }

    private static TechNode attach(String parentName, Block content, ItemStack[] costs){
        TechNode parent = find(parentName);
        if(parent == null){
            Log.warn("more-drones: tech parent '@' not found, placing at the tree root", parentName);
            parent = TechTree.all.first();
        }
        return node(parent, content, costs);
    }

    private static TechNode node(TechNode parent, UnlockableContent content, ItemStack[] costs){
        TechNode existing = TechTree.all.find(n -> n.content == content);
        if(existing != null) return existing;

        return new TechNode(parent, content, costs);
    }

    private static TechNode find(String name){
        return TechTree.all.find(n -> n.content.name.equals(name));
    }
}
