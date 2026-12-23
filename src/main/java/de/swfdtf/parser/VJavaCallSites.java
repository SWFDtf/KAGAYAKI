package de.swfdtf.parser;

import de.swfdtf.core.DynamicCodegenPolicy;

import java.lang.invoke.CallSite;
import java.lang.invoke.LambdaConversionException;
import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MutableCallSite;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code invokedynamic}-Bootstraps ({@code #1067}): Extension- und Methodenaufrufe werden je Empfängerklasse einmal
 * aufgelöst und danach als {@code guardWithTest}-Kette in der {@link CallSite} gehalten; Lambdas entstehen über
 * {@link LambdaMetafactory}.
 */
public final class VJavaCallSites {

    /** Höchstzahl inline gecachter Empfängerklassen; darüber hinaus wird nicht mehr neu verlinkt. */
    public static final int MAX_DEPTH = 4;

    private VJavaCallSites() {
    }

    /** Aufrufstelle mit Inline-Cache; der erste Parameter ist der Empfänger. */
    public static final class InlineCacheSite extends MutableCallSite {
        private final MethodHandles.Lookup lookup;
        private final String name;
        private final Class<?> extensions;
        private final AtomicInteger links = new AtomicInteger();
        private int depth;

        private InlineCacheSite(MethodHandles.Lookup lookup, String name, MethodType type, Class<?> extensions) {
            super(type);
            this.lookup = lookup;
            this.name = name;
            this.extensions = extensions;
            setTarget(MethodHandles.foldArguments(MethodHandles.exactInvoker(type),
                    Handles.LINK.bindTo(this).asCollector(Object[].class, type.parameterCount())
                            .asType(type.changeReturnType(MethodHandle.class))));
        }

        /**
         * Zahl der Auflösungen über {@link MethodHandles.Lookup} (bei monomorpher Nutzung genau 1).
         *
         * @return Anzahl
         */
        public int linkCount() {
            return links.get();
        }

        private MethodHandle link(Object[] args) throws ReflectiveOperationException {
            links.incrementAndGet();
            Class<?> receiver = args[0].getClass();
            MethodHandle target = extensions != null
                    ? lookup.findStatic(extensions, name, type().changeParameterType(0, receiver))
                    : lookup.findVirtual(receiver, name, type().dropParameterTypes(0, 1));
            target = target.asType(type());
            synchronized (this) {
                if (depth < MAX_DEPTH) {
                    depth++;
                    MethodHandle test = Handles.SAME_CLASS.bindTo(receiver)
                            .asType(MethodType.methodType(boolean.class, type().parameterType(0)));
                    setTarget(MethodHandles.guardWithTest(test, target, getTarget()));
                }
            }
            return target;
        }
    }

    private static final class Handles {
        static final MethodHandle LINK;
        static final MethodHandle SAME_CLASS;

        static {
            try {
                MethodHandles.Lookup l = MethodHandles.lookup();
                LINK = l.findVirtual(InlineCacheSite.class, "link",
                        MethodType.methodType(MethodHandle.class, Object[].class));
                SAME_CLASS = l.findStatic(VJavaCallSites.class, "sameClass",
                        MethodType.methodType(boolean.class, Class.class, Object.class));
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }
    }

    private static boolean sameClass(Class<?> expected, Object receiver) {
        return receiver.getClass() == expected;
    }

    /**
     * Bootstrap für virtuelle Aufrufe {@code (Empfänger, Argumente…)}.
     *
     * @param lookup Lookup des Aufrufers
     * @param name   Methodenname
     * @param type   Typ der Aufrufstelle
     * @return Aufrufstelle mit Inline-Cache
     */
    public static CallSite virtualCall(MethodHandles.Lookup lookup, String name, MethodType type) {
        return new InlineCacheSite(lookup, name, type, null);
    }

    /**
     * Bootstrap für Extension-Calls: statische Methoden in {@code extensions}, erster Parameter = Empfängertyp.
     *
     * @param lookup     Lookup des Aufrufers
     * @param name       Methodenname
     * @param type       Typ der Aufrufstelle
     * @param extensions Klasse mit den Extension-Methoden
     * @return Aufrufstelle mit Inline-Cache
     */
    public static CallSite extensionCall(MethodHandles.Lookup lookup, String name, MethodType type,
                                         Class<?> extensions) {
        return new InlineCacheSite(lookup, name, type, extensions);
    }

    /**
     * Erzeugt ein Lambda ohne erfasste Werte über {@link LambdaMetafactory}.
     *
     * @param <T>            funktionale Schnittstelle
     * @param lookup         Lookup mit Zugriff auf die Implementierung
     * @param type           Klasse der Schnittstelle
     * @param method         Name ihrer abstrakten Methode
     * @param methodType     Signatur dieser Methode
     * @param implementation direktes Methoden-Handle
     * @return Instanz
     * @throws LambdaConversionException wenn die Signaturen nicht passen
     */
    public static <T> T lambda(MethodHandles.Lookup lookup, Class<T> type, String method, MethodType methodType,
                               MethodHandle implementation) throws LambdaConversionException {
        DynamicCodegenPolicy.requireAllowed("VJavaCallSites.lambda");
        CallSite site = LambdaMetafactory.metafactory(lookup, method, MethodType.methodType(type), methodType,
                implementation, methodType);
        try {
            return type.cast(site.getTarget().invoke());
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
