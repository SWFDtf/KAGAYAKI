package de.swfdtf.state;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;

/**
 * Random offline edit histories on up to five devices, synced in random order; every round has to converge and
 * keep the counter total ({@code #2361}). Command line: {@code [rounds] [seed]}.
 */
public final class CloudSyncConflictSimulatorCli {

    private static final class Replica {
        private final ObservedRemoveSet<String> items = new ObservedRemoveSet<>();
        private final PnCounterStateValue gold = new PnCounterStateValue();
        private final MultiValueRegister<String> slot = new MultiValueRegister<>();

        private void merge(Replica other) {
            items.merge(other.items);
            gold.merge(other.gold);
            slot.merge(other.slot);
        }

        /** Canonical form: independent of the order in which values arrived. */
        private String state() {
            List<String> values = new ArrayList<>(slot.values());
            Collections.sort(values);
            return new TreeSet<>(items.elements()) + "|" + gold.value() + "|" + values;
        }
    }

    private CloudSyncConflictSimulatorCli() {
    }

    /**
     * Runs one random history.
     *
     * @param seed seed
     * @return {@code true} if all devices ended bit-identical with the right total
     */
    public static boolean converges(long seed) {
        Random random = new Random(seed);
        List<Replica> devices = new ArrayList<>();
        for (int i = 2 + random.nextInt(4); i > 0; i--) {
            devices.add(new Replica());
        }
        long total = 0;
        for (int step = 0; step < 40; step++) {
            int d = random.nextInt(devices.size());
            Replica device = devices.get(d);
            switch (random.nextInt(5)) {
                case 0 -> device.items.add("item" + random.nextInt(8));
                case 1 -> device.items.remove("item" + random.nextInt(8));
                case 2 -> {
                    long delta = random.nextInt(21) - 10L;
                    total += delta;
                    device.gold.add("d" + d, delta);
                }
                case 3 -> device.slot.set("d" + d, "v" + step);
                default -> device.merge(devices.get(random.nextInt(devices.size())));
            }
        }
        // Full exchange: gather on one device, then hand the result to all, in random order.
        List<Replica> order = new ArrayList<>(devices);
        Collections.shuffle(order, random);
        Replica hub = order.get(0);
        order.forEach(hub::merge);
        order.forEach(device -> device.merge(hub));
        String expected = hub.state();
        long goal = total;
        return devices.stream().allMatch(device -> device.state().equals(expected) && device.gold.value() == goal);
    }

    /**
     * Command line without {@code System.exit}.
     *
     * @param args rounds and seed, both optional
     * @param out  report
     * @return 0 if every round converged, else 1
     */
    public static int run(String[] args, PrintStream out) {
        int rounds = args.length > 0 ? Integer.parseInt(args[0]) : 10_000;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 0;
        for (int i = 0; i < rounds; i++) {
            if (!converges(seed + i)) {
                out.println("diverged at seed " + (seed + i));
                return 1;
            }
        }
        out.println(rounds + " rounds converged");
        return 0;
    }

    /**
     * Process entry.
     *
     * @param args see {@link #run}
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out));
    }
}
