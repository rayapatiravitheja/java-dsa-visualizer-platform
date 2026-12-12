package com.algoviz.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class DockerProcessRunnerTest {

    @Test
    void capsFloodedStdoutToMaxOutputBytesAndMarksTruncated() {
        String flood = "A".repeat(200);
        ByteArrayInputStream in = new ByteArrayInputStream(flood.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        DockerProcessRunner.drainBounded(in, out, 64);

        String result = out.toString(StandardCharsets.UTF_8);
        assertTrue(result.startsWith("A".repeat(64)));
        assertTrue(result.endsWith("[output truncated]"));
        assertEquals(64 + "\n[output truncated]".length(), out.size());
    }
}
