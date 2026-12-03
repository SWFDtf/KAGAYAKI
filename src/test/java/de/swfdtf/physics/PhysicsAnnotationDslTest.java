package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.parser.VJavaPhysicsAst;
import de.swfdtf.parser.VJavaPhysicsDslParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code .vjava}-Physik-Annotationen und Body-Builder ({@code #3644}).
 */
class PhysicsAnnotationDslTest {

    private static final String SCRIPT = """
            @Rigidbody(mass=5.0)
            @BoxCollider(size=[1,2,1])
            body Crate

            @Rigidbody(mass=0.5, friction=0.2, restitution=0.8, linearDamping=0.1, angularDamping=0.2, \
            gravityScale=0.5, ccd=true)
            @SphereCollider(radius=0.25)
            body Ball

            @CapsuleCollider(radius=0.4, height=1.8)
            @Trigger
            body Zone

            @BoxCollider(size=[10, 1, 10])
            body Ground

            label start:
                "Hallo"
            """;

    /**
     * Akzeptanz {@code #3644}: Der {@code .vjava}-Compiler parst und kompiliert alle Annotationen fehlerfrei und
     * erzeugt zur Laufzeit korrekt parametrierte Collider – über die echte {@link VJavaParser}-Pipeline.
     */
    @Test
    void compilerParsesAllAnnotationsAndBuildsCorrectlyParameterizedColliders() {
        VJavaAst.ScriptFileAst file = VJavaParser.parse(Path.of("bodies.vjava"), SCRIPT);
        assertEquals(1, file.labels().size(), "regular script content must still parse");
        assertEquals(4, file.coreDeclarations().size());
        Map<String, PhysicsBodyBuilder> bodies = PhysicsBodyCompiler.compile(file);
        assertEquals(java.util.List.of("Crate", "Ball", "Zone", "Ground"), java.util.List.copyOf(bodies.keySet()));

        PhysicsWorld world = new PhysicsWorld();
        RigidBody crate = bodies.get("Crate").spawn(world, new Vec3(1, 2, 3), Quat.IDENTITY);
        BoxShape box = assertInstanceOf(BoxShape.class, crate.shape());
        assertEquals(new Vec3(0.5, 1.0, 0.5), box.halfExtents());
        assertEquals(1.0 / 5.0, crate.inverseMass(), 1e-12);
        assertFalse(crate.isTrigger());
        assertEquals(new Vec3(1, 2, 3), crate.position());
        assertEquals(CcdMode.NONE, crate.ccdMode());

        RigidBody ball = bodies.get("Ball").spawn(world, Vec3.ZERO, Quat.IDENTITY);
        assertEquals(0.25, assertInstanceOf(SphereShape.class, ball.shape()).radius(), 1e-12);
        assertEquals(1.0 / 0.5, ball.inverseMass(), 1e-12);
        assertEquals(0.2, ball.friction(), 1e-12);
        assertEquals(0.8, ball.restitution(), 1e-12);
        assertEquals(0.1, ball.linearDamping(), 1e-12);
        assertEquals(0.2, ball.angularDamping(), 1e-12);
        assertEquals(0.5, ball.gravityScale(), 1e-12);
        assertEquals(CcdMode.SWEPT, ball.ccdMode());

        RigidBody zone = bodies.get("Zone").spawn(world, Vec3.ZERO, Quat.IDENTITY);
        CapsuleShape capsule = assertInstanceOf(CapsuleShape.class, zone.shape());
        assertEquals(0.4, capsule.radius(), 1e-12);
        assertEquals(0.5, capsule.halfHeight(), 1e-12);
        assertTrue(zone.isTrigger());
        assertTrue(zone.isStatic(), "no @Rigidbody means a static body");

        RigidBody ground = bodies.get("Ground").spawn(world, Vec3.ZERO, Quat.IDENTITY);
        assertEquals(new Vec3(5, 0.5, 5), assertInstanceOf(BoxShape.class, ground.shape()).halfExtents());
        assertTrue(ground.isStatic());
        assertEquals(4, world.bodies().size());
    }

    /** Die erzeugten Körper verhalten sich in der Simulation entsprechend ihrer Parameter. */
    @Test
    void spawnedBodiesSimulateAccordingToTheirParameters() {
        Map<String, PhysicsBodyBuilder> bodies = PhysicsBodyCompiler.compileSource("bodies.vjava", SCRIPT);
        PhysicsWorld world = new PhysicsWorld();
        bodies.get("Ground").spawn(world, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        RigidBody crate = bodies.get("Crate").spawn(world, new Vec3(0, 1.5, 0), Quat.IDENTITY);
        for (int i = 0; i < 180; i++) {
            world.step(1.0 / 60.0);
        }
        assertEquals(1.0, crate.position().y(), 0.01, "crate (2 m tall) rests on the ground");
    }

    /** Syntax- und Semantikfehler werden mit Datei und Zeile gemeldet. */
    @Test
    void rejectsInvalidAnnotations() {
        assertError("@Rigidbody(mass=1)\nbody A", "Collider");
        assertError("@BoxCollider(size=[1,2])\nbody A", "drei");
        assertError("@BoxCollider(size=[1,2,3], colour=1)\nbody A", "Unbekanntes Argument");
        assertError("@SphereCollider(radius=-1)\nbody A", "positive");
        assertError("@SphereCollider(radius=1)\n@BoxCollider(size=[1,1,1])\nbody A", "nur einen Collider");
        assertError("@Rigidbody(mass=1)\n@Rigidbody(mass=2)\n@SphereCollider(radius=1)\nbody A", "doppelt");
        assertError("@CapsuleCollider(radius=1, height=1)\nbody A", "2 * radius");
        assertError("@SphereCollider(radius=1)\nbody 1A", "body <Name>");
        VJavaParseException e = assertThrows(VJavaParseException.class,
                () -> VJavaPhysicsDslParser.parse("x.vjava", "\n\n@SphereCollider(radius=abc)\nbody A"));
        assertEquals(3, e.getLineNumber());
        assertThrows(VJavaParseException.class,
                () -> VJavaParser.parse(Path.of("x.vjava"), "@SphereCollider(radius=1)\n"));
    }

    private static void assertError(String source, String fragment) {
        VJavaParseException e = assertThrows(VJavaParseException.class,
                () -> VJavaPhysicsDslParser.parse("x.vjava", source));
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }

    /** Der kanonische AST bleibt unveränderlich und liefert Argumente typsicher. */
    @Test
    void astExposesTypedArguments() {
        VJavaPhysicsAst.BodyDecl decl = VJavaPhysicsDslParser.parse("x.vjava", SCRIPT).get(0);
        assertEquals("Crate", decl.name());
        assertEquals(5.0, decl.find("Rigidbody").orElseThrow().number("mass", 0), 0);
        assertEquals(java.util.List.of(1.0, 2.0, 1.0), decl.find("BoxCollider").orElseThrow().numbers("size")
                .orElseThrow());
        assertTrue(decl.find("Trigger").isEmpty());
    }
}
