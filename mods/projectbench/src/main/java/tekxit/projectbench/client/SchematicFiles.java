package tekxit.projectbench.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.text.TextComponentString;
import tekxit.projectbench.ProjectBench;
import tekxit.projectbench.network.PacketUpload;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;

/** The player's own schematics folder (.minecraft/schematics, the same one Schematica uses). */
public final class SchematicFiles {

    private SchematicFiles() {
    }

    public static File folder() {
        File dir = new File(Minecraft.getMinecraft().gameDir, "schematics");
        if (!dir.isDirectory()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static boolean isSchematic(File f) {
        String n = f.getName().toLowerCase();
        return f.isFile() && (n.endsWith(".schematic") || n.endsWith(".nbt") || n.endsWith(".pbs"));
    }

    private static void say(String text) {
        if (Minecraft.getMinecraft().player != null) {
            Minecraft.getMinecraft().player.sendMessage(new TextComponentString(text));
        }
    }

    /** Send a file to the server, where it becomes a plan and shows in the world. */
    public static void upload(File f) {
        try {
            byte[] bytes = Files.readAllBytes(f.toPath());
            String name = f.getName().replaceFirst("\\.(schematic|nbt|pbs)$", "");
            int total = Math.max(1, (bytes.length + PacketUpload.PART_SIZE - 1) / PacketUpload.PART_SIZE);
            if (total > PacketUpload.MAX_PARTS) {
                say("That file is too big to send (" + bytes.length / 1024 + " KB)");
                return;
            }
            for (int i = 0; i < total; i++) {
                int from = i * PacketUpload.PART_SIZE;
                int to = Math.min(bytes.length, from + PacketUpload.PART_SIZE);
                ProjectBench.NETWORK.sendToServer(new PacketUpload(name, i, total, Arrays.copyOfRange(bytes, from, to)));
            }
            say("Sending " + f.getName() + "...");
        } catch (IOException e) {
            say("Could not read " + f.getName() + ": " + e.getMessage());
        }
    }

    /** A plan the server sent us: save it as NAME.schematic (NAME-2.schematic... if it exists). */
    public static void saveDownload(String rawName, byte[] data) {
        String name = rawName.replaceAll("[^A-Za-z0-9 _.\\-]", "_");
        File f = new File(folder(), name + ".schematic");
        for (int i = 2; f.exists(); i++) {
            f = new File(folder(), name + "-" + i + ".schematic");
        }
        try {
            Files.write(f.toPath(), data);
            say("Saved " + f.getName() + " in your schematics folder");
        } catch (IOException e) {
            say("Could not save " + f.getName() + ": " + e.getMessage());
        }
    }
}
