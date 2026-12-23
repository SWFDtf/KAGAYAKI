package de.swfdtf.parser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Projektionale Ansicht eines {@code .vjava}-Skripts ({@code #5411}): Dialogzeilen als Formulare
 * ({@link Dialogue}), Anweisungen mit eingerücktem Rumpf als Blöcke ({@link Logic}) und alles Übrige als
 * unveränderter Text ({@link Text}). Jedes Zeichen der Quelle steckt in genau einem Block; ohne Bearbeitung liefert
 * {@link #toText()} die Quelle zeichengenau zurück. Dialoge werden am CST ({@link VJavaCstParser}) erkannt,
 * gespeichert wird nur, wenn {@link VJavaParser} das Ergebnis annimmt.
 */
public final class ProjectionalEditorModel {

    private final Logic root = new Logic("");

    private ProjectionalEditorModel() {
    }

    /** Ein Block der Ansicht. */
    public abstract static sealed class Block permits Dialogue, Logic, Text {

        private Block() {
        }

        abstract void write(StringBuilder out);
    }

    /** Unveränderter Quelltext (Leerzeile, Kommentar, Befehl, Java-Block). */
    public static final class Text extends Block {

        private final String raw;

        private Text(String raw) {
            this.raw = raw;
        }

        /**
         * Liefert den Quelltext.
         *
         * @return Text samt Zeilenende
         */
        public String raw() {
            return raw;
        }

        @Override
        void write(StringBuilder out) {
            out.append(raw);
        }
    }

    /** Dialogzeile als Formular mit den Feldern Sprecher und Text. */
    public static final class Dialogue extends Block {

        private final String indent;
        private final String suffix;
        private final char quote;
        private String speaker;
        private String separator;
        private String literal;

        private Dialogue(String indent, String speaker, String separator, char quote, String literal, String suffix) {
            this.indent = indent;
            this.speaker = speaker;
            this.separator = separator;
            this.quote = quote;
            this.literal = literal;
            this.suffix = suffix;
        }

        /**
         * Liefert den Sprecher.
         *
         * @return Sprecherkürzel, leer für Erzählzeilen
         */
        public String speaker() {
            return speaker;
        }

        /**
         * Liefert den Dialogtext ohne Anführungszeichen und Escapes.
         *
         * @return Text
         */
        public String text() {
            return literal.replace("\\" + quote, String.valueOf(quote)).replace("\\\\", "\\");
        }

        /**
         * Setzt den Sprecher.
         *
         * @param newSpeaker Kürzel oder leer
         * @throws IllegalArgumentException wenn das Kürzel kein Bezeichner ist
         */
        public void setSpeaker(String newSpeaker) {
            if (!newSpeaker.isEmpty() && !newSpeaker.matches("[\\p{L}_][\\p{L}\\p{N}_]*")) {
                throw new IllegalArgumentException("Kein Sprecherkürzel: " + newSpeaker);
            }
            speaker = newSpeaker;
            separator = newSpeaker.isEmpty() ? "" : separator.isEmpty() ? " " : separator;
        }

        /**
         * Setzt den Dialogtext; Anführungszeichen und Backslashes werden maskiert.
         *
         * @param newText Text ohne Zeilenumbruch
         * @throws IllegalArgumentException bei Zeilenumbrüchen
         */
        public void setText(String newText) {
            if (newText.indexOf('\n') >= 0 || newText.indexOf('\r') >= 0) {
                throw new IllegalArgumentException("Dialogtext ist einzeilig");
            }
            literal = newText.replace("\\", "\\\\").replace(String.valueOf(quote), "\\" + quote);
        }

        @Override
        void write(StringBuilder out) {
            out.append(indent).append(speaker).append(separator).append(quote).append(literal).append(quote)
                    .append(suffix);
        }
    }

    /** Anweisung mit eingerücktem Rumpf (Label, Bedingung, Menü, Auswahl). */
    public static final class Logic extends Block {

        private String header;
        private final List<Block> children = new ArrayList<>();

        private Logic(String header) {
            this.header = header;
        }

        /**
         * Liefert die Kopfzeile ohne Einrückung und Zeilenende.
         *
         * @return Kopfzeile
         */
        public String header() {
            return header.strip();
        }

        /**
         * Ersetzt die Kopfzeile; Einrückung und Zeilenende bleiben.
         *
         * @param newHeader neue Anweisung ohne Zeilenumbruch
         * @throws IllegalArgumentException bei Zeilenumbrüchen
         */
        public void setHeader(String newHeader) {
            if (newHeader.indexOf('\n') >= 0) {
                throw new IllegalArgumentException("Kopfzeile ist einzeilig");
            }
            String body = header.strip();
            int start = header.indexOf(body);
            header = header.substring(0, start) + newHeader + header.substring(start + body.length());
        }

        /**
         * Liefert die Unterblöcke; die Liste darf umgeordnet werden.
         *
         * @return veränderbare Liste
         */
        public List<Block> children() {
            return children;
        }

        /**
         * Fügt eine Dialogzeile mit der Einrückung der vorhandenen Geschwister ein.
         *
         * @param index   Position in {@link #children()}
         * @param speaker Sprecherkürzel oder leer
         * @param text    Dialogtext
         * @return neue Dialogzeile
         */
        public Dialogue insertDialogue(int index, String speaker, String text) {
            String indent = null;
            for (Block child : children) {
                if (child instanceof Dialogue dialogue) {
                    indent = dialogue.indent;
                    break;
                }
            }
            if (indent == null) {
                indent = header.substring(0, indentLength(header)) + "    ";
            }
            Dialogue dialogue = new Dialogue(indent, "", "", '"', "", "\n");
            dialogue.setSpeaker(speaker);
            dialogue.setText(text);
            children.add(index, dialogue);
            return dialogue;
        }

        @Override
        void write(StringBuilder out) {
            out.append(header);
            children.forEach(child -> child.write(out));
        }
    }

    /**
     * Baut die projektionale Ansicht einer Quelle.
     *
     * @param source Skripttext, auch fehlerhaft
     * @return Ansicht
     */
    public static ProjectionalEditorModel of(String source) {
        Objects.requireNonNull(source, "source");
        List<int[]> dialogues = new ArrayList<>();
        List<int[]> multiLine = new ArrayList<>();
        SyntaxNode tree = VJavaCstParser.parse(source).root();
        for (SyntaxNode node : tree.descendants()) {
            boolean inLabel = node.ancestors().stream().anyMatch(a -> a.kind() == VJavaSyntaxKind.LABEL_DECL);
            if (node.kind() == VJavaSyntaxKind.SAY_STMT && inLabel) {
                for (SyntaxToken token : node.tokens()) {
                    if (token.kind() == VJavaSyntaxKind.STRING) {
                        int end = token.offset() + token.text().length();
                        dialogues.add(new int[] {node.offset(), token.offset(), end});
                        break;
                    }
                }
            }
        }
        for (SyntaxToken token : tree.tokens()) {
            int newline = token.text().indexOf('\n');
            if (newline >= 0 && newline < token.text().length() - 1) {
                multiLine.add(new int[] {token.offset(), token.offset() + token.text().length()});
            }
        }
        ProjectionalEditorModel model = new ProjectionalEditorModel();
        model.build(source, dialogues, multiLine);
        return model;
    }

    private void build(String source, List<int[]> dialogues, List<int[]> multiLine) {
        Deque<Logic> open = new ArrayDeque<>();
        Deque<Integer> indents = new ArrayDeque<>();
        open.push(root);
        indents.push(-1);
        List<String> chunks = new ArrayList<>();
        List<Integer> offsets = new ArrayList<>();
        int start = 0;
        while (start < source.length()) {
            int end = lineEnd(source, start);
            for (int[] range : multiLine) {
                if (range[0] >= start && range[0] < end && range[1] > end) {
                    end = lineEnd(source, range[1] - 1);
                }
            }
            chunks.add(source.substring(start, end));
            offsets.add(start);
            start = end;
        }
        for (int i = 0; i < chunks.size(); i++) {
            String chunk = chunks.get(i);
            if (isTrivia(chunk)) {
                open.peek().children.add(new Text(chunk));
                continue;
            }
            int indent = indentLength(chunk);
            while (indent <= indents.peek()) {
                indents.pop();
                open.pop();
            }
            int next = i + 1;
            while (next < chunks.size() && isTrivia(chunks.get(next))) {
                next++;
            }
            if (next < chunks.size() && indentLength(chunks.get(next)) > indent) {
                Logic logic = new Logic(chunk);
                open.peek().children.add(logic);
                open.push(logic);
                indents.push(indent);
            } else {
                open.peek().children.add(leaf(source, offsets.get(i), chunk, dialogues));
            }
        }
    }

    private static Block leaf(String source, int offset, String chunk, List<int[]> dialogues) {
        int indent = indentLength(chunk);
        for (int[] say : dialogues) {
            if (say[0] >= offset && say[0] <= offset + indent && say[2] <= offset + chunk.length()) {
                String before = source.substring(offset + indent, say[1]);
                String speaker = before.stripTrailing();
                String literal = source.substring(say[1], say[2]);
                char quote = literal.charAt(0);
                boolean plain = literal.length() >= 2 && literal.charAt(literal.length() - 1) == quote
                        && (speaker.isEmpty() || speaker.matches("[\\p{L}_][\\p{L}\\p{N}_]*"))
                        && !"voice".equals(speaker);
                if (plain) {
                    return new Dialogue(chunk.substring(0, indent), speaker, before.substring(speaker.length()), quote,
                            literal.substring(1, literal.length() - 1), source.substring(say[2],
                            offset + chunk.length()));
                }
            }
        }
        return new Text(chunk);
    }

    private static int lineEnd(String source, int from) {
        int newline = source.indexOf('\n', from);
        return newline < 0 ? source.length() : newline + 1;
    }

    private static int indentLength(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t' || line.charAt(i) == '\uFEFF')) {
            i++;
        }
        return i;
    }

    private static boolean isTrivia(String line) {
        String body = line.strip();
        return body.isEmpty() || body.startsWith("#") || body.startsWith("//");
    }

    /**
     * Liefert die obersten Blöcke.
     *
     * @return veränderbare Liste
     */
    public List<Block> blocks() {
        return root.children;
    }

    /**
     * Liefert alle Dialogformulare in Dokumentreihenfolge.
     *
     * @return Dialoge
     */
    public List<Dialogue> dialogues() {
        List<Dialogue> result = new ArrayList<>();
        collect(root, result);
        return result;
    }

    private static void collect(Logic logic, List<Dialogue> result) {
        for (Block block : logic.children) {
            if (block instanceof Dialogue dialogue) {
                result.add(dialogue);
            } else if (block instanceof Logic child) {
                collect(child, result);
            }
        }
    }

    /**
     * Schreibt die Ansicht als Text.
     *
     * @return {@code .vjava}-Quelle
     */
    public String toText() {
        StringBuilder out = new StringBuilder();
        root.write(out);
        return out.toString();
    }

    /**
     * Speichert die Ansicht als UTF-8-Datei, sofern der Parser das Ergebnis annimmt.
     *
     * @param file Zieldatei
     * @throws IOException          bei Schreibfehlern
     * @throws VJavaParseException wenn die Bearbeitung ungültigen Code erzeugt hat
     */
    public void save(Path file) throws IOException {
        String text = toText();
        VJavaParser.parse(file, text);
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }
}
