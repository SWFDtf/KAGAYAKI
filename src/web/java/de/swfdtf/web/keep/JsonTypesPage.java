package de.swfdtf.web.keep;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.teavm.jso.ajax.XMLHttpRequest;
import org.teavm.jso.browser.Window;

/**
 * Testseite {@code #5469}: liest {@code samples.json} (Schema und je Typ ein Beispiel), deserialisiert jeden Typ und
 * legt das Ergebnis samt Fehlern in {@code body[data-result]} ab.
 */
public final class JsonTypesPage {

    private JsonTypesPage() {
    }

    /**
     * Startet die Prüfung.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        XMLHttpRequest request = new XMLHttpRequest();
        request.open("GET", "samples.json", false);
        request.send();
        JsonObject input = JsonParser.parseString(request.getResponseText()).getAsJsonObject();
        JsonBinder binder = new JsonBinder(input.getAsJsonObject("schema"));
        JsonObject output = new JsonObject();
        for (var sample : input.getAsJsonObject("samples").entrySet()) {
            JsonElement result;
            try {
                result = binder.write(binder.read(sample.getValue(), new JsonPrimitive(sample.getKey())));
            } catch (Throwable ex) {
                result = new JsonPrimitive("FEHLER " + ex.getClass().getName() + ": " + ex.getMessage());
            }
            output.add(sample.getKey(), result);
        }
        Window.current().getDocument().getBody().setAttribute("data-result", output.toString());
    }
}
