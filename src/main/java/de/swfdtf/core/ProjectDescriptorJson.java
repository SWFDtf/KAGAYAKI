package de.swfdtf.core;

import com.google.gson.Gson;

/**
 * Reflexionsbasiertes Einlesen von {@code project.vjava.json} ({@code #5435}). Der Web-Build ersetzt diese Klasse,
 * da TeaVM Gsons Reflexion nicht unterstützt.
 */
final class ProjectDescriptorJson {

    private ProjectDescriptorJson() {
    }

    static ProjectDescriptor read(Gson gson, String json) {
        return gson.fromJson(json, ProjectDescriptor.class);
    }
}
