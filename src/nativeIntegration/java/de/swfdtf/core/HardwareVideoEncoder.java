package de.swfdtf.core;

import org.bytedeco.ffmpeg.avcodec.AVCodec;
import org.bytedeco.ffmpeg.avcodec.AVCodecContext;
import org.bytedeco.ffmpeg.avcodec.AVPacket;
import org.bytedeco.ffmpeg.avutil.AVBufferRef;
import org.bytedeco.ffmpeg.avutil.AVDictionary;
import org.bytedeco.ffmpeg.avutil.AVFrame;
import org.bytedeco.ffmpeg.avutil.AVHWFramesContext;
import org.bytedeco.javacpp.BytePointer;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.locks.LockSupport;

import static org.bytedeco.ffmpeg.global.avcodec.AV_CODEC_FLAG_LOW_DELAY;
import static org.bytedeco.ffmpeg.global.avcodec.AV_PKT_FLAG_KEY;
import static org.bytedeco.ffmpeg.global.avcodec.av_packet_alloc;
import static org.bytedeco.ffmpeg.global.avcodec.av_packet_free;
import static org.bytedeco.ffmpeg.global.avcodec.av_packet_unref;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_alloc_context3;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_find_encoder_by_name;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_free_context;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_open2;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_receive_packet;
import static org.bytedeco.ffmpeg.global.avcodec.avcodec_send_frame;
import static org.bytedeco.ffmpeg.global.avutil.AV_HWDEVICE_TYPE_VAAPI;
import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_ERROR;
import static org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_NV12;
import static org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_VAAPI;
import static org.bytedeco.ffmpeg.global.avutil.av_buffer_ref;
import static org.bytedeco.ffmpeg.global.avutil.av_buffer_unref;
import static org.bytedeco.ffmpeg.global.avutil.av_dict_free;
import static org.bytedeco.ffmpeg.global.avutil.av_dict_set;
import static org.bytedeco.ffmpeg.global.avutil.av_frame_alloc;
import static org.bytedeco.ffmpeg.global.avutil.av_frame_free;
import static org.bytedeco.ffmpeg.global.avutil.av_frame_get_buffer;
import static org.bytedeco.ffmpeg.global.avutil.av_frame_make_writable;
import static org.bytedeco.ffmpeg.global.avutil.av_hwdevice_ctx_create;
import static org.bytedeco.ffmpeg.global.avutil.av_hwframe_ctx_alloc;
import static org.bytedeco.ffmpeg.global.avutil.av_hwframe_ctx_init;
import static org.bytedeco.ffmpeg.global.avutil.av_hwframe_get_buffer;
import static org.bytedeco.ffmpeg.global.avutil.av_hwframe_transfer_data;
import static org.bytedeco.ffmpeg.global.avutil.av_log_set_level;
import static org.bytedeco.ffmpeg.global.avutil.av_make_q;
import static org.bytedeco.ffmpeg.global.avutil.av_strerror;

/**
 * Hardware-Videokodierung für Streaming ({@code #6049}) über FFmpeg (JavaCPP-Bindings, LGPL-Build).
 *
 * <p>Backends: {@link Backend#VIDEOTOOLBOX} (macOS/Apple Silicon), {@link Backend#NVENC} (NVIDIA) und
 * {@link Backend#VAAPI} (Linux, Intel/AMD); Codec konfigurierbar ({@link Codec#H264}, {@link Codec#HEVC}).
 * Eingabe sind NV12-Frames; die Kodierung ist auf niedrige Latenz eingestellt (keine B-Frames, Low-Delay-Flag,
 * Echtzeit-/Latenz-Presets des jeweiligen Backends). Software-Fallbacks sind abgeschaltet
 * ({@code allow_sw=0} bei VideoToolbox), damit ein Lauf tatsächlich die Hardware belegt.
 * {@link #encode(byte[])} schickt einen Frame ab und wartet auf das zugehörige Paket; die gemessene Dauer enthält
 * Kopie, Kodierung und Abholung.</p>
 *
 * <p>Liegt ausschließlich im Source-Set {@code nativeIntegration} (nicht im Runtime-JAR). Nicht threadsicher.</p>
 */
public final class HardwareVideoEncoder implements AutoCloseable {

    private static final int EAGAIN = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("mac") ? 35 : 11;
    private static final long PACKET_TIMEOUT_NANOS = 1_000_000_000L;

    /** Hardware-Backend. */
    public enum Backend {
        /** Apple VideoToolbox. */
        VIDEOTOOLBOX("videotoolbox"),
        /** NVIDIA NVENC. */
        NVENC("nvenc"),
        /** Linux VA-API. */
        VAAPI("vaapi");

        private final String suffix;

        Backend(String suffix) {
            this.suffix = suffix;
        }
    }

    /** Ausgabe-Codec. */
    public enum Codec {
        /** H.264/AVC. */
        H264("h264"),
        /** H.265/HEVC. */
        HEVC("hevc");

        private final String prefix;

        Codec(String prefix) {
            this.prefix = prefix;
        }
    }

    /**
     * Encoder-Konfiguration.
     *
     * @param backend   Hardware-Backend
     * @param codec     Codec
     * @param width     Breite in Pixeln (gerade)
     * @param height    Höhe in Pixeln (gerade)
     * @param fps       Bildrate
     * @param bitrate   Ziel-Bitrate in Bit/s
     * @param gopFrames Keyframe-Abstand in Frames
     */
    public record Config(Backend backend, Codec codec, int width, int height, int fps, long bitrate, int gopFrames) {

        /**
         * Validiert die Konfiguration.
         *
         * @param backend   Hardware-Backend
         * @param codec     Codec
         * @param width     Breite
         * @param height    Höhe
         * @param fps       Bildrate
         * @param bitrate   Bitrate
         * @param gopFrames Keyframe-Abstand
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Config {
            Objects.requireNonNull(backend, "backend");
            Objects.requireNonNull(codec, "codec");
            if (width <= 0 || height <= 0 || (width & 1) != 0 || (height & 1) != 0 || fps <= 0 || bitrate <= 0
                    || gopFrames <= 0) {
                throw new IllegalArgumentException("Ungültige Encoder-Konfiguration");
            }
        }

        /**
         * FFmpeg-Encodername, z. B. {@code h264_videotoolbox}.
         *
         * @return Encodername
         */
        public String encoderName() {
            return codec.prefix + "_" + backend.suffix;
        }
    }

    /**
     * Ein kodiertes Paket.
     *
     * @param data         Bitstrom (Annex B, Parametersätze inline vor Keyframes)
     * @param keyframe     ob es sich um einen Keyframe handelt
     * @param pts          Präsentationszeitstempel (Frame-Index)
     * @param encodeNanos  Dauer von Abgabe des Frames bis zum fertigen Paket
     */
    public record EncodedPacket(byte[] data, boolean keyframe, long pts, long encodeNanos) {
    }

    private final Config config;
    private final AVCodecContext context;
    private final AVFrame frame;
    private final AVFrame hwFrame;
    private final AVPacket packet;
    private final AVBufferRef hwDevice;
    private long nextPts;

    private HardwareVideoEncoder(Config config, AVCodecContext context, AVFrame frame, AVFrame hwFrame,
                                 AVBufferRef hwDevice) {
        this.config = config;
        this.context = context;
        this.frame = frame;
        this.hwFrame = hwFrame;
        this.hwDevice = hwDevice;
        this.packet = av_packet_alloc();
    }

    /**
     * Prüft, ob der FFmpeg-Build den Hardware-Encoder enthält und er sich auf dieser Maschine öffnen lässt.
     *
     * @param backend Backend
     * @param codec   Codec
     * @return {@code true}, wenn nutzbar
     */
    public static boolean isAvailable(Backend backend, Codec codec) {
        try (HardwareVideoEncoder ignored = open(new Config(backend, codec, 1280, 720, 30, 4_000_000, 30))) {
            return true;
        } catch (UnsupportedOperationException | IllegalStateException e) {
            return false;
        }
    }

    /**
     * Öffnet einen Hardware-Encoder.
     *
     * @param config Konfiguration
     * @return Encoder
     * @throws UnsupportedOperationException wenn der Encoder im FFmpeg-Build fehlt
     * @throws IllegalStateException         wenn das Öffnen (Gerät, Treiber) scheitert
     */
    public static HardwareVideoEncoder open(Config config) {
        av_log_set_level(AV_LOG_ERROR);
        AVCodec codec = avcodec_find_encoder_by_name(config.encoderName());
        if (codec == null || codec.isNull()) {
            throw new UnsupportedOperationException("Encoder fehlt im FFmpeg-Build: " + config.encoderName());
        }
        AVCodecContext ctx = avcodec_alloc_context3(codec);
        ctx.width(config.width());
        ctx.height(config.height());
        ctx.time_base(av_make_q(1, config.fps()));
        ctx.framerate(av_make_q(config.fps(), 1));
        ctx.bit_rate(config.bitrate());
        ctx.gop_size(config.gopFrames());
        ctx.max_b_frames(0);
        ctx.flags(ctx.flags() | AV_CODEC_FLAG_LOW_DELAY);
        AVBufferRef device = null;
        AVFrame hwFrame = null;
        AVDictionary options = new AVDictionary(null);
        switch (config.backend()) {
            case VIDEOTOOLBOX -> {
                ctx.pix_fmt(AV_PIX_FMT_NV12);
                av_dict_set(options, "realtime", "1", 0);
                av_dict_set(options, "allow_sw", "0", 0);
                av_dict_set(options, "prio_speed", "1", 0);
            }
            case NVENC -> {
                ctx.pix_fmt(AV_PIX_FMT_NV12);
                av_dict_set(options, "preset", "p1", 0);
                av_dict_set(options, "tune", "ull", 0);
                av_dict_set(options, "zerolatency", "1", 0);
                av_dict_set(options, "delay", "0", 0);
            }
            case VAAPI -> {
                device = new AVBufferRef(null);
                int rc = av_hwdevice_ctx_create(device, AV_HWDEVICE_TYPE_VAAPI, (String) null, null, 0);
                if (rc < 0) {
                    av_dict_free(options);
                    avcodec_free_context(ctx);
                    throw new IllegalStateException("VA-API-Gerät nicht verfügbar: " + error(rc));
                }
                AVBufferRef framesRef = av_hwframe_ctx_alloc(device);
                AVHWFramesContext frames = new AVHWFramesContext(framesRef.data());
                frames.format(AV_PIX_FMT_VAAPI);
                frames.sw_format(AV_PIX_FMT_NV12);
                frames.width(config.width());
                frames.height(config.height());
                frames.initial_pool_size(4);
                check(av_hwframe_ctx_init(framesRef), "av_hwframe_ctx_init");
                ctx.pix_fmt(AV_PIX_FMT_VAAPI);
                ctx.hw_frames_ctx(av_buffer_ref(framesRef));
                hwFrame = av_frame_alloc();
                check(av_hwframe_get_buffer(framesRef, hwFrame, 0), "av_hwframe_get_buffer");
                av_buffer_unref(framesRef);
                av_dict_set(options, "async_depth", "1", 0);
            }
            default -> throw new IllegalArgumentException(config.backend().name());
        }
        int rc = avcodec_open2(ctx, codec, options);
        av_dict_free(options);
        if (rc < 0) {
            avcodec_free_context(ctx);
            if (hwFrame != null) {
                av_frame_free(hwFrame);
            }
            if (device != null) {
                av_buffer_unref(device);
            }
            throw new IllegalStateException(config.encoderName() + " lässt sich nicht öffnen: " + error(rc));
        }
        AVFrame frame = av_frame_alloc();
        frame.format(AV_PIX_FMT_NV12);
        frame.width(config.width());
        frame.height(config.height());
        check(av_frame_get_buffer(frame, 0), "av_frame_get_buffer");
        return new HardwareVideoEncoder(config, ctx, frame, hwFrame, device);
    }

    /**
     * Konfiguration dieses Encoders.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    /**
     * Kodiert einen NV12-Frame ({@code width·height} Luma-Byte, danach {@code width·height/2} verschränkte
     * Chroma-Byte) und wartet auf das zugehörige Paket.
     *
     * @param nv12 Frame-Daten
     * @return kodiertes Paket mit gemessener Dauer
     * @throws IllegalArgumentException bei falscher Puffergröße
     * @throws IllegalStateException    bei Encoderfehlern oder Zeitüberschreitung
     */
    public EncodedPacket encode(byte[] nv12) {
        int w = config.width();
        int h = config.height();
        if (nv12.length != w * h * 3 / 2) {
            throw new IllegalArgumentException("NV12-Puffer hat " + nv12.length + " statt " + (w * h * 3 / 2));
        }
        long start = System.nanoTime();
        check(av_frame_make_writable(frame), "av_frame_make_writable");
        copyPlane(nv12, 0, frame.data(0), frame.linesize(0), w, h);
        copyPlane(nv12, w * h, frame.data(1), frame.linesize(1), w, h / 2);
        long pts = nextPts++;
        frame.pts(pts);
        AVFrame input = frame;
        if (hwFrame != null) {
            check(av_hwframe_transfer_data(hwFrame, frame, 0), "av_hwframe_transfer_data");
            hwFrame.pts(pts);
            input = hwFrame;
        }
        check(avcodec_send_frame(context, input), "avcodec_send_frame");
        while (true) {
            int rc = avcodec_receive_packet(context, packet);
            if (rc == 0) {
                byte[] data = new byte[packet.size()];
                packet.data().get(data);
                boolean key = (packet.flags() & AV_PKT_FLAG_KEY) != 0;
                long packetPts = packet.pts();
                av_packet_unref(packet);
                return new EncodedPacket(data, key, packetPts, System.nanoTime() - start);
            }
            if (rc != -EAGAIN) {
                throw new IllegalStateException("avcodec_receive_packet: " + error(rc));
            }
            if (System.nanoTime() - start > PACKET_TIMEOUT_NANOS) {
                throw new IllegalStateException("Kein Paket innerhalb von 1 s");
            }
            LockSupport.parkNanos(20_000);
        }
    }

    private static void copyPlane(byte[] src, int offset, BytePointer dst, int stride, int width, int rows) {
        if (stride == width) {
            dst.position(0).put(src, offset, width * rows);
            return;
        }
        for (int y = 0; y < rows; y++) {
            dst.position((long) y * stride).put(src, offset + y * width, width);
        }
        dst.position(0);
    }

    private static void check(int rc, String what) {
        if (rc < 0) {
            throw new IllegalStateException(what + ": " + error(rc));
        }
    }

    private static String error(int rc) {
        byte[] buf = new byte[256];
        av_strerror(rc, buf, buf.length);
        int len = 0;
        while (len < buf.length && buf[len] != 0) {
            len++;
        }
        return new String(buf, 0, len) + " (" + rc + ")";
    }

    /** Gibt alle nativen Ressourcen frei. */
    @Override
    public void close() {
        av_packet_free(packet);
        av_frame_free(frame);
        if (hwFrame != null) {
            av_frame_free(hwFrame);
        }
        avcodec_free_context(context);
        if (hwDevice != null) {
            av_buffer_unref(hwDevice);
        }
    }
}
