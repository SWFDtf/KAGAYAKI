package de.swfdtf.core;

import dev.onvoid.webrtc.CreateSessionDescriptionObserver;
import dev.onvoid.webrtc.PeerConnectionFactory;
import dev.onvoid.webrtc.PeerConnectionObserver;
import dev.onvoid.webrtc.RTCConfiguration;
import dev.onvoid.webrtc.RTCDataChannel;
import dev.onvoid.webrtc.RTCDataChannelBuffer;
import dev.onvoid.webrtc.RTCDataChannelInit;
import dev.onvoid.webrtc.RTCDataChannelObserver;
import dev.onvoid.webrtc.RTCIceCandidate;
import dev.onvoid.webrtc.RTCIceGatheringState;
import dev.onvoid.webrtc.RTCOfferOptions;
import dev.onvoid.webrtc.RTCPeerConnection;
import dev.onvoid.webrtc.RTCPeerConnectionState;
import dev.onvoid.webrtc.RTCRtpEncodingParameters;
import dev.onvoid.webrtc.RTCRtpSendParameters;
import dev.onvoid.webrtc.RTCRtpSender;
import dev.onvoid.webrtc.RTCSdpType;
import dev.onvoid.webrtc.RTCSessionDescription;
import dev.onvoid.webrtc.SetSessionDescriptionObserver;
import dev.onvoid.webrtc.media.audio.AudioTrack;
import dev.onvoid.webrtc.media.audio.CustomAudioSource;
import dev.onvoid.webrtc.media.audio.HeadlessAudioDeviceModule;
import dev.onvoid.webrtc.media.video.CustomVideoSource;
import dev.onvoid.webrtc.media.video.NativeI420Buffer;
import dev.onvoid.webrtc.media.video.VideoFrame;
import dev.onvoid.webrtc.media.video.VideoTrack;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;

/**
 * Cloud-Streaming-Host ({@code #6048}): rendert das Spiel headless (ohne Fenster, ohne Audiogerät) und überträgt
 * Bild und Ton per WebRTC an einen Browser-Client.
 *
 * <p>Bilder liefert ein {@link FrameRenderer} direkt in I420-Ebenen, Ton ein {@link AudioRenderer} in
 * 10-ms-Blöcken (48 kHz, mono, PCM16). Beide laufen auf einem eigenen Taktgeber-Thread und werden über
 * {@code webrtc-java} (libwebrtc) als Video- und Audiospur einer {@code RTCPeerConnection} gesendet; das
 * Audiogerät ist durch {@link HeadlessAudioDeviceModule} ersetzt. Die Signalisierung ist absichtlich minimal
 * (Offer/Answer ohne Trickle-ICE): {@link #createOffer()} liefert eine vollständige SDP inklusive aller
 * Kandidaten, {@link #acceptAnswer(String)} übernimmt die Antwort des Browsers.</p>
 *
 * <p>Liegt ausschließlich im Source-Set {@code nativeIntegration} (nicht im Runtime-JAR).</p>
 */
public final class CloudStreamHost implements AutoCloseable {

    /** Abtastrate des Tonkanals. */
    public static final int AUDIO_SAMPLE_RATE = 48_000;
    /** Samples je 10-ms-Block. */
    public static final int AUDIO_SAMPLES_PER_CHUNK = AUDIO_SAMPLE_RATE / 100;

    /** Rendert einen Frame headless in I420-Ebenen. */
    @FunctionalInterface
    public interface FrameRenderer {

        /**
         * Füllt die Ebenen des Frames {@code frameIndex}.
         *
         * @param frameIndex laufende Frame-Nummer ab 0
         * @param y          Luma-Ebene
         * @param strideY    Zeilenabstand Luma
         * @param u          Cb-Ebene (halbe Auflösung)
         * @param strideU    Zeilenabstand Cb
         * @param v          Cr-Ebene (halbe Auflösung)
         * @param strideV    Zeilenabstand Cr
         */
        void render(long frameIndex, ByteBuffer y, int strideY, ByteBuffer u, int strideU, ByteBuffer v, int strideV);
    }

    /** Rendert einen 10-ms-Tonblock. */
    @FunctionalInterface
    public interface AudioRenderer {

        /**
         * Füllt {@code pcm} mit {@link #AUDIO_SAMPLES_PER_CHUNK} Mono-Samples.
         *
         * @param chunkIndex laufende Blocknummer ab 0
         * @param pcm        Zielpuffer
         */
        void render(long chunkIndex, short[] pcm);
    }

    /**
     * Stream-Einstellungen.
     *
     * @param width      Bildbreite (gerade)
     * @param height     Bildhöhe (gerade)
     * @param fps        Bildrate
     * @param maxBitrate maximale Video-Bitrate in Bit/s
     */
    public record Settings(int width, int height, int fps, int maxBitrate) {

        /**
         * Validiert die Einstellungen.
         *
         * @param width      Bildbreite
         * @param height     Bildhöhe
         * @param fps        Bildrate
         * @param maxBitrate maximale Bitrate
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Settings {
            if (width <= 0 || height <= 0 || (width & 1) != 0 || (height & 1) != 0 || fps <= 0 || fps > 240
                    || maxBitrate <= 0) {
                throw new IllegalArgumentException("Ungültige Stream-Einstellungen");
            }
        }
    }

    private final Settings settings;
    private final FrameRenderer frameRenderer;
    private final AudioRenderer audioRenderer;
    private final PeerConnectionFactory factory;
    private final CustomVideoSource videoSource;
    private final CustomAudioSource audioSource;
    private final VideoTrack videoTrack;
    private final AudioTrack audioTrack;
    private final RTCPeerConnection peer;
    private final RTCRtpSender videoSender;
    private final RTCRtpSender audioSender;
    private final CompletableFuture<Void> gatheringComplete = new CompletableFuture<>();
    private final AtomicLong framesSent = new AtomicLong();
    private final AtomicLong audioChunksSent = new AtomicLong();
    private volatile RTCPeerConnectionState state = RTCPeerConnectionState.NEW;
    private volatile boolean running;
    private Thread clock;
    private final RTCDataChannel control;
    private volatile Consumer<StreamControlBackchannel.ControlEvent> controlListener = event -> { };

    /**
     * Erzeugt Peer-Verbindung, Quellen und Spuren.
     *
     * @param settings      Stream-Einstellungen
     * @param frameRenderer Bildquelle
     * @param audioRenderer Tonquelle
     */
    public CloudStreamHost(Settings settings, FrameRenderer frameRenderer, AudioRenderer audioRenderer) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.frameRenderer = Objects.requireNonNull(frameRenderer, "frameRenderer");
        this.audioRenderer = Objects.requireNonNull(audioRenderer, "audioRenderer");
        factory = new PeerConnectionFactory(new HeadlessAudioDeviceModule());
        videoSource = new CustomVideoSource();
        audioSource = new CustomAudioSource();
        videoTrack = factory.createVideoTrack("game-video", videoSource);
        audioTrack = factory.createAudioTrack("game-audio", audioSource);
        peer = factory.createPeerConnection(new RTCConfiguration(), new PeerConnectionObserver() {
            @Override
            public void onIceCandidate(RTCIceCandidate candidate) {
                // Kein Trickle-ICE: Kandidaten stehen nach Abschluss der Sammlung in der lokalen SDP.
            }

            @Override
            public void onIceGatheringChange(RTCIceGatheringState gatheringState) {
                if (gatheringState == RTCIceGatheringState.COMPLETE) {
                    gatheringComplete.complete(null);
                }
            }

            @Override
            public void onConnectionChange(RTCPeerConnectionState connectionState) {
                state = connectionState;
            }
        });
        videoSender = peer.addTrack(videoTrack, List.of("game"));
        audioSender = peer.addTrack(audioTrack, List.of("game"));
        control = createControlChannel();
    }

    // Eingabekanal des Browser-Clients (#6094): unzuverlässig, Ordnung und Wiederholung macht der Backchannel.
    private RTCDataChannel createControlChannel() {
        RTCDataChannelInit init = new RTCDataChannelInit();
        init.ordered = false;
        init.maxRetransmits = 0;
        RTCDataChannel channel = peer.createDataChannel("kag.ctl", init);
        var receiver = new StreamControlBackchannel.HostReceiver(ack -> {
            try {
                channel.send(new RTCDataChannelBuffer(ByteBuffer.wrap(ack), true));
            } catch (Exception e) {
                // Verlorene Bestätigungen holt die Wiederholung des Clients nach.
            }
        }, event -> controlListener.accept(event));
        channel.registerObserver(new RTCDataChannelObserver() {
            @Override
            public void onBufferedAmountChange(long previousAmount) {
                // Nicht benötigt.
            }

            @Override
            public void onStateChange() {
                // Nicht benötigt.
            }

            @Override
            public void onMessage(RTCDataChannelBuffer buffer) {
                byte[] datagram = new byte[buffer.data.remaining()];
                buffer.data.get(datagram);
                receiver.onDatagram(datagram);
            }
        });
        return channel;
    }

    /**
     * Setzt das Ziel der Bedienereignisse des Clients; der Aufruf erfolgt auf einem WebRTC-Thread.
     *
     * @param listener Empfänger der geordneten Ereignisse
     */
    public void onControl(Consumer<StreamControlBackchannel.ControlEvent> listener) {
        controlListener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Erzeugt das Angebot (SDP) und wartet, bis alle ICE-Kandidaten gesammelt sind.
     *
     * @return vollständige Offer-SDP
     * @throws IllegalStateException bei Fehlern oder Zeitüberschreitung (10 s)
     */
    public String createOffer() {
        CompletableFuture<RTCSessionDescription> offer = new CompletableFuture<>();
        peer.createOffer(new RTCOfferOptions(), new CreateSessionDescriptionObserver() {
            @Override
            public void onSuccess(RTCSessionDescription description) {
                offer.complete(description);
            }

            @Override
            public void onFailure(String error) {
                offer.completeExceptionally(new IllegalStateException("createOffer: " + error));
            }
        });
        RTCSessionDescription description = await(offer);
        CompletableFuture<Void> applied = new CompletableFuture<>();
        peer.setLocalDescription(description, observer(applied, "setLocalDescription"));
        await(applied);
        await(gatheringComplete);
        return peer.getLocalDescription().sdp;
    }

    /**
     * Übernimmt die Antwort-SDP des Browsers und begrenzt die Video-Bitrate.
     *
     * @param answerSdp Answer-SDP
     * @throws IllegalStateException bei Fehlern oder Zeitüberschreitung
     */
    public void acceptAnswer(String answerSdp) {
        CompletableFuture<Void> applied = new CompletableFuture<>();
        peer.setRemoteDescription(new RTCSessionDescription(RTCSdpType.ANSWER, answerSdp),
                observer(applied, "setRemoteDescription"));
        await(applied);
        RTCRtpSendParameters parameters = videoSender.getParameters();
        if (parameters.encodings != null) {
            for (RTCRtpEncodingParameters encoding : parameters.encodings) {
                encoding.maxBitrate = settings.maxBitrate();
                encoding.maxFramerate = (double) settings.fps();
            }
            videoSender.setParameters(parameters);
        }
    }

    /** Startet den Taktgeber, der Frames und Tonblöcke rendert und sendet. */
    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        clock = new Thread(this::runClock, "cloud-stream-clock");
        clock.setDaemon(true);
        clock.start();
    }

    private void runClock() {
        long framePeriod = 1_000_000_000L / settings.fps();
        long audioPeriod = 10_000_000L;
        long begin = System.nanoTime();
        long nextFrame = begin;
        long nextAudio = begin;
        short[] pcm = new short[AUDIO_SAMPLES_PER_CHUNK];
        byte[] pcmBytes = new byte[AUDIO_SAMPLES_PER_CHUNK * 2];
        while (running) {
            long now = System.nanoTime();
            if (now >= nextAudio) {
                long chunk = audioChunksSent.get();
                audioRenderer.render(chunk, pcm);
                for (int i = 0; i < pcm.length; i++) {
                    pcmBytes[2 * i] = (byte) pcm[i];
                    pcmBytes[2 * i + 1] = (byte) (pcm[i] >> 8);
                }
                audioSource.pushAudio(pcmBytes, 16, AUDIO_SAMPLE_RATE, 1, AUDIO_SAMPLES_PER_CHUNK);
                audioChunksSent.incrementAndGet();
                nextAudio += audioPeriod;
            }
            if (now >= nextFrame) {
                pushFrame(framesSent.get());
                framesSent.incrementAndGet();
                nextFrame += framePeriod;
                if (System.nanoTime() - nextFrame > framePeriod) {
                    nextFrame = System.nanoTime(); // Rückstand nicht nachholen
                }
            }
            long sleep = Math.min(nextFrame, nextAudio) - System.nanoTime();
            if (sleep > 0) {
                LockSupport.parkNanos(sleep);
            }
        }
    }

    private void pushFrame(long index) {
        NativeI420Buffer buffer = NativeI420Buffer.allocate(settings.width(), settings.height());
        frameRenderer.render(index, buffer.getDataY(), buffer.getStrideY(), buffer.getDataU(), buffer.getStrideU(),
                buffer.getDataV(), buffer.getStrideV());
        VideoFrame frame = new VideoFrame(buffer, System.nanoTime());
        videoSource.pushFrame(frame);
        frame.release();
    }

    /**
     * Stream-Einstellungen.
     *
     * @return Einstellungen
     */
    public Settings settings() {
        return settings;
    }

    /**
     * Anzahl gesendeter Frames.
     *
     * @return Frames
     */
    public long framesSent() {
        return framesSent.get();
    }

    /**
     * Anzahl gesendeter 10-ms-Tonblöcke.
     *
     * @return Tonblöcke
     */
    public long audioChunksSent() {
        return audioChunksSent.get();
    }

    /**
     * Aktueller Verbindungszustand der Peer-Verbindung.
     *
     * @return Zustand
     */
    public RTCPeerConnectionState connectionState() {
        return state;
    }

    private static SetSessionDescriptionObserver observer(CompletableFuture<Void> future, String what) {
        return new SetSessionDescriptionObserver() {
            @Override
            public void onSuccess() {
                future.complete(null);
            }

            @Override
            public void onFailure(String error) {
                future.completeExceptionally(new IllegalStateException(what + ": " + error));
            }
        };
    }

    private static <T> T await(CompletableFuture<T> future) {
        try {
            return future.get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (Exception e) {
            throw new IllegalStateException(e.getCause() != null ? e.getCause() : e);
        }
    }

    /** Stoppt den Taktgeber und gibt alle nativen Ressourcen frei. */
    @Override
    public synchronized void close() {
        running = false;
        if (clock != null) {
            try {
                clock.join(2_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        control.unregisterObserver();
        control.close();
        control.dispose();
        // Spuren erst von den Sendern lösen, sonst hält libwebrtc noch Referenzen auf die Tracks.
        peer.removeTrack(videoSender);
        peer.removeTrack(audioSender);
        peer.close();
        videoTrack.dispose();
        audioTrack.dispose();
        videoSource.dispose();
        audioSource.dispose();
        factory.dispose();
    }
}
