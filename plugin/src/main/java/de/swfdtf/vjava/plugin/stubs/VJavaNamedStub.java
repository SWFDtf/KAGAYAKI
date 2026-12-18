package de.swfdtf.vjava.plugin.stubs;

import com.intellij.psi.stubs.StubElement;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;

/**
 * Stub of a named vJava declaration (label, screen, define, ...).
 */
public interface VJavaNamedStub extends StubElement<VJavaNamedDeclaration> {

    /** @return the declared name (for {@code image a b} the words joined by one space) */
    String getName();

    /** @return the declaring keyword ({@code label}, {@code screen}, ...) */
    String getKind();
}
