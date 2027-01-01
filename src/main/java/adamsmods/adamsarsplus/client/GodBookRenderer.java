package adamsmods.adamsarsplus.client;

import adamsmods.adamsarsplus.ConfigHandler;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

/** Slice the live book mesh so the same distortion follows both poses and every dye texture. */
public final class GodBookRenderer extends SoulBookRenderer {
    public GodBookRenderer() {
        super("god");
    }

    private static final int PERIOD_MS = 3700;
    private static final int BURST_MS = 320;
    private float seam, shift;

    @Override
    public void actuallyRender(PoseStack pose, SpellBook book, BakedGeoModel model, RenderType type,
                               MultiBufferSource buffers, VertexConsumer buffer, boolean rerender,
                               float partialTick, int light, int overlay, int color) {
        long now = Util.getMillis();
        int phase = (int) (now % PERIOD_MS);
        shift = 0;
        if (phase < BURST_MS && ConfigHandler.CLIENT_SPEC.isLoaded() && ConfigHandler.CLIENT.godBookGlitch.get()) {
            // One sample per draw keeps the cover, spine and pages synchronized.
            int seed = (int) (now / PERIOD_MS);
            seam = (3 + Math.floorMod(seed * 7, 6)) / 16f;
            float pulse = phase < 90 ? 1.4f : phase < 145 ? -0.55f : phase < 205 ? 0 : (BURST_MS - phase) / 65f;
            shift = ((seed & 1) == 0 ? pulse : -pulse) / 16f;
        }
        super.actuallyRender(pose, book, model, type, buffers, buffer, rerender, partialTick, light, overlay, color);
    }

    @Override
    public void createVerticesOfQuad(GeoQuad quad, Matrix4f matrix, Vector3f normal, VertexConsumer buffer,
                                     int light, int overlay, int color) {
        if (shift == 0 || quad.direction().getAxis().isVertical()) {
            super.createVerticesOfQuad(quad, matrix, normal, buffer, light, overlay, color);
            return;
        }
        GeoVertex[] v = quad.vertices();
        float low = Math.min(v[0].position().y, v[2].position().y);
        float high = Math.max(v[0].position().y, v[2].position().y);
        if (low >= seam || high <= seam + 4.5f / 16) {
            super.createVerticesOfQuad(quad, matrix, normal, buffer, light, overlay, color);
            return;
        }
        float end = seam + 1.5f / 16;
        float second = seam + 4f / 16;
        float edge = second + 0.5f / 16;
        strip(v, matrix, normal, buffer, light, overlay, color, low, seam, 0);
        strip(v, matrix, normal, buffer, LightTexture.FULL_BRIGHT, overlay, 0xffff1436, seam, end, -shift * .65f);
        strip(v, matrix, normal, buffer, light, overlay, color, seam, end, shift);
        strip(v, matrix, normal, buffer, light, overlay, color, end, second, 0);
        strip(v, matrix, normal, buffer, LightTexture.FULL_BRIGHT, overlay, 0xffff2842, second, edge, -shift);
        strip(v, matrix, normal, buffer, light, overlay, color, edge, high, 0);
    }

    private static void strip(GeoVertex[] vertices, Matrix4f matrix, Vector3f normal, VertexConsumer buffer,
                              int light, int overlay, int color, float bottom, float top, float offset) {
        for (int i = 0; i < 4; i++) {
            GeoVertex a = vertices[i];
            GeoVertex b = vertices[(i + 1) % 4];
            Vector3f p = a.position();
            if (b.position().y == p.y) b = vertices[(i + 3) % 4];
            float y = p.y < b.position().y ? bottom : top;
            float t = (y - p.y) / (b.position().y - p.y);
            float u = a.texU() + t * (b.texU() - a.texU());
            float v = a.texV() + t * (b.texV() - a.texV());
            buffer.addVertex(matrix, p.x + offset * .42f, y, p.z + offset)
                    .setColor(color).setUv(u, v).setOverlay(overlay).setLight(light)
                    .setNormal(normal.x, normal.y, normal.z);
        }
    }
}
