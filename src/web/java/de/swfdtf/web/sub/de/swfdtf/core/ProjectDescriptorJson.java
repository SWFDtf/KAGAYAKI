package de.swfdtf.web.sub.de.swfdtf.core;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.ProjectDescriptor;

import java.util.function.Consumer;

/** Web-Ersatz für {@code de.swfdtf.core.ProjectDescriptorJson}: liest über Gsons Baummodell ohne Reflexion. */
public final class ProjectDescriptorJson {

    private ProjectDescriptorJson() {
    }

    /**
     * Liest die für die Wiedergabe relevanten Felder.
     *
     * @param gson ungenutzt
     * @param json Inhalt von {@code project.vjava.json}
     * @return Projektbeschreibung
     */
    public static ProjectDescriptor read(Gson gson, String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        ProjectDescriptor descriptor = new ProjectDescriptor();
        set(root, "title", descriptor::setTitle);
        set(root, "version", descriptor::setVersion);
        set(root, "author", descriptor::setAuthor);
        set(root, "renderMode", descriptor::setRenderMode);
        set(root, "entryLabel", descriptor::setEntryLabel);
        set(root, "defaultLanguage", descriptor::setDefaultLanguage);
        set(root, "dialogueMode", descriptor::setDialogueMode);
        set(root, "windowTitle", descriptor::setWindowTitle);
        set(root, "iconPath", descriptor::setIconPath);
        if (root.has("java") && root.getAsJsonObject("java").has("fullAccess")) {
            descriptor.setJavaFullAccess(root.getAsJsonObject("java").get("fullAccess").getAsBoolean());
        }
        if (root.has("logicalWidth")) {
            descriptor.setLogicalWidth(root.get("logicalWidth").getAsInt());
        }
        if (root.has("logicalHeight")) {
            descriptor.setLogicalHeight(root.get("logicalHeight").getAsInt());
        }
        return descriptor;
    }

    private static void set(JsonObject root, String key, Consumer<String> target) {
        if (root.has(key) && !root.get(key).isJsonNull()) {
            target.accept(root.get(key).getAsString());
        }
    }
}
