package io.github.shamanalle.regionlens;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** 3D world renderer for MC 1.19.4 - 1.20.4 (JOML Matrix4f/Matrix3f + RenderType.lines/debugQuads + endVertex). */
public final class WorldBorderRenderer {
    private static final class Line {
        final float x1, y1, z1, x2, y2, z2;
        final int argb;
        Line(double x1, double y1, double z1, double x2, double y2, double z2, int argb) {
            this.x1 = (float) x1; this.y1 = (float) y1; this.z1 = (float) z1;
            this.x2 = (float) x2; this.y2 = (float) y2; this.z2 = (float) z2;
            this.argb = argb;
        }
    }

    private static final class Quad {
        final float x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4;
        final int argb;
        Quad(double x1, double y1, double z1, double x2, double y2, double z2,
             double x3, double y3, double z3, double x4, double y4, double z4, int argb) {
            this.x1 = (float) x1; this.y1 = (float) y1; this.z1 = (float) z1;
            this.x2 = (float) x2; this.y2 = (float) y2; this.z2 = (float) z2;
            this.x3 = (float) x3; this.y3 = (float) y3; this.z3 = (float) z3;
            this.x4 = (float) x4; this.y4 = (float) y4; this.z4 = (float) z4;
            this.argb = argb;
        }
    }

    private static final class Label {
        final String text;
        final double x, y, z;
        final int color;
        final float scale;
        Label(String text, double x, double y, double z, int color, float scale) {
            this.text = text; this.x = x; this.y = y; this.z = z; this.color = color; this.scale = scale;
        }
    }

    private WorldBorderRenderer() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, double camX, double camY, double camZ) {
        Minecraft client = Minecraft.getInstance();
        RegionController controller = RegionController.INSTANCE;
        if (!controller.hasVisibleRegions() || client.player == null || client.level == null) return;

        List<Line> thick = new ArrayList<>();
        List<Line> thin = new ArrayList<>();
        List<Quad> quads = new ArrayList<>();
        List<Label> labels = new ArrayList<>();

        controller.emitVisible(client, new BorderGeometry.Sink() {
            @Override
            public void line(double x1, double y1, double z1,
                             double x2, double y2, double z2, int argb, float width) {
                (width >= 2.0f ? thick : thin).add(new Line(x1, y1, z1, x2, y2, z2, argb));
            }

            @Override
            public void quad(double x1, double y1, double z1, double x2, double y2, double z2,
                             double x3, double y3, double z3, double x4, double y4, double z4, int argb) {
                quads.add(new Quad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, argb));
            }

            @Override
            public void label(String text, double x, double y, double z, int color, float scale) {
                labels.add(new Label(text, x, y, z, color, scale));
            }
        });

        if (thick.isEmpty() && thin.isEmpty() && quads.isEmpty() && labels.isEmpty()) return;

        MultiBufferSource.BufferSource batch = buffers instanceof MultiBufferSource.BufferSource
                ? (MultiBufferSource.BufferSource) buffers : null;

        pose.pushPose();
        pose.translate(-camX, -camY, -camZ);
        Matrix4f mat = pose.last().pose();
        Matrix3f norm = pose.last().normal();

        if (!quads.isEmpty()) {
            VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
            for (Quad q : quads) {
                int a = (q.argb >>> 24) & 0xFF, r = (q.argb >>> 16) & 0xFF, g = (q.argb >>> 8) & 0xFF, b = q.argb & 0xFF;
                vc.vertex(mat, q.x1, q.y1, q.z1).color(r, g, b, a).endVertex();
                vc.vertex(mat, q.x2, q.y2, q.z2).color(r, g, b, a).endVertex();
                vc.vertex(mat, q.x3, q.y3, q.z3).color(r, g, b, a).endVertex();
                vc.vertex(mat, q.x4, q.y4, q.z4).color(r, g, b, a).endVertex();
            }
            if (batch != null) batch.endBatch(RenderType.debugQuads());
        }

        if (!thin.isEmpty()) {
            RenderSystem.lineWidth(1.2f);
            emitLines(buffers.getBuffer(RenderType.lines()), mat, norm, thin);
            if (batch != null) batch.endBatch(RenderType.lines());
        }
        if (!thick.isEmpty()) {
            RenderSystem.lineWidth(2.5f);
            emitLines(buffers.getBuffer(RenderType.lines()), mat, norm, thick);
            if (batch != null) batch.endBatch(RenderType.lines());
        }
        RenderSystem.lineWidth(1.0f);
        pose.popPose();

        for (Label l : labels) {
            float textScale = l.scale * 0.0625f;
            DebugRenderer.renderFloatingText(pose, buffers, l.text, l.x, l.y - l.scale * 0.12, l.z,
                    BorderGeometry.LABEL_SHADOW, textScale, true, 0.0f, true);
            DebugRenderer.renderFloatingText(pose, buffers, l.text, l.x, l.y, l.z,
                    l.color, textScale, true, 0.0f, true);
        }
        if (batch != null && !labels.isEmpty()) batch.endBatch();
    }

    private static void emitLines(VertexConsumer vc, Matrix4f mat, Matrix3f norm, List<Line> list) {
        for (Line l : list) {
            float dx = l.x2 - l.x1, dy = l.y2 - l.y1, dz = l.z2 - l.z1;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1e-6f) continue;
            float nx = dx / len, ny = dy / len, nz = dz / len;
            int a = (l.argb >>> 24) & 0xFF, r = (l.argb >>> 16) & 0xFF, g = (l.argb >>> 8) & 0xFF, b = l.argb & 0xFF;
            vc.vertex(mat, l.x1, l.y1, l.z1).color(r, g, b, a).normal(norm, nx, ny, nz).endVertex();
            vc.vertex(mat, l.x2, l.y2, l.z2).color(r, g, b, a).normal(norm, nx, ny, nz).endVertex();
        }
    }
}
