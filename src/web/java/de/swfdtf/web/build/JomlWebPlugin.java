package de.swfdtf.web.build;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodHolder;
import org.teavm.model.ValueType;
import org.teavm.model.emit.ProgramEmitter;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

import java.text.NumberFormat;

/**
 * TeaVM-SPI: legt JOML auf seine NIO-Speicherzugriffe fest. Die Standardwahl nutzt {@code sun.misc.Unsafe}, das es im
 * Browser nicht gibt; ohne den Eingriff uebersetzt kein {@code Matrix4f}.
 */
public final class JomlWebPlugin implements TeaVMPlugin, ClassHolderTransformer {

    private static final String MEM_UTIL = "org.joml.MemUtil";

    /** Vom SPI aufgerufen. */
    public JomlWebPlugin() {
    }

    @Override
    public void install(TeaVMHost host) {
        host.add(this);
    }

    @Override
    public void transformClass(ClassHolder cls, ClassHolderTransformerContext context) {
        if (MEM_UTIL.equals(cls.getName())) {
            MethodHolder create = cls.getMethod(new MethodDescriptor("createInstance", ValueType.object(MEM_UTIL)));
            ProgramEmitter.create(create, context.getHierarchy()).construct(MEM_UTIL + "$MemUtilNIO").returnValue();
        } else if ("org.joml.Options".equals(cls.getName())) {
            // Das Muster von decimalFormat() kennt TeaVMs DecimalFormat nicht; es dient nur toString().
            MethodHolder format = cls.getMethod(new MethodDescriptor("decimalFormat",
                    ValueType.object(NumberFormat.class.getName())));
            ProgramEmitter.create(format, context.getHierarchy())
                    .invoke(NumberFormat.class, "getNumberInstance", NumberFormat.class).returnValue();
        } else if ("org.joml.Runtime".equals(cls.getName())) {
            // Die Erkennung per Reflexion scheitert im Browser; alle vier haben einen Ersatzweg.
            for (MethodHolder method : cls.getMethods()) {
                if (method.getName().startsWith("has")) {
                    ProgramEmitter.create(method, context.getHierarchy()).constant(0).returnValue();
                }
            }
        }
    }
}
