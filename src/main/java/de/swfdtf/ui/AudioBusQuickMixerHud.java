package de.swfdtf.ui;

import de.swfdtf.audio.AudioEngine;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.state.PreferencesState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Schnell-Mixer ({@code #1988}): je Bus ein Regler mit Solo und Stumm. Die Regler schreiben in die Einstellungen;
 * Solo und Stumm wirken nur auf die Mischung, die gespeicherten Pegel bleiben unverändert.
 */
public final class AudioBusQuickMixerHud extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "audio_quick_mixer";

    private record Bus(String label, String channel, Supplier<Float> volume, Consumer<Float> setVolume) {
    }

    private final AudioEngine audio;
    private final List<Bus> buses;
    private final List<Slider> faders = new ArrayList<>();
    private final List<TextButton> solos = new ArrayList<>();
    private final List<TextButton> mutes = new ArrayList<>();

    /**
     * Erzeugt den Mixer.
     *
     * @param audio Audio
     * @param prefs Einstellungen
     */
    public AudioBusQuickMixerHud(AudioEngine audio, PreferencesState prefs) {
        super(SCREEN_NAME, SceneLayer.Z_TOAST - 3, false);
        this.audio = Objects.requireNonNull(audio, "audio");
        Objects.requireNonNull(prefs, "prefs");
        this.buses = List.of(
                new Bus("Master", AudioEngine.BUS_MASTER, prefs::getMasterVolume, prefs::setMasterVolume),
                new Bus("Musik", AudioEngine.CHANNEL_MUSIC, prefs::getMusicVolume, prefs::setMusicVolume),
                new Bus("Sprache", AudioEngine.CHANNEL_VOICE, prefs::getVoiceVolume, prefs::setVoiceVolume),
                new Bus("SFX", AudioEngine.CHANNEL_SOUND, prefs::getSoundVolume, prefs::setSoundVolume),
                new Bus("UI", AudioEngine.CHANNEL_UI, prefs::getUiVolume, prefs::setUiVolume));
        VBox box = new VBox();
        box.setSpacing(8.0f);
        UiMediaSupport.styleElevatedCard(box);
        for (Bus bus : buses) {
            HBox row = new HBox();
            row.setSpacing(8.0f);
            TextWidget label = UiMediaSupport.createTitleText(bus.label(), 18.0f);
            label.setPreferredSize(90.0f, 32.0f);
            Slider fader = new Slider(bus.volume().get(), 0.0f, 1.0f, value -> {
                bus.setVolume().accept(value);
                audio.syncVolumesFromPreferences();
            });
            fader.setPreferredSize(180.0f, 32.0f);
            fader.setId("mixer-fader-" + bus.channel());
            TextButton solo = UiMediaSupport.createActionButton("S", 40.0f, 32.0f, () -> solo(bus.channel()));
            solo.setId("mixer-solo-" + bus.channel());
            TextButton mute = UiMediaSupport.createActionButton("M", 40.0f, 32.0f, () -> {
                audio.setBusMuted(bus.channel(), !audio.isBusMuted(bus.channel()));
                refresh();
            });
            mute.setId("mixer-mute-" + bus.channel());
            row.addChild(label);
            row.addChild(fader);
            row.addChild(solo);
            row.addChild(mute);
            box.addChild(row);
            faders.add(fader);
            solos.add(solo);
            mutes.add(mute);
        }
        Fixed root = new Fixed();
        root.addChildAt(box, 24.0f, 300.0f, 420.0f, 230.0f);
        setRoot(root);
        setVisible(false);
    }

    @Override
    public void onShow() {
        refresh();
    }

    /**
     * Schaltet das Solo eines Busses um.
     *
     * @param channel Kanalname
     */
    public void solo(String channel) {
        audio.setSoloBus(channel.equals(audio.getSoloBus()) ? null : channel);
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < buses.size(); i++) {
            Bus bus = buses.get(i);
            faders.get(i).setValue(bus.volume().get());
            solos.get(i).setSelected(bus.channel().equals(audio.getSoloBus()));
            mutes.get(i).setSelected(audio.isBusMuted(bus.channel()));
        }
    }
}
