package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Selbst aufgebauter LQA-Korpus (im Repository gab es keinen): handgeschriebene korrekte Zeilen mit schweren
 * Negativfällen, je in mehreren Rahmen, plus eingestreute Fehler.
 */
@Timeout(60)
class GlossaryVerifierTest {

    private static String tig(String term, String type, String value) {
        return "<tig><term>" + term + "</term>"
                + (type == null ? "" : "<termNote type=\"" + type + "\">" + value + "</termNote>") + "</tig>";
    }

    private static String noun(String id, String term, String gender, String plural, String forbidden) {
        StringBuilder sb = new StringBuilder("<termEntry id=\"" + id + "\"><descrip type=\"subjectField\">Märchen"
                + "</descrip><langSet xml:lang=\"de-DE\">");
        sb.append("<tig><term>").append(term).append("</term><termNote type=\"grammaticalGender\">")
                .append(gender).append("</termNote><termNote type=\"administrativeStatus\">")
                .append("preferredTerm-admn-sts</termNote></tig>");
        sb.append(tig(plural, "grammaticalNumber", "plural"));
        if (forbidden != null) {
            sb.append(tig(forbidden, "administrativeStatus", "deprecatedTerm-admn-sts"));
        }
        return sb.append("</langSet></termEntry>").toString();
    }

    @Test
    void foreignTranscriptionOfANameIsAProbableTypo() throws IOException {
        TbxGlossary glossary = TbxGlossary.parse(new ByteArrayInputStream(("<?xml version=\"1.0\"?><martif "
                + "type=\"TBX-Basic\" xml:lang=\"de\"><text><body>"
                + noun("k", "Kagayaki", "neuter", "Kagayaki", null) + "</body></text></martif>")
                .getBytes(StandardCharsets.UTF_8)));
        List<GlossaryVerifier.Finding> findings =
                new GlossaryVerifier(glossary, "de").verify("Willkommen bei Kagajaki.");
        assertEquals(GlossaryVerifier.Kind.SPELLING_VARIANT, findings.get(0).kind());
        assertEquals("Kagayaki", findings.get(0).suggestion());
    }

    private static TbxGlossary glossary() throws IOException {
        String xml = "<?xml version=\"1.0\"?><!DOCTYPE martif SYSTEM \"TBXcoreStructV02.dtd\">"
                + "<martif type=\"TBX-Basic\" xml:lang=\"de\"><text><body>"
                + noun("schwert", "Schwert", "neuter", "Schwerter", "Säbel")
                + noun("wald", "Wald", "masculine", "Wälder", "Forst")
                + noun("spiegel", "Zauberspiegel", "masculine", "Zauberspiegel", "Zaubergucker")
                + noun("koenigin", "Königin", "feminine", "Königinnen", "Herrscherin")
                + noun("apfel", "Apfel", "masculine", "Äpfel", null)
                + noun("held", "Held", "masculine", "Helden", "Recke")
                + noun("herz", "Herz", "neuter", "Herzen", null)
                + noun("name", "Name", "masculine", "Namen", null)
                + noun("jaeger", "Jäger", "masculine", "Jäger", "Waidmann")
                + noun("arm", "Arm", "masculine", "Arme", null)
                + noun("trank", "magischer Trank", "masculine", "magische Tränke", "Zaubertrunk")
                + noun("klinge", "Klinge", "feminine", "Klingen", null)
                + "</body></text></martif>";
        return TbxGlossary.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    private static final String CLEAN = """
            Das Schwert liegt im Gras.
            Die Schärfe des Schwertes ist legendär.
            Die Schneide des Schwerts glänzt.
            Er kämpft mit dem Schwerte seiner Ahnen.
            Zwei Schwerter kreuzen sich.
            Mit den Schwertern in der Hand stürmten sie los.
            Der Schwertkampf beginnt bei Sonnenaufgang.
            Das Gepäck ist viel zu schwer für dich.
            Die Schwere der Tat bedrückte ihn.
            Der Wald schweigt.
            Am Rand des Waldes steht eine Hütte.
            Die Tiefe des Walds erschreckte sie.
            Im Walde, da sind die Räuber.
            Die Wälder brennen.
            In den Wäldern lauern Wölfe.
            Walter und Waldemar warten am Tor.
            Der Waldweg ist schmal.
            Der Zauberspiegel antwortet nicht.
            Die Macht des Zauberspiegels verblasst.
            Sie fragte den Zauberspiegel.
            Vor den Zauberspiegeln blieb sie stehen.
            Zum Frühstück gab es Spiegelei.
            Die Königin lächelt.
            Der Königin Wunsch ist Befehl.
            Die beiden Königinnen stritten.
            Von den Königinnen hörte man nichts.
            Der König und das Königreich trauern.
            Der Apfel ist vergiftet.
            Der Duft des Apfels lockte sie.
            Die Äpfel sind rot.
            Aus den Äpfeln wird Saft gepresst.
            Eine Apfelsine ist kein Ersatz.
            Der Apfelbaum blüht.
            Der Held kehrt zurück.
            Die Tat des Helden wird besungen.
            Sie dankte dem Helden.
            Er ernannte ihn zum Helden.
            Die Helden sind müde.
            Die Heldin schwieg.
            Ein heldenhaftes Opfer.
            Mein Herz ist schwer.
            Der Schlag ihres Herzens stockte.
            Von ganzem Herzen danke.
            Zwei Herzen im Einklang.
            Der Herzog empfing uns herzlich.
            Sein Name ist Hans.
            Die Bedeutung des Namens blieb dunkel.
            Er nannte sie beim Namen.
            Viele Namen wurden vergessen.
            Die Namensliste ist lang.
            Nämlich genau deshalb.
            Der Jäger zielte.
            Das Messer des Jägers blitzte.
            Den Jägern entging nichts.
            Die Jägerin folgte der Spur.
            Sein Arm schmerzt.
            Die Kraft seines Armes schwand.
            Sie breitete die Arme aus.
            Mit den Armen ruderte er wild.
            Die Armee marschiert.
            Die Armut war groß.
            Er ist arm, aber glücklich.
            Ein magischer Trank half ihm.
            Die Wirkung des magischen Trankes hielt an.
            Er gab ihr einen magischen Trank.
            Mit magischem Tranke geheilt.
            Magische Tränke sind teuer.
            Von magischen Tränken rate ich ab.
            Ein starker Trank aus Kräutern.
            Die Klinge ist stumpf.
            Die Klingen klirrten.
            Die Klingel an der Tür läutet.
            Wir klingen heute fröhlich.
            Er trank das Wasser in einem Zug.
            Der Vogel singt, die Sonne lacht.
            Niemand weiß, wohin der Weg führt.
            Der Förster grüßte freundlich.
            Sie säbelte das Brot in Scheiben.
            Die Forstwirtschaft ist ein anderes Thema.
            Der Rechen lehnt an der Wand.
            """;

    private static final List<String> VIOLATIONS = List.of(
            "Er zog den Säbel.", "Die Säbel rasselten.", "Mit den Säbeln drohten sie.", "Der Griff des Säbels brach.",
            "Sie floh in den Forst.", "Die Tiere des Forstes schwiegen.", "Die Forste sind dunkel.",
            "Der Zaubergucker lügt.", "Die Stimme des Zauberguckers.", "Die Herrscherin befahl.",
            "Zwei Herrscherinnen stritten.", "Ein tapferer Recke.", "Die Recken ritten aus.",
            "Der Waidmann schwieg.", "Die Hunde der Waidmänner bellten.", "Ein Zaubertrunk half.",
            "Die Schärfe des Schwertens.", "Die Schwerte sind stumpf.", "Die Schwertes liegen dort.",
            "Die Walder brennen.", "Die Waldes sind still.", "Die Zauberspiegeln lügen.",
            "Die Königins lachten.", "Zwei Königine stritten.", "Die Apfels sind rot.", "Aus den Apfeln wird Saft.",
            "Die Helds sind müde.", "Er dankte den Heldern.", "Die Herze schlugen laut.",
            "Der Klang seines Namenes.", "Die Jägers zielten.", "Die Arms schmerzen.",
            "Mit den Ärmen ruderte er.", "Die Klinges klirrten.", "Magische Tranke sind teuer.",
            "Ein magisch Trank half.", "Die Königinen schwiegen.", "Die Äpfels fielen.",
            "Den Helder kenne ich.", "Die Klingens sind scharf.");

    @Test
    void readsTbxStructure() throws IOException {
        TbxGlossary glossary = glossary();
        assertEquals(12, glossary.entries().size());
        TbxGlossary.Entry entry = glossary.entries().getFirst();
        assertEquals("schwert", entry.id());
        assertEquals("Märchen", entry.description());
        assertEquals(List.of(new TbxGlossary.Term("Schwert", "Schwerter", "neuter", null, false),
                new TbxGlossary.Term("Säbel", null, null, null, true)), entry.languages().getFirst().terms());
        assertThrows(IOException.class, () -> TbxGlossary.parse(
                new ByteArrayInputStream("<html/>".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void falsePositiveRateBelowOnePercentAndAllViolationsFound() throws IOException {
        GlossaryVerifier verifier = new GlossaryVerifier(glossary(), "de-DE");
        List<String> clean = new ArrayList<>();
        List<String> carriers = List.of("%s", "Anna: %s", "%s – sagte er leise.", "(%s)", "»%s«", "Hm. %s",
                "%s Wirklich?", "Kapitel 3: %s", "[b]%s[/b]", "… %s", "Erzähler: %s", "%s!", "Und dann? %s",
                "\"%s\"");
        for (String line : CLEAN.strip().split("\n")) {
            carriers.forEach(carrier -> clean.add(String.format(carrier, line)));
        }
        assertTrue(clean.size() >= 1000, "Korpusgröße " + clean.size());
        List<String> falsePositives = clean.stream().filter(line -> !verifier.verify(line).isEmpty()).toList();
        double rate = (double) falsePositives.size() / clean.size();
        List<String> missed = VIOLATIONS.stream().filter(line -> verifier.verify(line).isEmpty()).toList();
        System.out.printf("GlossaryVerifier: %d saubere Zeilen, FP-Rate %.3f %%, %d/%d Fehler erkannt%n",
                clean.size(), rate * 100, VIOLATIONS.size() - missed.size(), VIOLATIONS.size());
        assertTrue(rate < 0.01, () -> "False Positives: " + falsePositives + " / nicht erkannt: " + missed);
        assertEquals(List.of(), missed, "nicht erkannte Fehler");
    }

    @Test
    void reportsKindPositionAndSuggestionInGermanAndEnglish() throws IOException {
        GlossaryVerifier verifier = new GlossaryVerifier(glossary(), "de");
        assertEquals(List.of(new GlossaryVerifier.Finding(GlossaryVerifier.Kind.FORBIDDEN_SYNONYM, "Säbeln", 8,
                "schwert", "Schwert")), verifier.verify("Mit den Säbeln"));
        GlossaryVerifier.Finding wrong = verifier.verify("Aus den Apfeln").getFirst();
        assertEquals(GlossaryVerifier.Kind.WRONG_INFLECTION, wrong.kind());
        assertEquals("Apfel", wrong.suggestion());

        String xml = "<martif><text><body><termEntry id=\"wolf\"><langSet xml:lang=\"en\">"
                + "<tig><term>wolf</term></tig>" + tig("wolves", "grammaticalNumber", "plural")
                + tig("hound", "normativeAuthorization", "deprecatedTerm")
                + "</langSet></termEntry></body></text></martif>";
        GlossaryVerifier english = new GlossaryVerifier(
                TbxGlossary.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))), "en-US");
        assertEquals(List.of(), english.verify("The wolf's den, the wolves' howl and the wolfish grin."));
        assertEquals(GlossaryVerifier.Kind.WRONG_INFLECTION, english.verify("Three wolfs ran.").getFirst().kind());
        assertEquals(GlossaryVerifier.Kind.FORBIDDEN_SYNONYM, english.verify("The hounds ran.").getFirst().kind());
    }
}
