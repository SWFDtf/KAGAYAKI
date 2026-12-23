package de.swfdtf.git;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1304}: Warnung vor build/, .trash/ und großen ungetrackten Binärdateien. */
class GitStagingGuardTest {

    @TempDir
    Path tmp;

    @Test
    void stagingGuard1304BlocksEightyMegabyteWavAndOffersGitignoreEntry() throws Exception {
        Path wav = tmp.resolve("sound.wav");
        try (RandomAccessFile raf = new RandomAccessFile(wav.toFile(), "rw")) {
            raf.setLength(80L * 1024 * 1024);
        }
        Files.createDirectories(tmp.resolve("build"));
        Files.writeString(tmp.resolve("build/out.class"), "x", StandardCharsets.UTF_8);
        Files.createDirectories(tmp.resolve(".trash"));
        Files.writeString(tmp.resolve(".trash/old.txt"), "y", StandardCharsets.UTF_8);
        Files.writeString(tmp.resolve("notes.txt"), "klein\n", StandardCharsets.UTF_8);

        List<GitStagingGuard.Finding> findings = GitStagingGuard.check(tmp,
                List.of("sound.wav", "build/out.class", ".trash/old.txt", "notes.txt"));
        assertEquals(3, findings.size());
        GitStagingGuard.Finding wavFinding = findings.get(0);
        assertEquals(GitStagingGuard.Reason.LARGE_BINARY, wavFinding.reason());
        assertEquals("sound.wav", wavFinding.gitignoreEntry());
        assertEquals("build/", findings.get(1).gitignoreEntry());
        assertEquals(".trash/", findings.get(2).gitignoreEntry());

        GitStagingGuard.addGitignoreEntry(tmp, wavFinding.gitignoreEntry());
        GitStagingGuard.addGitignoreEntry(tmp, wavFinding.gitignoreEntry());
        assertEquals("sound.wav\n", Files.readString(tmp.resolve(".gitignore")));
        assertTrue(GitStagingGuard.check(tmp, List.of("notes.txt")).isEmpty());
    }
}
