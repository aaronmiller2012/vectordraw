package com.vectordraw.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;

/**
 * Which gallery project the workspace's working drawing belongs to.
 *
 * The working drawing is always current.vdraw (crash-safe autosave, unchanged since codec v5). When a project is open, each
 * save writes the same snapshot to current.vdraw and then to gallery/NAME.vdraw, and this pointer names NAME. The pointer and
 * the two drawings are separate files, so a crash can leave them out of step; {@link #resolve} therefore reopens a project only
 * when current.vdraw and the project file hold identical bytes, which every completed save guarantees. Anything else reopens
 * the drawing untitled, so no project can be overwritten with another project's artwork.
 */
public final class ProjectPointer {
    private ProjectPointer() {}
    public static final String FILE = "active-project", GALLERY = "gallery", EXTENSION = ".vdraw";

    /** The open project's file, or null for an untitled drawing (no pointer, invalid name, missing file, or unequal content). */
    public static File resolve(File workspace) {
        try {
            byte[] raw = read(new File(workspace, FILE));
            if (raw == null || raw.length > 256) return null;
            String name = new String(raw, StandardCharsets.UTF_8).trim();
            if (!WorkspaceBackup.validName(name)) return null;
            File project = new File(new File(workspace, GALLERY), name + EXTENSION);
            byte[] saved = read(project), current = read(new File(workspace, WorkspaceBackup.CURRENT));
            return saved != null && current != null && Arrays.equals(saved, current) ? project : null;
        } catch (IOException e) {
            return null;
        }
    }

    /** Record the open project (null: untitled). Written to a temporary file and moved into place. */
    public static void write(File workspace, String name) throws IOException {
        File target = new File(workspace, FILE);
        if (name == null) {
            Files.deleteIfExists(target.toPath());
            Files.deleteIfExists(new File(workspace, FILE + ".bak").toPath());
            return;
        }
        if (!WorkspaceBackup.validName(name)) throw new IllegalArgumentException("Invalid project name");
        File temp = new File(workspace, FILE + ".new");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(name.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Project name of a gallery file: its name without the extension. */
    public static String name(File project) {
        String n = project.getName();
        return n.endsWith(EXTENSION) ? n.substring(0, n.length() - EXTENSION.length()) : n;
    }

    /** No artwork and no reference image: replacing it loses nothing. */
    public static boolean blank(Document d) {
        if (d.reference != null) return false;
        for (Document.Layer l : d.layers) if (!l.shapes.isEmpty()) return false;
        return true;
    }

    /** First free "stem stamp", "stem stamp 2", ... in the gallery, counting files mid-write or with a backup as taken. */
    public static String unique(File gallery, String stem, String stamp) {
        String base = stem + " " + stamp, n = base;
        for (int k = 2; taken(new File(gallery, n + EXTENSION)); k++) n = base + " " + k;
        return n;
    }

    public static boolean taken(File project) {
        return project.exists() || new File(project.getPath() + ".bak").exists() || new File(project.getPath() + ".new").exists();
    }

    /** Contents as Android's AtomicFile would open them: a legacy backup, when present, is the last complete version. */
    private static byte[] read(File f) throws IOException {
        File backup = new File(f.getPath() + ".bak");
        File source = backup.exists() ? backup : f;
        if (!source.isFile()) return null;
        if (source.length() > WorkspaceBackup.MAX_ENTRY) throw new IOException("Project too large");
        return Files.readAllBytes(source.toPath());
    }
}
