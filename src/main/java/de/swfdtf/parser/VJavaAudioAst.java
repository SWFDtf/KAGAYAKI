package de.swfdtf.parser;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * AST der {@code .vjava}-Adaptive-Music- und DSP-Graph-DSL ({@code #2025}).
 *
 * <p>Erstklassige Deklarationen: {@code music_graph} (mit {@code state}, {@code transition},
 * {@code stinger}), {@code dsp_bus} (mit verschachtelten {@code dsp_node}), freistehende
 * {@code dsp_node} und {@code audio_zone}. Jeder Knoten trägt einen exakten {@link SourceSpan}.
 * {@link #print(List)} erzeugt eine kanonische, wieder einlesbare Quelltextform (Round-Trip).</p>
 */
public final class VJavaAudioAst {

    private static final String INDENT = "    ";

    private VJavaAudioAst() {
    }

    /**
     * Exakter Quelltextbereich (1-basierte Zeilen und Spalten; Spalten zählen Tabs als 4 Spalten
     * wie {@link VJavaLexer}; {@code endColumn} ist exklusiv).
     *
     * @param sourceFile  Quelldatei
     * @param startLine   erste Zeile
     * @param startColumn erste Spalte
     * @param endLine     letzte Zeile
     * @param endColumn   Spalte hinter dem letzten Zeichen
     */
    public record SourceSpan(String sourceFile, int startLine, int startColumn, int endLine, int endColumn) {
    }

    /**
     * Eigenschaftszeile {@code key value…} innerhalb einer Deklaration.
     *
     * @param key    Schlüssel
     * @param values Rohwerte (Strings inklusive Anführungszeichen)
     * @param span   Quelltextbereich der Zeile
     */
    public record Property(String key, List<String> values, SourceSpan span) {
        /** Kopiert die Werte defensiv. */
        public Property {
            Objects.requireNonNull(key, "key must not be null");
            values = List.copyOf(values);
        }

        /**
         * Wert ohne Anführungszeichen.
         *
         * @param index Wertindex
         * @return Wert (Strings unquoted und unescaped)
         */
        public String value(int index) {
            return unquote(values.get(index));
        }

        /**
         * Wert als Zahl.
         *
         * @param index Wertindex
         * @return numerischer Wert
         * @throws NumberFormatException wenn der Wert keine Zahl ist
         */
        public double number(int index) {
            return Double.parseDouble(values.get(index));
        }
    }

    /**
     * Gemeinsame Schnittstelle aller Top-Level-Audio-Deklarationen.
     */
    public sealed interface AudioDeclaration permits MusicGraphDecl, DspBusDecl, DspNodeDecl, AudioZoneDecl,
            PolyphonyGroupDecl,
            AudioMaterialDecl,
            AudioPortalDecl,
            SnapshotDecl {
        /**
         * Name der Deklaration.
         *
         * @return Name
         */
        String name();

        /**
         * Quelltextbereich inklusive Block.
         *
         * @return Span
         */
        SourceSpan span();
    }

    /**
     * Adaptiver Musik-Zustandsgraph.
     *
     * @param name        Graphname
     * @param properties  Graph-Eigenschaften (z. B. {@code tempo}, {@code meter}, {@code initial})
     * @param states      Musikzustände
     * @param transitions Übergänge
     * @param stingers    Stinger
     * @param span        Quelltextbereich
     */
    public record MusicGraphDecl(String name, List<Property> properties, List<MusicStateDecl> states,
            List<TransitionDecl> transitions, List<StingerDecl> stingers, SourceSpan span)
            implements AudioDeclaration {
        /** Kopiert die Listen defensiv. */
        public MusicGraphDecl {
            properties = List.copyOf(properties);
            states = List.copyOf(states);
            transitions = List.copyOf(transitions);
            stingers = List.copyOf(stingers);
        }
    }

    /**
     * Musikzustand ({@code state}) mit Stems und Eigenschaften.
     *
     * @param name       Zustandsname
     * @param properties Eigenschaften (z. B. {@code stem}, {@code loop})
     * @param span       Quelltextbereich
     */
    public record MusicStateDecl(String name, List<Property> properties, SourceSpan span) {
        /** Kopiert die Liste defensiv. */
        public MusicStateDecl {
            properties = List.copyOf(properties);
        }
    }

    /**
     * Zustandsübergang {@code transition from -> to [on trigger]}.
     *
     * @param from       Quellzustand ({@code *} = beliebig)
     * @param to         Zielzustand
     * @param trigger    Auslöser (roh, z. B. {@code "enemy_spotted"}) oder {@code null}
     * @param properties Eigenschaften (z. B. {@code quantize}, {@code fade}, {@code stinger})
     * @param span       Quelltextbereich
     */
    public record TransitionDecl(String from, String to, String trigger, List<Property> properties,
            SourceSpan span) {
        /** Kopiert die Liste defensiv. */
        public TransitionDecl {
            properties = List.copyOf(properties);
        }
    }

    /**
     * Stinger (kurzes musikalisches Akzent-Sample).
     *
     * @param name       Stinger-Name
     * @param asset      Asset-Pfad (roh, mit Anführungszeichen) oder {@code null}
     * @param properties Eigenschaften
     * @param span       Quelltextbereich
     */
    public record StingerDecl(String name, String asset, List<Property> properties, SourceSpan span) {
        /** Kopiert die Liste defensiv. */
        public StingerDecl {
            properties = List.copyOf(properties);
        }
    }

    /**
     * Mix-Zustand {@code audio_snapshot name} mit Zeilen {@code bus_parameter BUS gain DB} ({@code #2105}).
     *
     * @param name       Snapshot-Name
     * @param parameters Zeilen mit Schlüssel {@code bus_parameter} und Werten Bus, Parameter, Zahl
     * @param span       Quelltextbereich
     */
    public record SnapshotDecl(String name, List<Property> parameters, SourceSpan span) implements AudioDeclaration {
        /** Kopiert die Liste. */
        public SnapshotDecl {
            parameters = List.copyOf(parameters);
        }

        /**
         * Lautstärken je Bus.
         *
         * @return Bus → Pegel in dB, höchstens 0
         */
        public Map<String, Double> gainsDb() {
            Map<String, Double> gains = new LinkedHashMap<>();
            for (Property p : parameters) {
                gains.put(p.values().get(0), Double.parseDouble(p.values().get(2)));
            }
            return gains;
        }
    }

    /**
     * Mix-Bus {@code dsp_bus name [-> parent]} mit Eigenschaften und DSP-Kette.
     *
     * @param name       Busname
     * @param parent     Elternbus oder {@code null}
     * @param properties Eigenschaften (z. B. {@code gain}, {@code cutoff})
     * @param nodes      DSP-Kette in Routing-Reihenfolge
     * @param span       Quelltextbereich
     */
    public record DspBusDecl(String name, String parent, List<Property> properties, List<DspNodeDecl> nodes,
            SourceSpan span) implements AudioDeclaration {
        /** Kopiert die Listen defensiv. */
        public DspBusDecl {
            properties = List.copyOf(properties);
            nodes = List.copyOf(nodes);
        }
    }

    /**
     * DSP-Knoten {@code dsp_node kind name}.
     *
     * @param kind       Knotentyp (z. B. {@code lowpass}, {@code compressor}, {@code reverb})
     * @param name       Knotenname
     * @param properties Parameter
     * @param span       Quelltextbereich
     */
    public record DspNodeDecl(String kind, String name, List<Property> properties, SourceSpan span)
            implements AudioDeclaration {
        /** Kopiert die Liste defensiv. */
        public DspNodeDecl {
            properties = List.copyOf(properties);
        }
    }

    /**
     * Akustik-Material einer Fläche, {@code @audio_material FLAECHE MATERIAL} ({@code #2141}).
     *
     * @param name     Flächen- oder Raumname
     * @param material Materialname
     * @param span     Fundstelle
     */
    public record AudioMaterialDecl(String name, String material, SourceSpan span) implements AudioDeclaration {
    }

    /**
     * Akustisches Portal zwischen zwei Räumen, {@code @audio_portal VON NACH [BREITE]} ({@code #2141}).
     *
     * @param from  erster Raum
     * @param to    zweiter Raum
     * @param width Öffnungsbreite in Metern
     * @param span  Fundstelle
     */
    public record AudioPortalDecl(String from, String to, double width, SourceSpan span) implements AudioDeclaration {
        @Override
        public String name() {
            return from + "_" + to;
        }
    }

    /**
     * Stimmgrenze {@code polyphony_group name} ({@code #2155}).
     *
     * @param name           Gruppenname
     * @param maxVoices      höchstens gleichzeitige Stimmen
     * @param stealingPolicy {@code oldest}, {@code quietest} oder {@code furthest}
     * @param span           Quelltextbereich
     */
    public record PolyphonyGroupDecl(String name, int maxVoices, String stealingPolicy, SourceSpan span)
            implements AudioDeclaration {
    }

    /**
     * Räumliche Audiozone {@code audio_zone name}.
     *
     * @param name       Zonenname
     * @param properties Eigenschaften (z. B. {@code bounds}, {@code bus}, {@code snapshot})
     * @param span       Quelltextbereich
     */
    public record AudioZoneDecl(String name, List<Property> properties, SourceSpan span)
            implements AudioDeclaration {
        /** Kopiert die Liste defensiv. */
        public AudioZoneDecl {
            properties = List.copyOf(properties);
        }
    }

    /**
     * Entfernt Anführungszeichen und {@code \}-Escapes eines Rohwerts.
     *
     * @param raw Rohwert
     * @return Klartext
     */
    public static String unquote(String raw) {
        if (raw == null || raw.length() < 2 || raw.charAt(0) != '"' || raw.charAt(raw.length() - 1) != '"') {
            return raw;
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 1; i < raw.length() - 1; i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length() - 1) {
                sb.append(raw.charAt(++i));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Druckt Deklarationen in kanonischer Form (4 Leerzeichen Einrückung, eine Leerzeile dazwischen).
     *
     * @param declarations Deklarationen
     * @return Quelltext
     */
    public static String print(List<? extends AudioDeclaration> declarations) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < declarations.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            print(declarations.get(i), sb, 0);
        }
        return sb.toString();
    }

    private static void print(AudioDeclaration decl, StringBuilder sb, int depth) {
        switch (decl) {
            case MusicGraphDecl g -> {
                boolean block = !g.properties().isEmpty() || !g.states().isEmpty()
                        || !g.transitions().isEmpty() || !g.stingers().isEmpty();
                header(sb, depth, "music_graph " + g.name(), block);
                printProperties(g.properties(), sb, depth + 1);
                for (MusicStateDecl s : g.states()) {
                    header(sb, depth + 1, "state " + s.name(), !s.properties().isEmpty());
                    printProperties(s.properties(), sb, depth + 2);
                }
                for (StingerDecl s : g.stingers()) {
                    header(sb, depth + 1, "stinger " + s.name() + (s.asset() != null ? " " + s.asset() : ""),
                            !s.properties().isEmpty());
                    printProperties(s.properties(), sb, depth + 2);
                }
                for (TransitionDecl t : g.transitions()) {
                    header(sb, depth + 1, "transition " + t.from() + " -> " + t.to()
                            + (t.trigger() != null ? " on " + t.trigger() : ""), !t.properties().isEmpty());
                    printProperties(t.properties(), sb, depth + 2);
                }
            }
            case DspBusDecl b -> {
                header(sb, depth, "dsp_bus " + b.name() + (b.parent() != null ? " -> " + b.parent() : ""),
                        !b.properties().isEmpty() || !b.nodes().isEmpty());
                printProperties(b.properties(), sb, depth + 1);
                for (DspNodeDecl n : b.nodes()) {
                    print(n, sb, depth + 1);
                }
            }
            case DspNodeDecl n -> {
                header(sb, depth, "dsp_node " + n.kind() + " " + n.name(), !n.properties().isEmpty());
                printProperties(n.properties(), sb, depth + 1);
            }
            case AudioMaterialDecl m -> header(sb, depth, "@audio_material " + m.name() + " " + m.material(), false);
            case AudioPortalDecl a -> header(sb, depth,
                    "@audio_portal " + a.from() + " " + a.to() + " " + a.width(), false);
            case PolyphonyGroupDecl g -> {
                header(sb, depth, "polyphony_group " + g.name(), true);
                sb.append("    ".repeat(depth + 1)).append("max_voices ").append(g.maxVoices()).append('\n');
                sb.append("    ".repeat(depth + 1)).append("stealing_policy ").append(g.stealingPolicy())
                        .append('\n');
            }
            case AudioZoneDecl z -> {
                header(sb, depth, "audio_zone " + z.name(), !z.properties().isEmpty());
                printProperties(z.properties(), sb, depth + 1);
            }
            case SnapshotDecl s -> {
                header(sb, depth, "audio_snapshot " + s.name(), !s.parameters().isEmpty());
                printProperties(s.parameters(), sb, depth + 1);
            }
        }
    }

    private static void header(StringBuilder sb, int depth, String text, boolean block) {
        sb.append(INDENT.repeat(depth)).append(text).append(block ? ":" : "").append('\n');
    }

    private static void printProperties(List<Property> properties, StringBuilder sb, int depth) {
        for (Property p : properties) {
            sb.append(INDENT.repeat(depth)).append(p.key());
            for (String v : p.values()) {
                sb.append(' ').append(v);
            }
            sb.append('\n');
        }
    }
}
