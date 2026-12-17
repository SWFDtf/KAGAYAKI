package de.swfdtf.xr;

/**
 * Wirkung der Komforteinstellungen in einem Frame ({@code #6031}).
 *
 * @param rig wirksame Pose der künstlichen Kamera
 * @param apertureDegrees sichtbarer halber Öffnungswinkel der Vignette ({@link XrComfort#OPEN_DEGREES} = offen)
 */
public record XrComfortFrame(XrPose rig, float apertureDegrees) {
}
