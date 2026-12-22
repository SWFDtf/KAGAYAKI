package de.swfdtf.lsp;

import java.util.List;

/**
 * Public view of the engine's LSP token index ({@code FileTokenIndex}) for the IntelliJ plugin ({@code #5281}), so that
 * IDE and language server classify declarations and references with the same code.
 */
public final class VJavaPluginSymbols {

    /**
     * A declaration or reference.
     *
     * @param name  name
     * @param type  declaration kind ({@code label}, {@code character}, ...) or reference role ({@code jump}, ...)
     * @param start offset of the name
     */
    public record Symbol(String name, String type, int start) {
    }

    /**
     * Symbols of one text.
     *
     * @param declarations declarations in document order
     * @param references   references in document order
     */
    public record Symbols(List<Symbol> declarations, List<Symbol> references) {
    }

    private VJavaPluginSymbols() {
    }

    /**
     * Scans a text.
     *
     * @param text document text
     * @return its symbols
     */
    public static Symbols scan(String text) {
        FileTokenIndex index = new FileTokenIndex(text);
        return new Symbols(
                index.decls().stream().map(d -> new Symbol(d.name(), d.kind(), d.start())).toList(),
                index.refs().stream().map(r -> new Symbol(r.name(), r.role(), r.start())).toList());
    }
}
