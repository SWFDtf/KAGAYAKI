package de.swfdtf.web.keep;

import org.teavm.extension.ExtensionEnvironment;
import org.teavm.extension.introspect.IntrospectClass;
import org.teavm.extension.introspect.IntrospectMember;
import org.teavm.extension.introspect.IntrospectMethod;
import org.teavm.extension.spi.reflection.ReflectionPolicy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * TeaVM-Keep-Regeln ({@code #5469}, {@code #5547}): Die in der Build-Eigenschaft {@value #PROPERTY} genannten Klassen
 * behalten Felder und Konstruktoren für die Reflexion und sind über {@code Class.forName} auffindbar. Registriert über
 * {@code META-INF/services}; ohne Eigenschaft wirkungslos.
 */
public final class KeepReflectionPolicy implements ReflectionPolicy {

    /** Build-Eigenschaft mit den binären Klassennamen, durch Komma getrennt. */
    public static final String PROPERTY = "kagayaki.web.keep";

    /** Paket der zur Build-Zeit erzeugten Skripttypen; sie behalten auch ihre Methoden. */
    public static final String SCRIPT_PREFIX = "de.swfdtf.vjava.gen.";

    private Set<String> keep = Set.of();

    /** Vom SPI aufgerufen. */
    public KeepReflectionPolicy() {
    }

    @Override
    public void initialize(ExtensionEnvironment environment) {
        String names = environment.property(PROPERTY);
        if (names != null && !names.isBlank()) {
            keep = Set.of(names.split(","));
        }
    }

    @Override
    public Collection<IntrospectMember> classAccessibleMembers(IntrospectClass<?> type) {
        if (!keep.contains(type.name())) {
            return List.of();
        }
        List<IntrospectMember> members = new ArrayList<>(type.declaredFields());
        for (IntrospectMethod method : type.declaredMethods()) {
            if (method.isConstructor() || type.name().startsWith(SCRIPT_PREFIX)) {
                members.add(method);
            }
        }
        return members;
    }

    @Override
    public boolean isClassFoundByName(IntrospectClass<?> type) {
        return keep.contains(type.name());
    }
}
