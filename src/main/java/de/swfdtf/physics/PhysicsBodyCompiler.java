package de.swfdtf.physics;

import de.swfdtf.math.Vec3;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaPhysicsAst;
import de.swfdtf.parser.VJavaPhysicsDslParser;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compiler-Lowering der {@code .vjava}-Physik-Annotationen auf den {@link PhysicsBodyBuilder} ({@code #3644}).
 *
 * <p>Abbildung: {@code @Rigidbody(mass=m, ...)} → {@code mass(m)} (ohne die Annotation ist der Körper statisch),
 * {@code @BoxCollider(size=[x,y,z])} → {@code box(size)} (volle Kantenlängen), {@code @SphereCollider(radius=r)} →
 * {@code sphere(r)}, {@code @CapsuleCollider(radius=r, height=h)} → {@code capsule(r, h)}, {@code @Trigger} →
 * {@code trigger(true)}.</p>
 */
public final class PhysicsBodyCompiler {

    private PhysicsBodyCompiler() {
    }

    /**
     * Lowering einer geparsten Deklaration.
     *
     * @param decl Deklaration (bereits semantisch geprüft)
     * @return konfigurierter Builder
     */
    public static PhysicsBodyBuilder lower(VJavaPhysicsAst.BodyDecl decl) {
        PhysicsBodyBuilder builder = new PhysicsBodyBuilder();
        for (VJavaPhysicsAst.Annotation a : decl.annotations()) {
            switch (a.name()) {
                case "Rigidbody" -> {
                    builder.mass(a.number("mass", 1.0));
                    if (a.arguments().containsKey("friction")) {
                        builder.friction(a.number("friction", 0.0));
                    }
                    if (a.arguments().containsKey("restitution")) {
                        builder.restitution(a.number("restitution", 0.0));
                    }
                    builder.linearDamping(a.number("linearDamping", 0.0));
                    builder.angularDamping(a.number("angularDamping", 0.0));
                    builder.gravityScale(a.number("gravityScale", 1.0));
                    builder.ccd(a.flag("ccd", false));
                }
                case "BoxCollider" -> {
                    List<Double> size = a.numbers("size").orElseThrow();
                    builder.box(new Vec3(size.get(0), size.get(1), size.get(2)));
                }
                case "SphereCollider" -> builder.sphere(a.number("radius", 0.5));
                case "CapsuleCollider" -> builder.capsule(a.number("radius", 0.5), a.number("height", 2.0));
                case "Trigger" -> builder.trigger(true);
                default -> throw new IllegalArgumentException("unknown physics annotation: " + a.name());
            }
        }
        return builder;
    }

    /**
     * Parst und kompiliert alle Physik-Deklarationen eines Quelltexts.
     *
     * @param sourceFile logische Quelldatei
     * @param source     {@code .vjava}-Quelltext
     * @return Builder je Körpername in Dateireihenfolge
     */
    public static Map<String, PhysicsBodyBuilder> compileSource(String sourceFile, String source) {
        Map<String, PhysicsBodyBuilder> result = new LinkedHashMap<>();
        for (VJavaPhysicsAst.BodyDecl decl : VJavaPhysicsDslParser.parse(sourceFile, source)) {
            result.put(decl.name(), lower(decl));
        }
        return result;
    }

    /**
     * Kompiliert die Physik-Deklarationen einer vom {@code VJavaParser} geparsten Skriptdatei.
     *
     * @param file geparste Skriptdatei
     * @return Builder je Körpername in Dateireihenfolge
     */
    public static Map<String, PhysicsBodyBuilder> compile(VJavaAst.ScriptFileAst file) {
        Map<String, PhysicsBodyBuilder> result = new LinkedHashMap<>();
        for (VJavaAst.CoreDeclaration cd : file.coreDeclarations()) {
            if (VJavaPhysicsDslParser.BODY_KEYWORD.equals(cd.keyword())) {
                VJavaPhysicsAst.BodyDecl decl = VJavaPhysicsDslParser.parseDeclaration(cd.sourceFile(), cd.source(),
                        cd.lineNumber());
                result.put(decl.name(), lower(decl));
            }
        }
        return result;
    }
}
