package com.example.examplemod.client.media;

import com.example.examplemod.client.Notice;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Screenshots and gameplay recordings saved beside the game. */
public final class MediaLibrary {
    private MediaLibrary() {
    }

    public static Path screenshots() {
        return FabricLoader.getInstance().getGameDir().resolve("screenshots");
    }

    public static Path recordings() {
        return FabricLoader.getInstance().getGameDir().resolve("triple-t-recordings");
    }

    public static List<Path> list() {
        List<Path> files = new ArrayList<>();
        collect(screenshots(), ".png", files);
        collect(recordings(), ".avi", files);
        files.sort(Comparator.comparingLong((Path path) -> {
            try {
                return Files.getLastModifiedTime(path).toMillis();
            } catch (IOException ignored) {
                return 0L;
            }
        }).reversed());
        return files;
    }

    private static long watchFrom;

    /** The next screenshot file that appears gets copied to the clipboard. */
    public static void watchForNewShot() {
        watchFrom = System.currentTimeMillis();
    }

    public static void tick() {
        if (watchFrom == 0L) {
            return;
        }
        Path newest = null;
        long newestTime = watchFrom - 300L;
        if (Files.isDirectory(screenshots())) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(screenshots(), "*.png")) {
                for (Path path : stream) {
                    long modified = Files.getLastModifiedTime(path).toMillis();
                    if (modified >= newestTime) {
                        newestTime = modified;
                        newest = path;
                    }
                }
            } catch (IOException ignored) {
            }
        }
        if (newest != null) {
            watchFrom = 0L;
            copyFile(newest);
            return;
        }
        if (System.currentTimeMillis() - watchFrom > 5000L) {
            watchFrom = 0L;
            say("Couldn't copy the screenshot");
        }
    }

    public static void copyFile(Path path) {
        Thread copier = new Thread(() -> {
            try {
                String file = path.toAbsolutePath().toString().replace("'", "''");
                String command = "Add-Type -AssemblyName System.Windows.Forms; "
                    + "Add-Type -AssemblyName System.Drawing; "
                    + "$image = [System.Drawing.Image]::FromFile('" + file + "'); "
                    + "$copy = New-Object System.Drawing.Bitmap $image; "
                    + "$image.Dispose(); "
                    + "[System.Windows.Forms.Clipboard]::SetDataObject($copy, $true)";
                Process process = new ProcessBuilder("powershell.exe", "-STA", "-NoProfile", "-NonInteractive", "-Command", command)
                    .redirectErrorStream(true)
                    .start();
                boolean finished = process.waitFor(8, TimeUnit.SECONDS);
                say(finished && process.exitValue() == 0 ? "Copied to clipboard" : "Couldn't copy the screenshot");
            } catch (Exception ignored) {
                say("Couldn't copy the screenshot");
            }
        }, "triple-t-clipboard");
        copier.setDaemon(true);
        copier.start();
    }

    public static void open(Path path) {
        try {
            if (!java.awt.Desktop.isDesktopSupported()) {
                say("Couldn't open that file");
                return;
            }
            java.awt.Desktop.getDesktop().open(path.toFile());
        } catch (IOException ignored) {
            say("Couldn't open that file");
        }
    }

    public static boolean isClip(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".avi");
    }

    private static void collect(Path folder, String extension, List<Path> into) {
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path path : stream) {
                if (Files.isRegularFile(path) && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension)) {
                    into.add(path);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private static void say(String text) {
        Notice.show(text);
    }

}
