package sk.x4yl0n.railcatenary.client;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.relauncher.ReflectionHelper;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;
import sk.x4yl0n.railcatenary.core.AnnouncementLibrary;

/** Poskladá prijaty OGG a prehra ho; naraz hra najviac jedno hlasenie. */
class AudioPlayer {

    private static final String SOURCE = "railcatenary_announcement";

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private int currentId, nextIndex;
    private File file;
    private float level = 1F;

    synchronized void chunk(int id, int index, int total, byte[] data, int volume) {
        level = Math.max(0, Math.min(volume, 100)) / 100F;
        if (index == 0) {
            buffer.reset();
            currentId = id;
            nextIndex = 0;
        }
        if (id != currentId || index != nextIndex || buffer.size() + data.length > AnnouncementLibrary.MAX_BYTES) {
            return;
        }
        buffer.write(data, 0, data.length);
        if (++nextIndex == total) play();
    }

    private void play() {
        try {
            SoundSystem system = system();
            stop();
            file = File.createTempFile("rc_announce", ".ogg");
            file.deleteOnExit();
            FileOutputStream out = new FileOutputStream(file);
            try {
                buffer.writeTo(out);
            } finally {
                out.close();
            }
            // hlasitost sa riadi posuvnikom "Jukebox/Note Blocks"
            system.newStreamingSource(true, SOURCE, file.toURI().toURL(), file.getName(), false, 0, 0, 0,
                SoundSystemConfig.ATTENUATION_NONE, 0);
            system.setVolume(SOURCE, Minecraft.getMinecraft().gameSettings.getSoundLevel(SoundCategory.RECORDS) * level);
            system.play(SOURCE);
        } catch (IOException e) {
            FMLLog.warning("[RailCatenary] Hlasenie sa neda prehrat: %s", e);
        } catch (RuntimeException e) {
            FMLLog.warning("[RailCatenary] Hlasenie sa neda prehrat: %s", e);
        }
    }

    synchronized void stop() {
        SoundSystem system = system();
        system.stop(SOURCE);
        system.removeSource(SOURCE);
        if (file != null) file.delete();
        file = null;
    }

    private static SoundSystem system() {
        SoundManager manager = ReflectionHelper.getPrivateValue(SoundHandler.class,
            Minecraft.getMinecraft().getSoundHandler(), "sndManager", "field_147694_f");
        return ReflectionHelper.getPrivateValue(SoundManager.class, manager, "sndSystem", "field_148620_e");
    }
}
