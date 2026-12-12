package com.algoviz.sandbox;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DockerProcessRunner implements ContainerRunner {

    private static final Logger log = LoggerFactory.getLogger(DockerProcessRunner.class);
    private static final byte[] TRUNCATED_SUFFIX = "\n[output truncated]".getBytes(StandardCharsets.UTF_8);

    @Override
    public ExecutionOutcome execute(
            List<String> command, String containerName, String stdinData, long timeoutMs, int maxOutputBytes) {
        long startNanos = System.nanoTime();
        Process process = null;
        try {
            process = new ProcessBuilder(command).start();
            final InputStream stdoutStream = process.getInputStream();
            final InputStream stderrStream = process.getErrorStream();
            final ByteArrayOutputStream stdoutBuf = new ByteArrayOutputStream();
            final ByteArrayOutputStream stderrBuf = new ByteArrayOutputStream();

            Thread outReader = Thread.ofVirtual()
                    .name("sbx-out-" + containerName)
                    .start(() -> drainBounded(stdoutStream, stdoutBuf, maxOutputBytes));
            Thread errReader = Thread.ofVirtual()
                    .name("sbx-err-" + containerName)
                    .start(() -> drainBounded(stderrStream, stderrBuf, maxOutputBytes));

            try (OutputStream os = process.getOutputStream()) {
                if (stdinData != null && !stdinData.isEmpty()) {
                    os.write(stdinData.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
            } catch (IOException ignored) {
                // Container may exit quickly on compile errors before consuming all stdin
            }

            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            boolean timedOut = !finished;
            int exitCode = -1;
            if (timedOut) {
                forceRemoveContainer(containerName);
                process.destroyForcibly();
                process.waitFor(2, TimeUnit.SECONDS);
            } else {
                exitCode = process.exitValue();
            }

            outReader.join(2000);
            errReader.join(2000);
            long elapsedMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            return new ExecutionOutcome(
                    exitCode,
                    stdoutBuf.toString(StandardCharsets.UTF_8),
                    stderrBuf.toString(StandardCharsets.UTF_8),
                    timedOut,
                    elapsedMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            long elapsedMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            return new ExecutionOutcome(-1, "", "Execution interrupted.", false, elapsedMs);
        } catch (IOException ex) {
            long elapsedMs = Math.max(1L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            log.error("Docker container launch failed for {}: {}", containerName, ex.getMessage());
            return new ExecutionOutcome(-1, "", "Sandbox container failed to start: " + ex.getMessage(), false, elapsedMs);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            forceRemoveContainer(containerName);
        }
    }

    @Override
    public void forceRemoveContainer(String containerName) {
        try {
            Process cleanup = new ProcessBuilder(DockerCommandBuilder.buildForceRemoveCommand(containerName))
                    .redirectErrorStream(true)
                    .start();
            try (InputStream is = cleanup.getInputStream()) {
                is.readAllBytes();
            }
            cleanup.waitFor(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException ex) {
            log.debug("Container cleanup ignored for {}: {}", containerName, ex.getMessage());
        }
    }

    @Override
    public int sweepOrphanContainers() {
        int removed = 0;
        try {
            Process listProc = new ProcessBuilder(DockerCommandBuilder.buildListOrphansCommand())
                    .redirectErrorStream(true)
                    .start();
            String output;
            try (InputStream is = listProc.getInputStream()) {
                output = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
            listProc.waitFor(5, TimeUnit.SECONDS);
            for (String line : output.split("\\R")) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    forceRemoveContainer(trimmed);
                    removed++;
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException ex) {
            log.warn("Orphan container sweep skipped (Docker unavailable): {}", ex.getMessage());
        }
        return removed;
    }

    static void drainBounded(InputStream stream, ByteArrayOutputStream out, int maxBytes) {
        byte[] buffer = new byte[4096];
        int totalWritten = 0;
        boolean truncated = false;
        try {
            int read;
            while ((read = stream.read(buffer)) != -1) {
                if (totalWritten < maxBytes) {
                    int writable = Math.min(read, maxBytes - totalWritten);
                    out.write(buffer, 0, writable);
                    totalWritten += writable;
                    if (writable < read) {
                        truncated = true;
                    }
                } else {
                    truncated = true;
                }
            }
            if (truncated) {
                out.write(TRUNCATED_SUFFIX);
            }
        } catch (IOException ignored) {
            // Stream closed on container teardown
        }
    }
}
