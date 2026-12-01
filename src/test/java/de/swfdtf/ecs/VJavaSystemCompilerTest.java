package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des {@code .vjava}-Compilers für deklarative ECS-Systeme ({@code #3445}).
 */
class VJavaSystemCompilerTest {

    private static final String SCRIPT = String.join("\n",
            "# ECS-Systeme der Demo-Szene",
            "label start:",
            "    \"Hallo\"",
            "",
            "@EcsSystem(\"Movement\")",
            "@Query(all = {\"Position\", \"Velocity\"}, none = {\"Frozen\"})",
            "@Read({\"Velocity\"})",
            "@Write({\"Position\"})",
            "@After({\"InputSystem\"})",
            "@Before({\"Render\"})",
            "@->{",
            "    query.forEachChunk(chunk -> {",
            "        float[] p = chunk.floatColumnForWrite(Position);",
            "        float[] v = chunk.floatColumn(Velocity);",
            "        for (int i = 0; i < chunk.size() * 2; i++) {",
            "            p[i] += v[i] * (float) deltaSeconds;",
            "        }",
            "    });",
            "}<<",
            "",
            "@EcsSystem(\"Render\")",
            "@Read({\"Position\"})",
            "@->{",
            "    try (var trace = world.resources().write(StringBuilder.class)) {",
            "        trace.get().append(\"render;\");",
            "    }",
            "}<<",
            "",
            "@EcsSystem(\"InputSystem\")",
            "@Write({\"Velocity\"})",
            "@->{",
            "    try (var trace = world.resources().write(StringBuilder.class)) {",
            "        trace.get().append(\"input;\");",
            "    }",
            "}<<",
            "");

    /**
     * Akzeptanz {@code #3445}: Der {@code .vjava}-Compiler generiert lauffähige System-Klassen inkl. statischer
     * Dependency-Metadaten ohne Runtime-Reflection.
     */
    @Test
    void compilerGeneratesRunnableSystemClassesWithStaticDependencyMetadataWithoutRuntimeReflection() {
        VJavaSystemCompiler.CompiledSystems compiled = VJavaSystemCompiler.compile("main", SCRIPT);
        assertEquals(List.of("Movement", "Render", "InputSystem"),
                compiled.declarations().stream().map(VJavaSystemCompiler.SystemDeclaration::name).toList());

        // Bytecode wurde erzeugt; Metadaten liegen als static-final-Konstanten vor, keine Laufzeit-Annotationen.
        Map<String, byte[]> bytes = compiled.classBytes();
        byte[] movementClass = bytes.get(VJavaSystemCompiler.GENERATED_PACKAGE + ".Movement");
        assertTrue(movementClass != null && movementClass.length > 0);
        String constantPool = new String(movementClass, StandardCharsets.ISO_8859_1);
        assertFalse(constantPool.contains("RuntimeVisibleAnnotations"), "no runtime annotations in bytecode");
        assertTrue(constantPool.contains("QUERY_ALL") && constantPool.contains("AFTER"));
        String source = compiled.sources().get(VJavaSystemCompiler.GENERATED_PACKAGE + ".Movement");
        assertTrue(source.contains("public static final List<String> WRITES = List.of(\"Position\");"));
        assertFalse(source.contains("java.lang.reflect"));

        List<DeclarativeEcsSystem> systems = compiled.instantiate();
        DeclarativeEcsSystem movement = systems.get(0);
        assertEquals("Movement", movement.name());
        assertEquals(List.of("Velocity"), movement.reads());
        assertEquals(List.of("Position"), movement.writes());
        assertEquals(List.of("InputSystem"), movement.runsAfter());
        assertEquals(List.of("Render"), movement.runsBefore());
        assertEquals(List.of("Position", "Velocity"), movement.queryAll());
        assertEquals(List.of("Frozen"), movement.queryNone());
        for (DeclarativeEcsSystem system : systems) {
            assertEquals(0, system.getClass().getAnnotations().length, system.name() + " carries no annotations");
        }

        // Scheduling ausschließlich aus den statischen Metadaten (Registrierung bewusst in falscher Reihenfolge).
        SystemScheduler scheduler = new SystemScheduler();
        for (int i = systems.size() - 1; i >= 0; i--) {
            scheduler.add(systems.get(i));
        }
        SystemScheduler.Schedule schedule = scheduler.build();
        assertEquals(List.of("InputSystem", "Movement", "Render"), schedule.order());

        // Lauffähig: Systeme führen ihren vJava-Body auf einer echten Welt aus.
        try (EcsWorld world = new EcsWorld(64)) {
            ComponentType position = world.floatComponent("Position", 2);
            ComponentType velocity = world.floatComponent("Velocity", 2);
            ComponentType frozen = world.component("Frozen", 4);
            long moving = world.spawn(position, velocity);
            long stuck = world.spawn(position, velocity, frozen);
            world.setFloat(moving, velocity, 0, 2.0f);
            world.setFloat(moving, velocity, 1, -4.0f);
            world.setFloat(stuck, velocity, 0, 5.0f);
            StringBuilder trace = new StringBuilder();
            world.resources().insert(StringBuilder.class, trace);

            schedule.runSequential(world, 0.5);

            assertEquals("input;render;", trace.toString());
            assertEquals(1.0f, world.getFloat(moving, position, 0));
            assertEquals(-2.0f, world.getFloat(moving, position, 1));
            assertEquals(0.0f, world.getFloat(stuck, position, 0), "@Query none = Frozen excludes the entity");
        }
    }

    @Test
    void syntaxErrorsReportTheVJavaLine() {
        IllegalArgumentException unknown = assertThrows(IllegalArgumentException.class,
                () -> VJavaSystemCompiler.parse("@EcsSystem(\"A\")\n@Sometimes({\"X\"})\n@->{\n}<<\n"));
        assertTrue(unknown.getMessage().contains("vjava:1"));
        IllegalArgumentException open = assertThrows(IllegalArgumentException.class,
                () -> VJavaSystemCompiler.parse("\n@EcsSystem(\"A\")\n@->{\n  int x = 1;\n"));
        assertTrue(open.getMessage().contains("vjava:2"));
        assertThrows(IllegalArgumentException.class,
                () -> VJavaSystemCompiler.parse("@EcsSystem(\"not-a-name\")\n@->{ }<<\n"));
    }

    @Test
    void javaErrorsInTheBodyAreReported() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> VJavaSystemCompiler.compile("broken", "@EcsSystem(\"Broken\")\n@->{\n  undefinedCall();\n}<<\n"));
        assertTrue(error.getMessage().contains("undefinedCall"));
    }
}
