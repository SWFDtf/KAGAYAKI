package de.swfdtf.tools;

import de.swfdtf.tools.TabularLocalizationBridge.Format;
import de.swfdtf.tools.TabularLocalizationBridge.ImportResult;
import de.swfdtf.tools.TabularLocalizationBridge.Issue;
import de.swfdtf.tools.TabularLocalizationBridge.LocRow;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link TabularLocalizationBridge} ({@code #2646}). */
class TabularLocalizationBridgeTest {

    private static final List<String> LANGS = List.of("de", "en");

    private static List<LocRow> reference() {
        return List.of(
                new LocRow("menu.start", "Hauptmenü", "Start", "erste Zeile\nzweite Zeile",
                        Map.of("de", "Starten", "en", "Start")),
                new LocRow("menu.quit", "Hauptmenü", "Beenden", "", Map.of("de", "Beenden", "en", "Quit")),
                new LocRow("dlg.001", "Dialog Anna", "Hallo!", "", Map.of("de", "Hallo!", "en", "Hi!")));
    }

    @Test
    void csvIsUtf8WithBomAndRoundTripsLosslessly() throws IOException {
        byte[] bytes = TabularLocalizationBridge.export(reference(), LANGS, Format.CSV);
        assertEquals(0xEF, bytes[0] & 0xFF);
        assertEquals(0xBB, bytes[1] & 0xFF);
        assertEquals(0xBF, bytes[2] & 0xFF);
        ImportResult result = TabularLocalizationBridge.importTable(bytes, Format.CSV, reference());
        assertTrue(result.issues().isEmpty(), result.issues().toString());
        assertEquals(reference(), result.rows());
        assertEquals(LANGS, result.languages());
    }

    @Test
    void tsvRoundTrips() throws IOException {
        byte[] bytes = TabularLocalizationBridge.export(reference(), LANGS, Format.TSV);
        ImportResult result = TabularLocalizationBridge.importTable(bytes, Format.TSV, reference());
        assertTrue(result.issues().isEmpty());
        assertEquals(reference(), result.rows());
    }

    @Test
    void changedReadOnlyColumnIsIgnoredAndReportedWithRowNumber() throws IOException {
        String text = "﻿id,context,original,comment,de,en\n"
                + "menu.start,Hauptmenü,Start,,Starten,Start\n"
                + "menu.quit,GEÄNDERT,Beenden,,Beenden,Quit\n";
        ImportResult result = TabularLocalizationBridge.importTable(
                text.getBytes(StandardCharsets.UTF_8), Format.CSV, reference());
        Issue issue = result.issues().get(0);
        assertEquals(TabularLocalizationBridge.CODE_READONLY_CHANGED, issue.code());
        assertEquals(3, issue.rowNumber(), "Zeile 3 (Kontext geändert)");
        assertEquals("Hauptmenü", result.rows().get(1).context(), "Referenzwert statt Dateiwert übernehmen");
    }

    @Test
    void formulaCellsAreIgnoredInProtectedAndTranslationColumns() throws IOException {
        String text = "id,context,original,comment,de,en\n"
                + "menu.start,Hauptmenü,=HYPERLINK(\"x\"),,=1+1,Start\n";
        ImportResult result = TabularLocalizationBridge.importTable(
                text.getBytes(StandardCharsets.UTF_8), Format.CSV, reference());
        assertTrue(result.issues().stream().anyMatch(i -> i.rowNumber() == 2
                && i.code().equals(TabularLocalizationBridge.CODE_READONLY_CHANGED)));
        assertTrue(result.issues().stream().anyMatch(i -> i.rowNumber() == 2
                && i.code().equals(TabularLocalizationBridge.CODE_FORMULA_IGNORED)));
        assertEquals("Starten", result.rows().get(0).translations().get("de"),
                "Formel in der Übersetzung verwirft den Wert nicht, der bisherige bleibt erhalten");
    }

    @Test
    void corruptRowIdIsReportedWithPhysicalLineNumberAcrossMultilineFields() {
        // Zeile 2 belegt zwei physische Zeilen (Kommentar mit Zeilenumbruch), die kaputte ID steht in Zeile 4
        String text = "id,context,original,comment,de,en\n"
                + "menu.start,Hauptmenü,Start,\"erste\nzweite\",Starten,Start\n"
                + "menu.quit,Hauptmenü,Beenden,,Beenden,Quit\n"
                + "bad id!,Hauptmenü,Beenden,,X,Y\n";
        ImportResult result;
        try {
            result = TabularLocalizationBridge.importTable(
                    text.getBytes(StandardCharsets.UTF_8), Format.CSV, reference());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        Issue corrupt = result.issues().stream()
                .filter(i -> i.code().equals(TabularLocalizationBridge.CODE_CORRUPT_ROW_ID))
                .findFirst().orElseThrow();
        assertEquals(5, corrupt.rowNumber(), "Datensatz beginnt in physischer Zeile 5");
        assertEquals(2, result.rows().size(), "menu.start und menu.quit werden übernommen");
    }

    @Test
    void xlsxRoundTripsAndProtectsReadOnlyColumnsInSheet() throws IOException {
        byte[] bytes = TabularLocalizationBridge.export(reference(), LANGS, Format.XLSX);
        ImportResult result = TabularLocalizationBridge.importTable(bytes, Format.XLSX, reference());
        assertTrue(result.issues().isEmpty(), result.issues().toString());
        assertEquals(reference(), result.rows());
        String sheet = zipEntry(bytes, "xl/worksheets/sheet1.xml");
        assertTrue(sheet.contains("<sheetProtection sheet=\"1\""), "Blattschutz muss aktiv sein");
        assertTrue(sheet.contains("r=\"E2\" t=\"inlineStr\" s=\"1\""), "Übersetzungsspalten sind entsperrt");
        assertTrue(sheet.contains("r=\"A2\" t=\"inlineStr\" s=\"0\""), "ID-Spalte bleibt gesperrt");
    }

    @Test
    void xlsxCorruptRowIdUsesExcelRowNumber() throws IOException {
        List<LocRow> rows = List.of(reference().get(0), new LocRow("!!kaputt", "x", "y", "", Map.of()));
        byte[] bytes = TabularLocalizationBridge.export(rows, LANGS, Format.XLSX);
        ImportResult result = TabularLocalizationBridge.importTable(bytes, Format.XLSX, reference());
        Issue issue = result.issues().get(0);
        assertEquals(TabularLocalizationBridge.CODE_CORRUPT_ROW_ID, issue.code());
        assertEquals(3, issue.rowNumber(), "Excel-Zeile 3 (Kopfzeile ist Zeile 1)");
    }

    @Test
    void xlsxRejectsZipSlipEntries() throws IOException {
        byte[] evil = zipOf(Map.of("../evil.xml", "<x/>"));
        assertThrows(IOException.class, () -> TabularLocalizationBridge.importTable(evil, Format.XLSX, reference()));
    }

    @Test
    void xlsxRejectsDoctypeXxe() throws IOException {
        String xxe = "<?xml version=\"1.0\"?><!DOCTYPE w [<!ENTITY e SYSTEM \"file:///etc/passwd\">]>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<sheetData><row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t>&e;</t></is></c></row></sheetData>"
                + "</worksheet>";
        byte[] bytes = zipOf(Map.of("xl/worksheets/sheet1.xml", xxe));
        assertThrows(IOException.class, () -> TabularLocalizationBridge.importTable(bytes, Format.XLSX, reference()));
    }

    @Test
    void rejectsWrongHeaderAndDuplicateReferenceIds() {
        assertThrows(IOException.class, () -> TabularLocalizationBridge.importTable(
                "name,x\n".getBytes(StandardCharsets.UTF_8), Format.CSV, reference()));
        List<LocRow> dup = List.of(reference().get(0), reference().get(0));
        assertThrows(IllegalArgumentException.class, () -> TabularLocalizationBridge.importTable(
                new byte[0], Format.CSV, dup));
    }

    private static String zipEntry(byte[] zip, String name) throws IOException {
        try (ZipInputStream in = new ZipInputStream(
                new ByteArrayInputStream(zip))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                if (entry.getName().equals(name)) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        throw new IOException("Eintrag fehlt: " + name);
    }

    private static byte[] zipOf(Map<String, String> files) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }
}
