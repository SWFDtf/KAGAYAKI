package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Optimal-Reciprocal-Collision-Avoidance-Crowd-Solver in 2D (RVO2-Algorithmus, {@code #4427}). Pro Tick werden die
 * Nachbarn über einen {@link AgentKdTree} bestimmt, je Nachbar eine ORCA-Halbebene im Geschwindigkeitsraum gebildet
 * und die Wunschgeschwindigkeit per inkrementellem 2D-Linear-Programming (LP1–LP3) projiziert. Datenhaltung als
 * Structure-of-Arrays; ein Tick allokiert nach dem Hinzufügen der Agenten keine Objekte.
 */
public final class OrcaSimulator {

    private static final double EPSILON = 1.0e-5;

    private final double timeStep;
    private final double neighborDist;
    private final int maxNeighbors;
    private final double timeHorizon;
    private final AgentKdTree tree = new AgentKdTree();

    private int count;
    private double[] x = new double[16];
    private double[] y = new double[16];
    private double[] vx = new double[16];
    private double[] vy = new double[16];
    private double[] newVx = new double[16];
    private double[] newVy = new double[16];
    private double[] prefVx = new double[16];
    private double[] prefVy = new double[16];
    private double[] goalX = new double[16];
    private double[] goalY = new double[16];
    private boolean[] hasGoal = new boolean[16];
    private double[] radius = new double[16];
    private double[] maxSpeed = new double[16];

    private final int[] neighborIdx;
    private final double[] neighborDistSq;
    private double[] linePx;
    private double[] linePy;
    private double[] lineDx;
    private double[] lineDy;
    private double[] projPx;
    private double[] projPy;
    private double[] projDx;
    private double[] projDy;
    private final List<double[]> walls = new ArrayList<>();
    private double[] sideStep = new double[16];
    private int fixedLines;
    private double resultX;
    private double resultY;

    /**
     * Erzeugt einen Simulator.
     *
     * @param timeStep     Zeitschritt in Sekunden
     * @param neighborDist Suchradius der Nachbarn
     * @param maxNeighbors maximale Nachbarn pro Agent
     * @param timeHorizon  Zeithorizont der Vermeidung in Sekunden
     */
    public OrcaSimulator(double timeStep, double neighborDist, int maxNeighbors, double timeHorizon) {
        if (timeStep <= 0 || timeHorizon <= 0 || maxNeighbors <= 0 || neighborDist <= 0) {
            throw new IllegalArgumentException("parameters must be positive");
        }
        this.timeStep = timeStep;
        this.neighborDist = neighborDist;
        this.maxNeighbors = maxNeighbors;
        this.timeHorizon = timeHorizon;
        neighborIdx = new int[maxNeighbors];
        neighborDistSq = new double[maxNeighbors];
        linePx = new double[maxNeighbors];
        linePy = new double[maxNeighbors];
        lineDx = new double[maxNeighbors];
        lineDy = new double[maxNeighbors];
        projPx = new double[maxNeighbors];
        projPy = new double[maxNeighbors];
        projDx = new double[maxNeighbors];
        projDy = new double[maxNeighbors];
    }

    /**
     * Fügt einen Agenten hinzu.
     *
     * @param px     Startposition x
     * @param py     Startposition y
     * @param r      Radius
     * @param vMax   Höchstgeschwindigkeit
     * @return Agentenindex
     */
    public int addAgent(double px, double py, double r, double vMax) {
        if (count == x.length) {
            int n = count * 2;
            x = Arrays.copyOf(x, n);
            y = Arrays.copyOf(y, n);
            vx = Arrays.copyOf(vx, n);
            vy = Arrays.copyOf(vy, n);
            newVx = Arrays.copyOf(newVx, n);
            newVy = Arrays.copyOf(newVy, n);
            prefVx = Arrays.copyOf(prefVx, n);
            prefVy = Arrays.copyOf(prefVy, n);
            goalX = Arrays.copyOf(goalX, n);
            goalY = Arrays.copyOf(goalY, n);
            hasGoal = Arrays.copyOf(hasGoal, n);
            radius = Arrays.copyOf(radius, n);
            maxSpeed = Arrays.copyOf(maxSpeed, n);
            sideStep = Arrays.copyOf(sideStep, n);
        }
        x[count] = px;
        y[count] = py;
        radius[count] = r;
        maxSpeed[count] = vMax;
        return count++;
    }

    /**
     * Setzt ein Ziel; die Wunschgeschwindigkeit zeigt dann mit Höchstgeschwindigkeit darauf.
     *
     * @param agent Agentenindex
     * @param gx    Ziel x
     * @param gy    Ziel y
     */
    public void setGoal(int agent, double gx, double gy) {
        goalX[agent] = gx;
        goalY[agent] = gy;
        hasGoal[agent] = true;
    }

    /**
     * Setzt die Wunschgeschwindigkeit direkt (hebt ein Ziel auf).
     *
     * @param agent Agentenindex
     * @param pvx   Wunschgeschwindigkeit x
     * @param pvy   Wunschgeschwindigkeit y
     */
    public void setPreferredVelocity(int agent, double pvx, double pvy) {
        hasGoal[agent] = false;
        prefVx[agent] = pvx;
        prefVy[agent] = pvy;
    }

    /**
     * Führt einen Simulationsschritt aus.
     */
    public void step() {
        for (int i = 0; i < count; i++) {
            if (hasGoal[i]) {
                double dx = goalX[i] - x[i];
                double dy = goalY[i] - y[i];
                double len = Math.sqrt(dx * dx + dy * dy);
                double reach = maxSpeed[i] * timeStep;
                double s = len > reach ? maxSpeed[i] / len : (len > 0 ? 1.0 / timeStep : 0.0);
                if (sideStep[i] == 0) {
                    prefVx[i] = dx * s;
                    prefVy[i] = dy * s;
                } else {
                    double cos = StrictMath.cos(sideStep[i]);
                    double sin = StrictMath.sin(sideStep[i]);
                    prefVx[i] = (dx * cos - dy * sin) * s;
                    prefVy[i] = (dx * sin + dy * cos) * s;
                }
            }
        }
        tree.build(x, y, count);
        for (int i = 0; i < count; i++) {
            computeNewVelocity(i);
        }
        for (int i = 0; i < count; i++) {
            vx[i] = newVx[i];
            vy[i] = newVy[i];
            x[i] += vx[i] * timeStep;
            y[i] += vy[i] * timeStep;
        }
    }

    private void computeNewVelocity(int a) {
        int n = tree.queryNeighbors(a, neighborDist * neighborDist, maxNeighbors, neighborIdx, neighborDistSq);
        double invTimeHorizon = 1.0 / timeHorizon;
        double ax = x[a];
        double ay = y[a];
        double avx = vx[a];
        double avy = vy[a];
        fixedLines = addWallLines(a);
        for (int k = 0; k < n; k++) {
            int o = neighborIdx[k];
            double relPx = x[o] - ax;
            double relPy = y[o] - ay;
            double relVx = avx - vx[o];
            double relVy = avy - vy[o];
            double distSq = relPx * relPx + relPy * relPy;
            double combinedRadius = radius[a] + radius[o];
            double combinedRadiusSq = combinedRadius * combinedRadius;
            double dirX;
            double dirY;
            double ux;
            double uy;
            if (distSq > combinedRadiusSq) {
                double wx = relVx - invTimeHorizon * relPx;
                double wy = relVy - invTimeHorizon * relPy;
                double wLengthSq = wx * wx + wy * wy;
                double dot1 = wx * relPx + wy * relPy;
                if (dot1 < 0.0 && dot1 * dot1 > combinedRadiusSq * wLengthSq) {
                    double wLength = Math.sqrt(wLengthSq);
                    double unitX = wx / wLength;
                    double unitY = wy / wLength;
                    dirX = unitY;
                    dirY = -unitX;
                    double s = combinedRadius * invTimeHorizon - wLength;
                    ux = s * unitX;
                    uy = s * unitY;
                } else {
                    double leg = Math.sqrt(distSq - combinedRadiusSq);
                    if (relPx * wy - relPy * wx > 0.0) {
                        dirX = (relPx * leg - relPy * combinedRadius) / distSq;
                        dirY = (relPx * combinedRadius + relPy * leg) / distSq;
                    } else {
                        dirX = -(relPx * leg + relPy * combinedRadius) / distSq;
                        dirY = -(-relPx * combinedRadius + relPy * leg) / distSq;
                    }
                    double dot2 = relVx * dirX + relVy * dirY;
                    ux = dot2 * dirX - relVx;
                    uy = dot2 * dirY - relVy;
                }
            } else {
                double invTimeStep = 1.0 / timeStep;
                double wx = relVx - invTimeStep * relPx;
                double wy = relVy - invTimeStep * relPy;
                double wLength = Math.sqrt(wx * wx + wy * wy);
                double unitX = wx / wLength;
                double unitY = wy / wLength;
                dirX = unitY;
                dirY = -unitX;
                double s = combinedRadius * invTimeStep - wLength;
                ux = s * unitX;
                uy = s * unitY;
            }
            int line = fixedLines + k;
            linePx[line] = avx + 0.5 * ux;
            linePy[line] = avy + 0.5 * uy;
            lineDx[line] = dirX;
            lineDy[line] = dirY;
        }
        int total = fixedLines + n;
        int fail = linearProgram2(linePx, linePy, lineDx, lineDy, total, maxSpeed[a], prefVx[a], prefVy[a], false);
        if (fail < total) {
            linearProgram3(total, fail, maxSpeed[a]);
        }
        newVx[a] = resultX;
        newVy[a] = resultY;
    }

    /** Halbebene je nahem Wandsegment: Annäherung höchstens so schnell, dass der Radius frei bleibt. */
    private int addWallLines(int a) {
        int lines = 0;
        for (int i = 0; i < walls.size(); i++) {
            double[] w = walls.get(i);
            double ex = w[2] - w[0];
            double ey = w[3] - w[1];
            double len = ex * ex + ey * ey;
            double t = len == 0 ? 0 : Math.clamp(((x[a] - w[0]) * ex + (y[a] - w[1]) * ey) / len, 0.0, 1.0);
            double nx = x[a] - w[0] - t * ex;
            double ny = y[a] - w[1] - t * ey;
            double d = Math.sqrt(nx * nx + ny * ny);
            double gap = d - radius[a];
            if (d < EPSILON || gap > maxSpeed[a] * timeHorizon) {
                continue;
            }
            nx /= d;
            ny /= d;
            double bound = gap >= 0 ? -gap / timeHorizon : -gap / timeStep;
            linePx[lines] = nx * bound;
            linePy[lines] = ny * bound;
            lineDx[lines] = ny;
            lineDy[lines] = -nx;
            lines++;
        }
        return lines;
    }

    private boolean linearProgram1(double[] px, double[] py, double[] dx, double[] dy, int lineNo, double r,
                                   double optX, double optY, boolean directionOpt) {
        double dot = px[lineNo] * dx[lineNo] + py[lineNo] * dy[lineNo];
        double disc = dot * dot + r * r - (px[lineNo] * px[lineNo] + py[lineNo] * py[lineNo]);
        if (disc < 0.0) {
            return false;
        }
        double sqrtDisc = Math.sqrt(disc);
        double tLeft = -dot - sqrtDisc;
        double tRight = -dot + sqrtDisc;
        for (int i = 0; i < lineNo; i++) {
            double denominator = dx[lineNo] * dy[i] - dy[lineNo] * dx[i];
            double numerator = dx[i] * (py[lineNo] - py[i]) - dy[i] * (px[lineNo] - px[i]);
            if (Math.abs(denominator) <= EPSILON) {
                if (numerator < 0.0) {
                    return false;
                }
                continue;
            }
            double t = numerator / denominator;
            if (denominator >= 0.0) {
                tRight = Math.min(tRight, t);
            } else {
                tLeft = Math.max(tLeft, t);
            }
            if (tLeft > tRight) {
                return false;
            }
        }
        double t;
        if (directionOpt) {
            t = optX * dx[lineNo] + optY * dy[lineNo] > 0.0 ? tRight : tLeft;
        } else {
            t = dx[lineNo] * (optX - px[lineNo]) + dy[lineNo] * (optY - py[lineNo]);
            t = Math.max(tLeft, Math.min(tRight, t));
        }
        resultX = px[lineNo] + t * dx[lineNo];
        resultY = py[lineNo] + t * dy[lineNo];
        return true;
    }

    private int linearProgram2(double[] px, double[] py, double[] dx, double[] dy, int n, double r, double optX,
                               double optY, boolean directionOpt) {
        if (directionOpt) {
            resultX = optX * r;
            resultY = optY * r;
        } else {
            double lenSq = optX * optX + optY * optY;
            if (lenSq > r * r) {
                double s = r / Math.sqrt(lenSq);
                resultX = optX * s;
                resultY = optY * s;
            } else {
                resultX = optX;
                resultY = optY;
            }
        }
        for (int i = 0; i < n; i++) {
            if (dx[i] * (py[i] - resultY) - dy[i] * (px[i] - resultX) > 0.0) {
                double tx = resultX;
                double ty = resultY;
                if (!linearProgram1(px, py, dx, dy, i, r, optX, optY, directionOpt)) {
                    resultX = tx;
                    resultY = ty;
                    return i;
                }
            }
        }
        return n;
    }

    private void linearProgram3(int n, int beginLine, double r) {
        double distance = 0.0;
        for (int i = beginLine; i < n; i++) {
            if (lineDx[i] * (linePy[i] - resultY) - lineDy[i] * (linePx[i] - resultX) > distance) {
                int m = Math.min(i, fixedLines);
                System.arraycopy(linePx, 0, projPx, 0, m);
                System.arraycopy(linePy, 0, projPy, 0, m);
                System.arraycopy(lineDx, 0, projDx, 0, m);
                System.arraycopy(lineDy, 0, projDy, 0, m);
                for (int j = m; j < i; j++) {
                    double determinant = lineDx[i] * lineDy[j] - lineDy[i] * lineDx[j];
                    if (Math.abs(determinant) <= EPSILON) {
                        if (lineDx[i] * lineDx[j] + lineDy[i] * lineDy[j] > 0.0) {
                            continue;
                        }
                        projPx[m] = 0.5 * (linePx[i] + linePx[j]);
                        projPy[m] = 0.5 * (linePy[i] + linePy[j]);
                    } else {
                        double s = (lineDx[j] * (linePy[i] - linePy[j]) - lineDy[j] * (linePx[i] - linePx[j]))
                                / determinant;
                        projPx[m] = linePx[i] + s * lineDx[i];
                        projPy[m] = linePy[i] + s * lineDy[i];
                    }
                    double ddx = lineDx[j] - lineDx[i];
                    double ddy = lineDy[j] - lineDy[i];
                    double len = Math.sqrt(ddx * ddx + ddy * ddy);
                    projDx[m] = ddx / len;
                    projDy[m] = ddy / len;
                    m++;
                }
                double tx = resultX;
                double ty = resultY;
                if (linearProgram2(projPx, projPy, projDx, projDy, m, r, -lineDy[i], lineDx[i], true) < m) {
                    resultX = tx;
                    resultY = ty;
                }
                distance = lineDx[i] * (linePy[i] - resultY) - lineDy[i] * (linePx[i] - resultX);
            }
        }
    }

    /**
     * Fügt ein statisches Wandsegment hinzu, etwa den Rand eines NavMeshes ({@code #4467}). Agenten dringen nicht
     * ein; diese Grenzen werden nie zugunsten anderer Agenten aufgeweicht.
     *
     * @param x1 Anfang x
     * @param y1 Anfang y
     * @param x2 Ende x
     * @param y2 Ende y
     */
    public void addWall(double x1, double y1, double x2, double y2) {
        walls.add(new double[] {x1, y1, x2, y2});
        int size = maxNeighbors + walls.size();
        linePx = new double[size];
        linePy = new double[size];
        lineDx = new double[size];
        lineDy = new double[size];
        projPx = new double[size];
        projPy = new double[size];
        projDx = new double[size];
        projDy = new double[size];
    }

    /**
     * Dreht die Wunschrichtung eines Agenten mit Ziel ({@code #4468}).
     *
     * @param agent   Agent
     * @param radians Winkel gegen den Uhrzeigersinn, {@code 0} = direkt
     */
    public void setSideStep(int agent, double radians) {
        sideStep[agent] = radians;
    }

    /**
     * Ob der Agent ein Ziel hat, das er noch nicht erreicht hat.
     *
     * @param agent Agent
     * @return Restweg zum Ziel, {@code 0} ohne Ziel
     */
    public double distanceToGoal(int agent) {
        return hasGoal[agent] ? Math.hypot(goalX[agent] - x[agent], goalY[agent] - y[agent]) : 0;
    }

    /**
     * Anteil der Geschwindigkeit in Richtung Ziel.
     *
     * @param agent Agent
     * @return Fortschritt in Einheiten je Sekunde
     */
    public double progressSpeed(int agent) {
        double d = distanceToGoal(agent);
        return d == 0 ? 0 : ((goalX[agent] - x[agent]) * vx[agent] + (goalY[agent] - y[agent]) * vy[agent]) / d;
    }

    /**
     * Höchstgeschwindigkeit.
     *
     * @param agent Agent
     * @return Geschwindigkeit
     */
    public double maxSpeed(int agent) {
        return maxSpeed[agent];
    }

    /**
     * Anzahl der Agenten.
     *
     * @return Agentenanzahl
     */
    public int agentCount() {
        return count;
    }

    /**
     * Position x.
     *
     * @param agent Agentenindex
     * @return x
     */
    public double x(int agent) {
        return x[agent];
    }

    /**
     * Position y.
     *
     * @param agent Agentenindex
     * @return y
     */
    public double y(int agent) {
        return y[agent];
    }

    /**
     * Geschwindigkeit x.
     *
     * @param agent Agentenindex
     * @return vx
     */
    public double velocityX(int agent) {
        return vx[agent];
    }

    /**
     * Geschwindigkeit y.
     *
     * @param agent Agentenindex
     * @return vy
     */
    public double velocityY(int agent) {
        return vy[agent];
    }

    /**
     * Radius.
     *
     * @param agent Agentenindex
     * @return Radius
     */
    public double radius(int agent) {
        return radius[agent];
    }
}
