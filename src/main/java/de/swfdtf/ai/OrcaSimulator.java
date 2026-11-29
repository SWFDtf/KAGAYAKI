package de.swfdtf.ai;

import java.util.Arrays;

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
    private final double[] linePx;
    private final double[] linePy;
    private final double[] lineDx;
    private final double[] lineDy;
    private final double[] projPx;
    private final double[] projPy;
    private final double[] projDx;
    private final double[] projDy;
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
                prefVx[i] = dx * s;
                prefVy[i] = dy * s;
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
            linePx[k] = avx + 0.5 * ux;
            linePy[k] = avy + 0.5 * uy;
            lineDx[k] = dirX;
            lineDy[k] = dirY;
        }
        int fail = linearProgram2(linePx, linePy, lineDx, lineDy, n, maxSpeed[a], prefVx[a], prefVy[a], false);
        if (fail < n) {
            linearProgram3(n, fail, maxSpeed[a]);
        }
        newVx[a] = resultX;
        newVy[a] = resultY;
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
                int m = 0;
                for (int j = 0; j < i; j++) {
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
