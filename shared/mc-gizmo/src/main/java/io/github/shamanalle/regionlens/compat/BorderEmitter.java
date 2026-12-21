package io.github.shamanalle.regionlens.compat;

import io.github.shamanalle.regionlens.BorderGeometry;
import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.Vec3;

/** Emits region borders into Minecraft's per-tick Gizmos collector (MC 1.21.11 and 26.1 - 26.4.1). */
public final class BorderEmitter {
    private BorderEmitter() {
    }

    public static void onTick(Minecraft client, RegionController controller) {
        if (!controller.hasVisibleRegions() || client.player == null) return;
        try (Gizmos.TemporaryCollection ignored = client.collectPerTickGizmos()) {
            controller.emitVisible(client, new BorderGeometry.Sink() {
                @Override
                public void line(double x1, double y1, double z1,
                                 double x2, double y2, double z2, int argb, float width) {
                    var line = Gizmos.line(new Vec3(x1, y1, z1), new Vec3(x2, y2, z2), argb, width);
                    // In focus mode let terrain hide secondary edges and grid lines.
                    if (!RegionController.display.focusNearby || width >= 2.0f) line.setAlwaysOnTop();
                }

                @Override
                public void quad(double x1, double y1, double z1,
                                 double x2, double y2, double z2,
                                 double x3, double y3, double z3,
                                 double x4, double y4, double z4, int argb) {
                    Gizmos.rect(new Vec3(x1, y1, z1), new Vec3(x2, y2, z2),
                            new Vec3(x3, y3, z3), new Vec3(x4, y4, z4),
                            GizmoStyle.fill(argb));
                }

                @Override
                public void label(String text, double x, double y, double z, int c, float scale) {
                    Gizmos.billboardText(text, new Vec3(x, y - scale * 0.12, z),
                            TextGizmo.Style.forColorAndCentered(BorderGeometry.LABEL_SHADOW).withScale(scale))
                            .setAlwaysOnTop();
                    Gizmos.billboardText(text, new Vec3(x, y, z),
                            TextGizmo.Style.forColorAndCentered(c).withScale(scale))
                            .setAlwaysOnTop();
                }
            });
        }
    }
}
