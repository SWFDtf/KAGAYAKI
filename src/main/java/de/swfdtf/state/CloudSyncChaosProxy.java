package de.swfdtf.state;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * Cloud endpoint that injects faults for resilience tests ({@code #2337}): latency spikes, 503 before or after
 * the request took effect, truncated bytes and a late second delivery of an older commit.
 */
public final class CloudSyncChaosProxy implements MerkleSyncClient.CloudEndpoint {

    private final MerkleSyncClient.CloudEndpoint target;
    private final Random random;
    private final double faultRate;
    private MerkleSyncClient.Manifest delayed;
    private long injectedLatencyMillis;

    /**
     * Wraps an endpoint.
     *
     * @param target    real endpoint
     * @param random    fault source
     * @param faultRate probability per call, 0 to 1
     */
    public CloudSyncChaosProxy(MerkleSyncClient.CloudEndpoint target, Random random, double faultRate) {
        this.target = target;
        this.random = random;
        this.faultRate = faultRate;
    }

    @Override
    public Optional<ContentHash> root(String saveName) {
        before();
        return target.root(saveName);
    }

    @Override
    public Set<ContentHash> missing(List<ContentHash> hashes) {
        before();
        return target.missing(hashes);
    }

    @Override
    public void putChunk(ContentHash hash, byte[] data) {
        before();
        target.putChunk(hash, fault() ? Arrays.copyOf(data, data.length / 2) : data);
        after();
    }

    @Override
    public void putDelta(ContentHash hash, ContentHash base, byte[] delta) {
        before();
        target.putDelta(hash, base, fault() ? Arrays.copyOf(delta, delta.length / 2) : delta);
        after();
    }

    @Override
    public void commit(MerkleSyncClient.Manifest manifest) {
        before();
        target.commit(manifest);
        if (delayed != null && fault()) {
            // Out of order: an older commit arrives again after the newer one.
            target.commit(delayed);
        }
        delayed = manifest;
        after();
    }

    /**
     * Sum of the simulated latency spikes; nothing actually sleeps.
     *
     * @return milliseconds
     */
    public long injectedLatencyMillis() {
        return injectedLatencyMillis;
    }

    private boolean fault() {
        return random.nextDouble() < faultRate;
    }

    private void before() {
        if (fault()) {
            injectedLatencyMillis += 1000 + random.nextInt(4000);
        }
        if (fault()) {
            throw new IllegalStateException("503 before the request");
        }
    }

    private void after() {
        if (fault()) {
            throw new IllegalStateException("503 after the request");
        }
    }
}
