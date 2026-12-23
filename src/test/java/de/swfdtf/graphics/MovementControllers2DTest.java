package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests der 2D-Bewegungsbausteine ({@code #1088}–{@code #1097}). */
class MovementControllers2DTest {

    private static final double DT = 1.0 / 60.0;

    @Test
    void dashPressed60msBeforeLandingFiresOnFirstGroundTick() {
        SolidWorld2D floor = (minX, minY, maxX, maxY) -> maxY > 500.0;
        PlatformerMotor2D dry = motor(floor);
        int landing = 0;
        while (!dry.isGrounded()) {
            dry.step(DT, 0.0, false);
            landing++;
        }
        PlatformerMotor2D motor = motor(floor);
        ComboInputBuffer buffer = new ComboInputBuffer(0.1);
        double pressAt = landing * DT - 0.060;
        boolean pressed = false;
        for (int tick = 1; tick <= landing + 3; tick++) {
            double now = tick * DT;
            if (!pressed && now >= pressAt) {
                buffer.press("dash", 5, pressAt, true);
                pressed = true;
            }
            motor.step(DT, 0.0, false);
            boolean fired = buffer.tick(now, motor.isGrounded()).isPresent();
            assertEquals(tick == landing, fired, "Tick " + tick + ", Landung " + landing);
        }
    }

    private static PlatformerMotor2D motor(SolidWorld2D world) {
        PlatformerMotor2D motor = new PlatformerMotor2D(world, PlatformerMotor2D.Config.defaults(), 20.0, 40.0);
        motor.setPosition(0.0, 300.0);
        return motor;
    }

    @Test
    void priorityWinsAndCancelWindowAbortsRecovery() {
        ComboInputBuffer buffer = new ComboInputBuffer(0.2);
        buffer.startMove("slash", 0.0, 0.5, List.of(new ComboInputBuffer.CancelWindow(0.1, 0.2, Set.of("dash"))));
        buffer.press("jab", 1, 0.05, false);
        buffer.press("dash", 9, 0.05, false);
        assertTrue(buffer.tick(0.05, true).isEmpty());
        assertEquals("dash", buffer.tick(0.12, true).orElseThrow());
        assertTrue(buffer.activeMove().isEmpty());
        assertEquals("jab", buffer.tick(0.13, true).orElseThrow());
    }

    @Test
    void pendulumFrom45DegreesConvertsPotentialToKineticEnergyWithoutLoss() {
        double g = 980.0;
        double length = 200.0;
        double off = length * Math.sin(Math.PI / 4);
        GrapplePendulum2D p = new GrapplePendulum2D(0.0, 0.0, off, off, 0.0, 0.0, g);
        double start = p.energy();
        double maxKinetic = 0.0;
        for (int i = 0; i < 1200; i++) {
            p.step(DT);
            assertEquals(start, p.energy(), Math.abs(start) * 1.0e-8);
            assertEquals(length, Math.hypot(p.x(), p.y()), 1.0e-9);
            maxKinetic = Math.max(maxKinetic, p.kineticEnergy());
        }
        double expected = g * length * (1.0 - Math.cos(Math.PI / 4));
        assertEquals(expected, maxKinetic, expected * 1.0e-3);
    }

    @Test
    void reelingInKeepsAngularMomentum() {
        GrapplePendulum2D p = new GrapplePendulum2D(0.0, 0.0, 0.0, 100.0, 50.0, 0.0, 980.0);
        p.reel(-50.0, 10.0);
        assertEquals(50.0, p.length(), 1.0e-12);
        assertEquals(100.0 * 50.0, p.length() * p.vx(), 1.0e-9);
    }

    @Test
    void halfDensityBodySettlesAtHalfImmersion() {
        BuoyancyZone2D water = new BuoyancyZone2D(-100, 0.0, 100, 1000, 980.0, 0.05, 1.5);
        BuoyancyZone2D.Body body = new BuoyancyZone2D.Body(0.0, -80.0, 20.0, 40.0, 0.5);
        for (int i = 0; i < 60 * 60; i++) {
            water.step(body, DT);
        }
        assertEquals(0.5, water.submergedFraction(body), 1.0e-6);
        assertEquals(0.0, body.y(), 1.0e-4);
        assertEquals(0.0, body.vy(), 1.0e-4);
    }

    @Test
    void jumpingDownOntoSlopedRailKeepsFullImpulseAsRailSpeed() {
        RailGrindController2D.Rail rail = new RailGrindController2D.Rail(0, 100, 400, 300);
        RailGrindController2D c = new RailGrindController2D(50, 0, 120, 0, 980.0);
        double start = energy(c);
        double speedBefore = 0.0;
        while (!c.isGrinding()) {
            speedBefore = Math.hypot(c.vx(), c.vy());
            c.step(List.of(rail), DT);
        }
        double onRail = Math.hypot(c.vx(), c.vy());
        assertTrue(c.vx() > 0.0 && onRail >= speedBefore);
        assertEquals(start, energy(c), Math.abs(start) * 1.0e-2 + 1.0);
        double attached = energy(c);
        for (int i = 0; i < 10; i++) {
            c.step(List.of(rail), DT);
        }
        assertTrue(c.isGrinding());
        assertEquals(attached, energy(c), 1.0e-6);
    }

    private static double energy(RailGrindController2D c) {
        return 0.5 * (c.vx() * c.vx() + c.vy() * c.vy()) - 980.0 * c.y();
    }

    @Test
    void railSwitchAndSplineRail() {
        RailGrindController2D.Rail upper = new RailGrindController2D.Rail(0, 10, 100, 10);
        RailGrindController2D.Rail lower = new RailGrindController2D.Rail(0, 20, 100, 20);
        RailGrindController2D c = new RailGrindController2D(10, 9, 100, 100, 980.0);
        c.step(List.of(upper), DT);
        assertTrue(c.isGrinding());
        assertFalse(c.switchRail(lower, 5.0));
        assertTrue(c.switchRail(lower, 15.0));
        assertEquals(20.0, c.y(), 1.0e-9);
        RailGrindController2D.Rail curved = RailGrindController2D.Rail.of(
                de.swfdtf.math.CentripetalSpline2D.catmullRom(new double[] {0, 0, 50, 20, 100, 0}), 16);
        assertTrue(curved.length() > 100.0);
    }

    @Test
    void steeringAtHighSpeedDriftsInsteadOfSnapping() {
        BicycleVehicle2D car = new BicycleVehicle2D(BicycleVehicle2D.Config.defaults());
        car.setSpeed(30.0);
        car.step(DT, 0.3, 0.4, false);
        assertTrue(Math.abs(car.heading()) < 0.01, "keine sofortige Blockdrehung");
        for (int i = 0; i < 60; i++) {
            car.step(DT, 0.3, 0.4, false);
        }
        assertTrue(Math.abs(car.slipAngle()) > Math.toRadians(3.0), "Schwimmwinkel " + car.slipAngle());
        BicycleVehicle2D braked = new BicycleVehicle2D(BicycleVehicle2D.Config.defaults());
        braked.setSpeed(30.0);
        for (int i = 0; i < 61; i++) {
            braked.step(DT, 0.3, 0.4, true);
        }
        assertTrue(Math.abs(braked.slipAngle()) > Math.abs(car.slipAngle()));
    }

    @Test
    void wPlusDMovesExactlyAlongIsometricNorth() {
        IsoMotionMapper iso = IsoMotionMapper.twoToOne();
        IsoMotionMapper.Vector dir = iso.worldDirection(true, false, false, true);
        assertEquals(0.0, dir.x());
        assertEquals(-1.0, dir.y());
        IsoMotionMapper tiles = new IsoMotionMapper(64.0, 32.0);
        IsoMotionMapper.Vector screen = tiles.toScreen(3.0, 5.0, 10.0);
        IsoMotionMapper.Vector back = tiles.toWorld(screen.x(), screen.y(), 10.0);
        assertEquals(3.0, back.x(), 1.0e-12);
        assertEquals(5.0, back.y(), 1.0e-12);
    }

    @Test
    void stationaryPlayerMovesExactlyWithBeltSpeed() {
        PlatformerMotor2D motor = motor((minX, minY, maxX, maxY) -> maxY > 340.0);
        List<ForceField2D> belt = List.of(
                new ForceField2D(ForceField2D.Kind.CONVEYOR, -1000, 300, 1000, 400, 90.0, 0.0));
        double start = motor.x();
        for (int i = 0; i < 120; i++) {
            ForceField2D.step(motor, belt, DT, 0.0, false);
        }
        assertEquals(180.0, motor.x() - start, 1.0e-9);
        assertEquals(0.0, motor.vx());
        ForceField2D wind = new ForceField2D(ForceField2D.Kind.ACCELERATION, 0, 0, 10, 10, 3.0, 0.0);
        ForceField2D swirl = new ForceField2D(ForceField2D.Kind.VORTEX, 0, 0, 10, 10, 2.0, 0.0);
        ForceField2D drag = new ForceField2D(ForceField2D.Kind.DRAG, 0, 0, 10, 10, 0.5, 0.0);
        ForceField2D.Effect e = ForceField2D.sample(List.of(wind, swirl, drag), 10, 5, 4.0, 0.0);
        assertEquals(1.0, e.ax(), 1.0e-12);
        assertEquals(2.0, e.ay(), 1.0e-12);
    }

    @Test
    void landingAt600SquashesVerticallyAndStretchesReciprocally() {
        SquashStretchDeformer d = new SquashStretchDeformer(1000.0, 0.5, 0.05);
        d.land(600.0);
        SquashStretchDeformer.Zoom z = d.zoom();
        assertEquals(0.7, z.yzoom(), 1.0e-9);
        assertTrue(z.xzoom() > 1.0);
        for (int i = 0; i < 60; i++) {
            assertEquals(1.0, z.xzoom() * z.yzoom());
            d.update(0.0, 0.0, DT);
            z = d.zoom();
        }
        assertEquals(1.0, z.yzoom(), 1.0e-4);
        d.takeOff(600.0);
        assertTrue(d.zoom().yzoom() > 1.0);
        assertEquals(1.0, d.zoom().xzoom() * d.zoom().yzoom());
    }

    @Test
    void cameraStaysCalmInsideDeadzoneAndSwingsAfterThreshold() {
        LookAheadCamera2D cam = new LookAheadCamera2D(0.0, 100.0, 40.0, 0.25);
        double player = 0.0;
        for (int i = 0; i < 600; i++) {
            player = Math.min(300.0, player + 5.0);
            cam.update(player, DT);
        }
        double calm = cam.x();
        assertEquals(400.0, calm, 1.0e-6);
        for (int i = 0; i < 300; i++) {
            player = i % 20 < 10 ? 265.0 : 300.0;
            assertEquals(calm, cam.update(player, DT), 1.0e-6);
        }
        for (int i = 0; i < 600; i++) {
            cam.update(250.0, DT);
        }
        assertEquals(-1, cam.facing());
        assertEquals(150.0, cam.x(), 1.0e-6);
    }

    @Test
    void fourCompanionsKeepWedgeOffsetsThroughNinetyDegreeTurn() {
        List<FormationMovement2D.Slot> slots = FormationMovement2D.wedge(4, 30.0);
        FormationMovement2D formation = new FormationMovement2D(slots, 0.0);
        for (int i = 0; i <= 90; i++) {
            double a = Math.toRadians(i);
            double lx = 200.0 * Math.sin(a);
            double ly = 200.0 * (1.0 - Math.cos(a));
            List<FormationMovement2D.Pose> poses =
                    formation.update(lx, ly, 100.0 * Math.cos(a), 100.0 * Math.sin(a));
            List<double[]> all = new ArrayList<>(List.of(new double[] {lx, ly}));
            for (int k = 0; k < 4; k++) {
                FormationMovement2D.Pose p = poses.get(k);
                double dx = p.x() - lx;
                double dy = p.y() - ly;
                assertEquals(slots.get(k).back(), -(dx * Math.cos(a) + dy * Math.sin(a)), 1.0e-9);
                assertEquals(slots.get(k).side(), -dx * Math.sin(a) + dy * Math.cos(a), 1.0e-9);
                for (double[] other : all) {
                    assertTrue(Math.hypot(p.x() - other[0], p.y() - other[1]) >= 30.0);
                }
                all.add(new double[] {p.x(), p.y()});
            }
        }
        assertEquals(4, FormationMovement2D.circle(4, 50).size());
        assertEquals(4, FormationMovement2D.escort(4, 20).size());
    }
}
