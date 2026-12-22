package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Geräteprofil-Bibliothek aus {@code device-profiles.json} ({@code #5486}), beim Laden gegen
 * {@code device-profiles.schema.json} geprüft.
 */
public final class DeviceProfileLibrary {

    private final List<TargetProfile> profiles;

    private DeviceProfileLibrary(List<TargetProfile> profiles) {
        this.profiles = List.copyOf(profiles);
    }

    /**
     * Lädt die mitgelieferten Profile.
     *
     * @return Bibliothek
     * @throws IllegalStateException wenn die Ressource fehlt oder das Schema verletzt
     */
    public static DeviceProfileLibrary builtin() {
        return parse(resource("device-profiles.json"));
    }

    /**
     * Liest eine Bibliothek aus einem JSON-Dokument.
     *
     * @param document Dokument mit {@code version} und {@code profiles}
     * @return Bibliothek
     * @throws IllegalStateException bei Schemaverletzung oder doppelten IDs
     */
    public static DeviceProfileLibrary parse(JsonElement document) {
        List<String> errors = JsonSchemaValidator.validate(document, schema());
        if (!errors.isEmpty()) {
            throw new IllegalStateException("Geräteprofile ungültig: " + errors);
        }
        List<TargetProfile> out = new ArrayList<>();
        Gson gson = new Gson();
        for (JsonElement entry : document.getAsJsonObject().getAsJsonArray("profiles")) {
            TargetProfile profile = gson.fromJson(entry, TargetProfile.class);
            if (out.stream().anyMatch(p -> p.id().equals(profile.id()))) {
                throw new IllegalStateException("Doppelte Profil-ID: " + profile.id());
            }
            out.add(profile);
        }
        return new DeviceProfileLibrary(out);
    }

    /**
     * Schema der Profildatei.
     *
     * @return Schema
     */
    public static JsonObject schema() {
        return resource("device-profiles.schema.json").getAsJsonObject();
    }

    /**
     * Alle Profile in Dateireihenfolge.
     *
     * @return Profile
     */
    public List<TargetProfile> profiles() {
        return profiles;
    }

    /**
     * Sucht ein Profil.
     *
     * @param id Profil-ID
     * @return Profil oder leer
     */
    public Optional<TargetProfile> find(String id) {
        return profiles.stream().filter(p -> p.id().equals(id)).findFirst();
    }

    private static JsonElement resource(String name) {
        try (InputStream in = DeviceProfileLibrary.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("Ressource fehlt: " + name);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Ressource nicht lesbar: " + name, ex);
        }
    }
}
