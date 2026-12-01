package de.swfdtf.core;

import de.swfdtf.core.api.PluginEventBus;
import de.swfdtf.core.api.PluginEventListener;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #2848}: Plugin A sendet {@code QuestCompletedEvent}, Plugin B empfängt es über
 * {@code @PluginEventListener}, obwohl beide in getrennten {@code ModuleLayer}s mit getrennten Klassenladern laufen
 * und jeweils eine eigene Record-Klasse gleichen Namens besitzen.
 */
class PluginIpcEventBusTest {

    private static final String SENDER = """
            package plugin.questa;
            import de.swfdtf.core.api.IsolatedPlugin;
            import de.swfdtf.core.api.PluginContext;
            import de.swfdtf.core.api.PluginEventBus;
            public final class QuestSender implements IsolatedPlugin {
                private PluginContext context;
                public void start(PluginContext context) { this.context = context; }
                public String invoke(String command) {
                    QuestCompletedEvent event = new QuestCompletedEvent(command, 250,
                            java.util.List.of("sword", "potion"), Rank.GOLD, new Reward("gems", 3L));
                    return Integer.toString(context.service(PluginEventBus.class).publish(event));
                }
            }
            """;

    private static final String SENDER_EVENT = """
            package plugin.questa;
            public record QuestCompletedEvent(String questId, int xp, java.util.List<String> items, Rank rank,
                                              Reward bonus) { }
            """;

    private static final String RECEIVER = """
            package plugin.questb;
            import de.swfdtf.core.api.IsolatedPlugin;
            import de.swfdtf.core.api.PluginContext;
            import de.swfdtf.core.api.PluginEventBus;
            import de.swfdtf.core.api.PluginEventListener;
            public final class QuestReceiver implements IsolatedPlugin {
                private volatile QuestCompletedEvent last;
                private int received;
                public void start(PluginContext context) { context.service(PluginEventBus.class).subscribe(this); }
                @PluginEventListener
                public void onQuestCompleted(QuestCompletedEvent event) { last = event; received++; }
                public String invoke(String command) {
                    QuestCompletedEvent e = last;
                    if (e == null) { return "none"; }
                    return received + "|" + e.questId() + "|" + e.xp() + "|" + e.items() + "|" + e.rank()
                            + "|" + e.bonus().kind() + ":" + e.bonus().amount() + "|"
                            + e.getClass().getClassLoader().getName();
                }
            }
            """;

    /** Empfänger-Record mit anderer Komponentenreihenfolge: Zuordnung erfolgt über Komponentennamen. */
    private static final String RECEIVER_EVENT = """
            package plugin.questb;
            public record QuestCompletedEvent(int xp, String questId, Rank rank, java.util.List<String> items,
                                              Reward bonus) { }
            """;

    @TempDir
    Path work;

    @Test
    void pluginBReceivesQuestCompletedEventFromPluginADespiteSeparateClassLoaders() throws Exception {
        Path senderJar = PluginTestModules.compileModuleJar(work, "plugin.questa", Map.of(
                "module-info.java", "module plugin.questa { }",
                "plugin/questa/QuestSender.java", SENDER,
                "plugin/questa/QuestCompletedEvent.java", SENDER_EVENT,
                "plugin/questa/Rank.java", "package plugin.questa; public enum Rank { BRONZE, GOLD }",
                "plugin/questa/Reward.java", "package plugin.questa; public record Reward(String kind, long amount) { }"
        ), List.of(), true);
        Path receiverJar = PluginTestModules.compileModuleJar(work, "plugin.questb", Map.of(
                "module-info.java", "module plugin.questb { }",
                "plugin/questb/QuestReceiver.java", RECEIVER,
                "plugin/questb/QuestCompletedEvent.java", RECEIVER_EVENT,
                "plugin/questb/Rank.java", "package plugin.questb; public enum Rank { GOLD, SILVER, BRONZE }",
                "plugin/questb/Reward.java", "package plugin.questb; public record Reward(String kind, long amount) { }"
        ), List.of(), true);
        Path plugins = work.resolve("plugins");
        PluginTestModules.pluginDir(plugins, "a-sender", "plugin.questa", "plugin.questa.QuestSender", "",
                senderJar);
        PluginTestModules.pluginDir(plugins, "b-receiver", "plugin.questb", "plugin.questb.QuestReceiver", "",
                receiverJar);

        EngineLogger logger = new EngineLogger();
        PluginIpcEventBus bus = new PluginIpcEventBus(logger);
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(logger)) {
            loader.registerService(PluginEventBus.class, bus);
            loader.loadAll(plugins);
            PluginModuleLayerLoader.LoadedPlugin a = loader.get("a-sender");
            PluginModuleLayerLoader.LoadedPlugin b = loader.get("b-receiver");
            assertEquals(1, bus.listenerCount());
            assertEquals("none", b.plugin().invoke("status"));

            assertEquals("1", a.plugin().invoke("dragon-slain"));

            assertEquals("1|dragon-slain|250|[sword, potion]|GOLD|gems:3|" + b.classLoader().getName(),
                    b.plugin().invoke("status"));
            // Getrennte Lader, getrennte Klassen; keine Seite sieht die Klasse der anderen.
            assertNotSame(a.classLoader(), b.classLoader());
            Class<?> senderEvent = a.loadVisibleClass("plugin.questa.QuestCompletedEvent");
            Class<?> receiverEvent = b.loadVisibleClass("plugin.questb.QuestCompletedEvent");
            assertNotSame(senderEvent, receiverEvent);
            assertThrows(ClassNotFoundException.class, () -> b.loadVisibleClass("plugin.questa.QuestCompletedEvent"));
            assertThrows(ClassNotFoundException.class, () -> a.loadVisibleClass("plugin.questb.QuestCompletedEvent"));

            assertEquals("1", a.plugin().invoke("second"));
            assertTrue(b.plugin().invoke("status").startsWith("2|second|"));
        }
    }

    /** Host-seitiger Empfänger für Thema-Filter und Wertbaum-Prüfungen. */
    public static final class HostListener {
        private final List<QuestCompletedEvent> events = new ArrayList<>();

        /**
         * Empfängt Quest-Ereignisse.
         *
         * @param event Ereignis
         */
        @PluginEventListener
        public void on(QuestCompletedEvent event) {
            events.add(event);
        }
    }

    /**
     * Host-Record gleichen Namens.
     *
     * @param questId Quest
     * @param xp      Erfahrung
     */
    public record QuestCompletedEvent(String questId, int xp) {
    }

    /**
     * Anderes Thema.
     *
     * @param id Kennung
     */
    public record ItemDropped(String id) {
    }

    /**
     * Nicht serialisierbare Komponente.
     *
     * @param payload Nutzlast
     */
    public record Unserializable(Object payload) {
    }

    @Test
    void topicFilteringNeutralWireFormatAndUnsubscribe() {
        PluginIpcEventBus bus = new PluginIpcEventBus(new EngineLogger());
        HostListener listener = new HostListener();
        assertEquals(1, bus.subscribe(listener));
        assertEquals(0, bus.publish(new ItemDropped("x")));
        assertEquals(1, bus.publish(new QuestCompletedEvent("q", 7)));
        assertEquals(List.of(new QuestCompletedEvent("q", 7)), listener.events);
        Object wire = PluginIpcEventBus.encode(new QuestCompletedEvent("q", 7));
        assertEquals(Map.of("@type", "QuestCompletedEvent", "questId", "q", "xp", 7), wire);
        assertThrows(IllegalArgumentException.class,
                () -> bus.publish(new Unserializable(new StringBuilder("nope"))));
        assertEquals(1, bus.unsubscribe(listener));
        assertEquals(0, bus.publish(new QuestCompletedEvent("q", 8)));
    }
}
