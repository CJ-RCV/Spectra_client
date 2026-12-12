package com.profps.client.ui.spectra;

import com.profps.ProFPS;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.jcodec.api.FrameGrab;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.io.SeekableByteChannel;
import org.jcodec.common.model.Picture;
import org.jcodec.common.model.ColorSpace;
import org.jcodec.scale.ColorUtil;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class VideoBackdrop {
    private static final Identifier ID = Identifier.of(ProFPS.MOD_ID, "video_backdrop");
    private static final ArrayBlockingQueue<NativeImage> NEXT = new ArrayBlockingQueue<>(12);
    private static final long FRAME_NS = 1_000_000_000L / 60;
    private static long nextFrame;
    private static boolean primed;
    private static volatile long lastDraw;
    private static volatile boolean running, unavailable;
    private static NativeImageBackedTexture texture;
    private static int w, h;
    private VideoBackdrop() {}

    private static synchronized void start() {
        if (running || unavailable) return;
        running = true;
        Thread thread = new Thread(VideoBackdrop::decode, "Spectra background decoder");
        thread.setDaemon(true);
        thread.start();
    }

    private static void decode() {
        Path file = null;
        try (InputStream in = VideoBackdrop.class.getResourceAsStream("/assets/profps/video/background.mp4")) {
            if (in == null) throw new IllegalStateException("Missing background");
            file = Files.createTempFile("spectra-video-", ".mp4");
            Files.copy(in, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            try (SeekableByteChannel channel = NIOUtils.readableChannel(file.toFile())) {
                FrameGrab grab = FrameGrab.createFrameGrab(channel);
                while (System.nanoTime() - lastDraw < 2_000_000_000L) {
                    Picture source = grab.getNativeFrame();
                    if (source == null) {
                        grab.seekToFramePrecise(0);
                        continue;
                    }
                    Picture rgb = Picture.create(source.getCroppedWidth(), source.getCroppedHeight(), ColorSpace.RGB);
                    Picture cropped = source.cropped();
                    ColorUtil.getTransform(cropped.getColor(), ColorSpace.RGB).transform(cropped, rgb);
                    int fw = rgb.getWidth(), fh = rgb.getHeight();
                    byte[] pixels = rgb.getPlaneData(0);
                    NativeImage image = new NativeImage(fw, fh, false);
                    for (int y=0; y<fh; y++) for (int x=0; x<fw; x++) {
                        int i=(y*fw+x)*3;
                        image.setColorArgb(x,y,0xFF000000 | ((pixels[i]+128)<<16) | ((pixels[i+1]+128)<<8) | (pixels[i+2]+128));
                    }
                    boolean queued = false;
                    try {
                        while (System.nanoTime() - lastDraw < 2_000_000_000L && !queued)
                            queued = NEXT.offer(image, 50, TimeUnit.MILLISECONDS);
                    } finally {
                        if (!queued) image.close();
                    }
                }
            }
        } catch (Exception e) {
            unavailable = true;
            ProFPS.LOGGER.warn("Spectra video unavailable", e);
        } finally {
            if (file != null) try { Files.deleteIfExists(file); } catch (Exception ignored) {}
            NativeImage pending;
            while ((pending = NEXT.poll()) != null) pending.close();
            running = false;
        }
    }

    public static boolean draw(DrawContext ctx, int width, int height) {
        if (unavailable || width <= 0 || height <= 0) return false;
        long now = System.nanoTime();
        if (now - lastDraw > 2_000_000_000L) {
            primed = false;
            nextFrame = 0;
        }
        lastDraw = now;
        start();
        if (!primed && NEXT.size() >= 6) {
            primed = true;
            nextFrame = now;
        }
        NativeImage image = null;
        if (primed && now >= nextFrame) {
            image = NEXT.poll();
            if (image == null) {
                primed = false;
            } else {
                int skip = (int)Math.min(3, (now-nextFrame)/FRAME_NS);
                while (skip-- > 0 && NEXT.size() > 1) {
                    NativeImage newer = NEXT.poll();
                    if (newer == null) break;
                    image.close();
                    image = newer;
                }
                nextFrame += FRAME_NS * (1 + Math.min(3, (now-nextFrame)/FRAME_NS));
                if (nextFrame < now-FRAME_NS) nextFrame = now+FRAME_NS;
            }
        }
        if (image != null) {
            w = image.getWidth();
            h = image.getHeight();
            if (texture == null) {
                texture = new NativeImageBackedTexture(() -> "Spectra video", image);
                MinecraftClient.getInstance().getTextureManager().registerTexture(ID, texture);
            } else texture.setImage(image);
            texture.upload();
        }
        if (texture == null) return false;
        double scale = Math.max((double)width/w, (double)height/h);
        int dw=(int)Math.ceil(w*scale), dh=(int)Math.ceil(h*scale);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ID, (width-dw)/2, (height-dh)/2, 0f, 0f, dw, dh, w, h, w, h, 0xFFFFFFFF);
        ctx.fill(0,0,width,height,0x330A1325);
        return true;
    }
}
