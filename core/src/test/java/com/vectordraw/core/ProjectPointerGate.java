package com.vectordraw.core;

import java.io.*;
import java.nio.file.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Open-project identity: a project reopens only when its file and the working drawing agree byte for byte. */
public final class ProjectPointerGate {
    private static int checks;
    private static void ok(boolean b, String what) { checks++; if (!b) throw new AssertionError(what); }

    private static void put(File f, Document d) throws IOException {
        f.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(f)) { Codec.write(d, out); }
    }

    public static void main(String[] args) throws Exception {
        File ws = Files.createTempDirectory("vd-pointer").toFile();
        try {
            File gallery = new File(ws, ProjectPointer.GALLERY), current = new File(ws, WorkspaceBackup.CURRENT);
            Document a = Document.fresh(false).shape(0, -1, Shape.poly(java.util.Arrays.asList(new V(1, 1), new V(9, 9)), false, 0xff000000, 0, .5));
            Document b = Document.fresh(true);
            File pa = new File(gallery, "Alpha.vdraw"), pb = new File(gallery, "Beta.vdraw");
            put(pa, a); put(pb, b); put(current, a);

            ok(ProjectPointer.resolve(ws) == null, "no pointer: untitled");
            ProjectPointer.write(ws, "Alpha");
            ok(pa.equals(ProjectPointer.resolve(ws)), "completed save reopens the project");
            ok(!new File(ws, ProjectPointer.FILE + ".new").exists(), "no temporary file left");

            // A crash after current.vdraw took new artwork but before the project file did: reopen untitled, touch nothing.
            put(current, a.shape(0, -1, Shape.poly(java.util.Arrays.asList(new V(2, 2), new V(3, 3)), false, 0xff000000, 0, .5)));
            ok(ProjectPointer.resolve(ws) == null, "unequal content reopens untitled");
            put(current, a);
            ok(pa.equals(ProjectPointer.resolve(ws)), "equal again");

            // A crash after switching the pointer to Beta but before current.vdraw took Beta's artwork.
            ProjectPointer.write(ws, "Beta");
            ok(ProjectPointer.resolve(ws) == null, "pointer ahead of the working drawing reopens untitled");
            put(current, b);
            ok(pb.equals(ProjectPointer.resolve(ws)), "switch completed");

            // AtomicFile legacy backup: the .bak is the last complete version of the working drawing.
            File bak = new File(current.getPath() + ".bak");
            put(bak, a);
            ok(ProjectPointer.resolve(ws) == null, "backup of other content wins over a partial base file");
            bak.delete();

            // Project deleted or renamed while open, and hostile pointer content.
            pb.delete();
            ok(ProjectPointer.resolve(ws) == null, "missing project: untitled");
            for (String bad : new String[]{"../current", "a/b", "", " ", "x\u0000y", new String(new char[61]).replace('\0', 'x')}) {
                Files.write(new File(ws, ProjectPointer.FILE).toPath(), bad.getBytes("UTF-8"));
                ok(ProjectPointer.resolve(ws) == null, "invalid pointer rejected: " + bad.length());
                boolean refused = false;
                try { ProjectPointer.write(ws, bad); } catch (IllegalArgumentException e) { refused = true; }
                ok(refused, "invalid name refused on write");
            }
            Files.write(new File(ws, ProjectPointer.FILE).toPath(), new byte[300]);
            ok(ProjectPointer.resolve(ws) == null, "oversized pointer rejected");

            ProjectPointer.write(ws, null);
            ok(!new File(ws, ProjectPointer.FILE).exists() && ProjectPointer.resolve(ws) == null, "cleared pointer: untitled");
            ProjectPointer.write(ws, null);
            ok(true, "clearing twice is harmless");

            ok(ProjectPointer.name(pa).equals("Alpha"), "name strips extension");
            ok(ProjectPointer.blank(Document.fresh(false)) && ProjectPointer.blank(Document.fresh(true)) && !ProjectPointer.blank(a), "blank drawing detection");
            String first = ProjectPointer.unique(gallery, "Drawing", "2026-12-18 1330");
            ok(first.equals("Drawing 2026-12-18 1330") && WorkspaceBackup.validName(first), "unique name is valid");
            put(new File(gallery, first + ".vdraw"), a);
            new File(gallery, "Drawing 2026-12-18 1330 2.vdraw.new").createNewFile();
            ok(ProjectPointer.unique(gallery, "Drawing", "2026-12-18 1330").equals("Drawing 2026-12-18 1330 3"), "names mid-write count as taken");
            System.out.println("PASS ProjectPointerGate: " + checks + " checks (reopen only on equal bytes, interrupted saves and switches, hostile pointers, unique names)");
        } finally {
            WorkspaceBackup.discard(ws);
        }
    }
}
