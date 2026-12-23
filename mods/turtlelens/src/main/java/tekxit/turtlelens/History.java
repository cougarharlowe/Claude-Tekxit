package tekxit.turtlelens;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Map;

/**
 * world/turtlelens/history.jsonl: one line per job a turtle cleaned up (turtle, job type, area, start/end, blocks
 * done, how it ended, reason). Written before the turtle deletes its job files; this file is never deleted or cut.
 */
public final class History {
    private History() {
    }

    public static synchronized void add(Map<String, Object> line) {
        String text = LensFiles.COMPACT.toJson(line);
        if (text.length() > 2000) text = text.substring(0, 2000);
        try {
            File f = new File(LensFiles.root(), "history.jsonl");
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), (text + "\n").getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            TurtleLens.LOGGER.warn("Could not write the job history: {}", e.toString());
        }
    }
}
