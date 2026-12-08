package app.lethe;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Хранилище заметок: каждая заметка — обычный текстовый файл UTF-8
 * во внутренней памяти приложения (files/notes/<время создания>.txt).
 * Имя файла — момент создания в миллисекундах, он же показывается в списке.
 */
final class NoteStore {

    static final class Note {
        final long id;
        final long modified;
        final String text;

        Note(long id, long modified, String text) {
            this.id = id;
            this.modified = modified;
            this.text = text;
        }
    }

    private final File dir;

    NoteStore(Context context) {
        dir = new File(context.getFilesDir(), "notes");
    }

    private File file(long id) {
        return new File(dir, id + ".txt");
    }

    boolean exists(long id) {
        return file(id).isFile();
    }

    long modified(long id) {
        return file(id).lastModified();
    }

    String read(long id) throws IOException {
        return new String(Files.readAllBytes(file(id).toPath()), StandardCharsets.UTF_8);
    }

    /** Атомарная запись: сначала во временный файл, потом переименование. */
    boolean write(long id, String text) {
        Path tmp = null;
        try {
            Files.createDirectories(dir.toPath());
            tmp = Files.createTempFile(dir.toPath(), id + "-", ".tmp");
            try (FileOutputStream stream = new FileOutputStream(tmp.toFile())) {
                stream.write(text.getBytes(StandardCharsets.UTF_8));
                stream.getFD().sync();
            }
            Files.move(tmp, file(id).toPath(), StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            return false;
        } finally {
            if (tmp != null) {
                // A leftover temporary file is never treated as a note.
                //noinspection ResultOfMethodCallIgnored
                tmp.toFile().delete();
            }
        }
    }

    boolean delete(long id) {
        try {
            Files.deleteIfExists(file(id).toPath());
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Все заметки, новые сверху. */
    List<Note> list() {
        List<Note> notes = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files == null) return notes;
        for (File f : files) {
            String name = f.getName();
            if (!name.endsWith(".txt")) continue;
            long id;
            try {
                id = Long.parseLong(name.substring(0, name.length() - 4));
            } catch (NumberFormatException e) {
                continue;
            }
            String preview;
            try {
                preview = read(id);
            } catch (IOException e) {
                preview = null;
            }
            notes.add(new Note(id, f.lastModified(), preview));
        }
        Collections.sort(notes, (a, b) -> Long.compare(b.id, a.id));
        return notes;
    }
}
