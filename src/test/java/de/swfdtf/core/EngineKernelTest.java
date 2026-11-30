package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kerntest des {@link EngineKernel} ({@code #6026}): 30 Subsysteme mit Konstruktor-Injektion starten und stoppen
 * in topologischer Reihenfolge; Zyklen werden beim Start erkannt.
 */
class EngineKernelTest {

    /** Gemeinsames Protokoll der Lebenszyklus-Aufrufe. */
    static final class Journal {
        final List<String> events = new ArrayList<>();
    }

    /** Subsystem, das Start und Stopp protokolliert. */
    interface Logged extends KernelSubsystem {
        Journal journal();

        @Override
        default void start() {
            journal().events.add("start:" + getClass().getSimpleName());
        }

        @Override
        default void stop() {
            journal().events.add("stop:" + getClass().getSimpleName());
        }
    }

    record S01(Journal journal) implements Logged {
    }

    record S02(Journal journal) implements Logged {
    }

    record S03(Journal journal, S01 s01) implements Logged {
    }

    record S04(Journal journal) implements Logged {
    }

    record S05(Journal journal, S03 s03, S04 s04) implements Logged {
    }

    record S06(Journal journal) implements Logged {
    }

    record S07(Journal journal, S01 s01) implements Logged {
    }

    record S08(Journal journal, S03 s03, S04 s04, S06 s06) implements Logged {
    }

    record S09(Journal journal, S05 s05) implements Logged {
    }

    record S10(Journal journal, S05 s05, S06 s06) implements Logged {
    }

    record S11(Journal journal, S05 s05, S08 s08) implements Logged {
    }

    record S12(Journal journal) implements Logged {
    }

    record S13(Journal journal, S10 s10) implements Logged {
    }

    record S14(Journal journal, S07 s07, S09 s09) implements Logged {
    }

    record S15(Journal journal, S06 s06, S07 s07) implements Logged {
    }

    record S16(Journal journal, S01 s01, S05 s05) implements Logged {
    }

    record S17(Journal journal, S01 s01) implements Logged {
    }

    record S18(Journal journal, S10 s10) implements Logged {
    }

    record S19(Journal journal, S01 s01, S03 s03, S04 s04) implements Logged {
    }

    record S20(Journal journal) implements Logged {
    }

    record S21(Journal journal, S11 s11, S12 s12) implements Logged {
    }

    record S22(Journal journal, S16 s16) implements Logged {
    }

    record S23(Journal journal, S21 s21) implements Logged {
    }

    record S24(Journal journal, S16 s16) implements Logged {
    }

    record S25(Journal journal, S10 s10, S15 s15, S20 s20) implements Logged {
    }

    record S26(Journal journal, S17 s17) implements Logged {
    }

    record S27(Journal journal, S04 s04, S22 s22) implements Logged {
    }

    record S28(Journal journal) implements Logged {
    }

    record S29(Journal journal, S06 s06, S20 s20) implements Logged {
    }

    record S30(Journal journal, S11 s11, S14 s14) implements Logged {
    }

    /** Deklarierte Abhängigkeiten der 30 Subsysteme (spiegelt die Konstruktorparameter). */
    static final Map<Class<?>, List<Class<?>>> DEPENDENCIES = Map.ofEntries(
                Map.entry(S01.class, List.<Class<?>>of()),
                Map.entry(S02.class, List.<Class<?>>of()),
                Map.entry(S03.class, List.<Class<?>>of(S01.class)),
                Map.entry(S04.class, List.<Class<?>>of()),
                Map.entry(S05.class, List.<Class<?>>of(S03.class, S04.class)),
                Map.entry(S06.class, List.<Class<?>>of()),
                Map.entry(S07.class, List.<Class<?>>of(S01.class)),
                Map.entry(S08.class, List.<Class<?>>of(S03.class, S04.class, S06.class)),
                Map.entry(S09.class, List.<Class<?>>of(S05.class)),
                Map.entry(S10.class, List.<Class<?>>of(S05.class, S06.class)),
                Map.entry(S11.class, List.<Class<?>>of(S05.class, S08.class)),
                Map.entry(S12.class, List.<Class<?>>of()),
                Map.entry(S13.class, List.<Class<?>>of(S10.class)),
                Map.entry(S14.class, List.<Class<?>>of(S07.class, S09.class)),
                Map.entry(S15.class, List.<Class<?>>of(S06.class, S07.class)),
                Map.entry(S16.class, List.<Class<?>>of(S01.class, S05.class)),
                Map.entry(S17.class, List.<Class<?>>of(S01.class)),
                Map.entry(S18.class, List.<Class<?>>of(S10.class)),
                Map.entry(S19.class, List.<Class<?>>of(S01.class, S03.class, S04.class)),
                Map.entry(S20.class, List.<Class<?>>of()),
                Map.entry(S21.class, List.<Class<?>>of(S11.class, S12.class)),
                Map.entry(S22.class, List.<Class<?>>of(S16.class)),
                Map.entry(S23.class, List.<Class<?>>of(S21.class)),
                Map.entry(S24.class, List.<Class<?>>of(S16.class)),
                Map.entry(S25.class, List.<Class<?>>of(S10.class, S15.class, S20.class)),
                Map.entry(S26.class, List.<Class<?>>of(S17.class)),
                Map.entry(S27.class, List.<Class<?>>of(S04.class, S22.class)),
                Map.entry(S28.class, List.<Class<?>>of()),
                Map.entry(S29.class, List.<Class<?>>of(S06.class, S20.class)),
                Map.entry(S30.class, List.<Class<?>>of(S11.class, S14.class)));

    /** Registrierungsreihenfolge (bewusst gemischt). */
    static final List<Class<?>> REGISTRATION = List.of(
                S29.class,
                S28.class,
                S09.class,
                S16.class,
                S11.class,
                S25.class,
                S19.class,
                S13.class,
                S06.class,
                S01.class,
                S07.class,
                S04.class,
                S03.class,
                S14.class,
                S05.class,
                S08.class,
                S26.class,
                S18.class,
                S15.class,
                S30.class,
                S24.class,
                S22.class,
                S23.class,
                S17.class,
                S20.class,
                S10.class,
                S12.class,
                S02.class,
                S21.class,
                S27.class);

    @Test
    void startsAndStopsThirtySubsystemsInTopologicalOrder() {
        Journal journal = new Journal();
        EngineKernel kernel = new EngineKernel().provide(Journal.class, journal);
        for (Class<?> type : REGISTRATION) {
            kernel.register(type);
        }
        kernel.start();

        assertEquals(EngineKernel.State.RUNNING, kernel.state());
        List<Class<?>> order = kernel.startOrder();
        assertEquals(30, order.size());
        for (Map.Entry<Class<?>, List<Class<?>>> entry : DEPENDENCIES.entrySet()) {
            for (Class<?> dep : entry.getValue()) {
                assertTrue(order.indexOf(dep) < order.indexOf(entry.getKey()),
                        dep.getSimpleName() + " muss vor " + entry.getKey().getSimpleName() + " starten");
            }
        }
        List<String> starts = journal.events.stream().filter(e -> e.startsWith("start:")).toList();
        assertEquals(order.stream().map(c -> "start:" + c.getSimpleName()).toList(), starts);
        assertSame(kernel.get(S01.class), kernel.get(S03.class).s01());
        assertSame(journal, kernel.get(S30.class).journal());

        journal.events.clear();
        kernel.stop();
        assertEquals(EngineKernel.State.STOPPED, kernel.state());
        List<String> expectedStops = new ArrayList<>();
        for (int i = order.size() - 1; i >= 0; i--) {
            expectedStops.add("stop:" + order.get(i).getSimpleName());
        }
        assertEquals(expectedStops, journal.events);
    }

    record CycleA(CycleC c) implements KernelSubsystem {
    }

    record CycleB(CycleA a) implements KernelSubsystem {
    }

    record CycleC(CycleB b) implements KernelSubsystem {
    }

    /** Schnittstelle als Injektionsschlüssel. */
    interface Clock {
        long now();
    }

    record FixedClock(Journal journal) implements Clock, Logged {
        @Override
        public long now() {
            return 42L;
        }
    }

    record UsesClock(Journal journal, Clock clock) implements Logged {
    }

    record Failing(Journal journal, S01 s01) implements Logged {
        @Override
        public void start() {
            throw new IllegalStateException("Absicht");
        }
    }

    @Test
    void cycleIsDetectedAtStartBeforeAnythingIsCreated() {
        Journal journal = new Journal();
        EngineKernel kernel = new EngineKernel().provide(Journal.class, journal)
                .register(S01.class).register(CycleA.class).register(CycleB.class).register(CycleC.class);
        KernelCycleException e = assertThrows(KernelCycleException.class, kernel::start);
        assertEquals(4, e.cycle().size());
        assertEquals(e.cycle().get(0), e.cycle().get(3));
        assertTrue(e.cycle().containsAll(List.of(CycleA.class.getName(), CycleB.class.getName(),
                CycleC.class.getName())), e.cycle().toString());
        assertTrue(e.getMessage().contains("→"), e.getMessage());
        assertTrue(journal.events.isEmpty());
        assertTrue(kernel.startOrder().isEmpty());
        assertThrows(IllegalStateException.class, () -> kernel.get(S01.class));
    }

    @Test
    void explicitDependencyCanCloseACycle() {
        EngineKernel kernel = new EngineKernel().provide(Journal.class, new Journal())
                .register(S01.class).register(S03.class).dependsOn(S01.class, S03.class);
        assertThrows(KernelCycleException.class, kernel::start);
    }

    @Test
    void interfaceKeysAreInjectedAndMissingDependenciesReported() {
        Journal journal = new Journal();
        EngineKernel kernel = new EngineKernel().provide(Journal.class, journal)
                .register(UsesClock.class).register(Clock.class, FixedClock.class);
        kernel.start();
        assertEquals(List.of(Clock.class, UsesClock.class), kernel.startOrder());
        assertEquals(42L, kernel.get(UsesClock.class).clock().now());
        kernel.close();
        assertEquals(List.of("start:FixedClock", "start:UsesClock", "stop:UsesClock", "stop:FixedClock"),
                journal.events);

        EngineKernel missing = new EngineKernel().provide(Journal.class, journal).register(UsesClock.class);
        IllegalStateException e = assertThrows(IllegalStateException.class, missing::start);
        assertTrue(e.getMessage().contains("Fehlende Abhängigkeit"), e.getMessage());
    }

    @Test
    void failedStartStopsAlreadyStartedSubsystemsInReverseOrder() {
        Journal journal = new Journal();
        EngineKernel kernel = new EngineKernel().provide(Journal.class, journal)
                .register(S01.class).register(S03.class).register(Failing.class).dependsOn(Failing.class, S03.class);
        assertThrows(IllegalStateException.class, kernel::start);
        assertEquals(List.of("start:S01", "start:S03", "stop:S03", "stop:S01"), journal.events);
        assertEquals(EngineKernel.State.STOPPED, kernel.state());
    }

    @Test
    void orderIsDeterministicAcrossRuns() {
        List<List<Class<?>>> orders = new ArrayList<>();
        for (int run = 0; run < 3; run++) {
            EngineKernel kernel = new EngineKernel().provide(Journal.class, new Journal());
            REGISTRATION.forEach(kernel::register);
            kernel.start();
            orders.add(kernel.startOrder());
            kernel.stop();
        }
        assertEquals(orders.get(0), orders.get(1));
        assertEquals(orders.get(0), orders.get(2));
    }
}
