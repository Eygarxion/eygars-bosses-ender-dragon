package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;

/**
 * The dead dragon's skin, repainted while it decays. No special shader: the corpse is drawn with the
 * ordinary entity render type and THIS texture, whose texels are changed on the CPU:
 *   first half  - the skin burns away from many spots at once (a glowing violet edge creeps over it),
 *                 what is under it is the bone atlas: bare wing fingers, ribs, empty eye sockets;
 *   second half - the bones crumble away the same way until nothing is left.
 */
public final class CorpseTexture {
    private static final ResourceLocation ID = EygarsEnderDragon.id("dynamic/dragon_corpse");
    private static final ResourceLocation SKIN = EygarsEnderDragon.id("textures/entity/ender_dragon.png");
    private static final ResourceLocation BONE = EygarsEnderDragon.id("textures/entity/ender_dragon_bone.png");
    private static final ResourceLocation ORDER = EygarsEnderDragon.id("textures/entity/ender_dragon_burn_order.png");
    private static final int STEPS = 160;

    private static int w, h;
    private static int[] skin, bone;       // ABGR
    private static byte[] order, order2;
    private static DynamicTexture tex;
    private static int lastStep = -1;
    private static boolean failed;

    private CorpseTexture() {}

    private static NativeImage read(ResourceLocation id) throws Exception {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(id)) {
            return NativeImage.read(in);
        }
    }

    private static boolean ensure() {
        if (tex != null) return true;
        if (failed) return false;
        try (NativeImage b = read(BONE); NativeImage o = read(ORDER); NativeImage s = read(SKIN)) {
            w = b.getWidth(); h = b.getHeight();
            int fx = s.getWidth() / w, fy = s.getHeight() / h;
            if (fx < 1 || fy < 1 || o.getWidth() != w || o.getHeight() != h) throw new IllegalStateException("corpse textures do not match");
            skin = new int[w * h]; bone = new int[w * h]; order = new byte[w * h]; order2 = new byte[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = y * w + x;
                    skin[i] = s.getPixelRGBA(x * fx, y * fy);
                    bone[i] = b.getPixelRGBA(x, y);
                    int ov = o.getPixelRGBA(x, y) & 0xFF;
                    order[i] = (byte) ov;
                    // the bones go in a different order than the skin did (same soft patches, shifted)
                    int o2 = (ov * 5 + 97) & 0xFF;
                    order2[i] = (byte) Math.max(8, Math.min(248, o2 < 128 ? o2 * 2 : (255 - o2) * 2));
                }
            }
            tex = new DynamicTexture(new NativeImage(w, h, false));
            Minecraft.getInstance().getTextureManager().register(ID, tex);
            lastStep = -1;
            EygarsEnderDragon.LOG.info("corpse decay texture ready ({}x{})", w, h);
            return true;
        } catch (Exception ex) {
            failed = true;
            EygarsEnderDragon.LOG.warn("corpse decay textures could not be loaded, the corpse will not decay visibly", ex);
            return false;
        }
    }

    /** resource reload / new world: build again next time */
    public static void reset() {
        failed = false;
        lastStep = -1;
    }

    private static int abgr(int r, int g, int b, int a) {
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    private static int shade(int c, float k) {
        int r = (int) ((c & 0xFF) * k), g = (int) (((c >> 8) & 0xFF) * k), b = (int) (((c >> 16) & 0xFF) * k);
        return (c & 0xFF000000) | (b << 16) | (g << 8) | r;
    }

    /** texture of the corpse at decay progress p (0..1), or null when unavailable */
    public static ResourceLocation at(float p) {
        if (!ensure()) return null;
        int step = Math.max(0, Math.min(STEPS, (int) (p * STEPS)));
        if (step != lastStep) {
            lastStep = step;
            paint(step / (float) STEPS);
            tex.upload();
        }
        return ID;
    }

    private static void paint(float p) {
        NativeImage img = tex.getPixels();
        if (img == null) return;
        boolean skinStage = p < 0.5f;
        // thresholds in 0..255 order units; run a little past the end so the last patches go too
        float a = skinStage ? p * 2f * 262f : 0, b = skinStage ? 0 : (p - 0.5f) * 2f * 262f;
        float rim = 11f;
        float char_ = 0.86f * (1f - 0.5f * Math.min(1f, p * 2f));       // the skin keeps blackening
        float ash = 1f - 0.4f * Math.max(0f, (p - 0.5f) * 2f);          // the bones grey
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                int out;
                if ((skin[i] >>> 24) == 0) {
                    out = 0;
                } else if (skinStage) {
                    float o = order[i] & 0xFF;
                    if (o > a + rim) out = shade(skin[i], char_);
                    else if (o > a) {
                        float k = (o - a) / rim;                                    // 0 at the burning edge
                        out = abgr((int) (255 - 95 * k), (int) (200 - 150 * k), 255, 255);   // white-violet -> deep purple
                    } else out = bone[i];
                } else {
                    float o = order2[i] & 0xFF;
                    if ((bone[i] >>> 24) == 0) out = 0;
                    else if (o > b + rim) out = shade(bone[i], ash);
                    else if (o > b) {
                        float k = (o - b) / rim;
                        out = abgr((int) (190 - 90 * k), (int) (120 - 70 * k), (int) (235 - 60 * k), 255);
                    } else out = 0;
                }
                img.setPixelRGBA(x, y, out);
            }
        }
    }
}
