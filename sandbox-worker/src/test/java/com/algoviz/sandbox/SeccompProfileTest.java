package com.algoviz.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SeccompProfileTest {

    @Test
    void customSeccompProfileAllowsJvm21AndDeniesDangerousSyscalls() throws Exception {
        Path profilePath = Path.of("docker", "seccomp-jvm21.json");
        assertTrue(Files.exists(profilePath), "Expected seccomp-jvm21.json at " + profilePath);

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(Files.readString(profilePath));

        assertEquals("SCMP_ACT_ERRNO", root.get("defaultAction").asText());

        Set<String> allowedSyscalls = new HashSet<>();
        boolean hasConditionalCloneAllow = false;
        boolean hasUnconditionalCloneAllow = false;
        boolean hasInvertedCloneDeny = false;

        for (JsonNode entry : root.get("syscalls")) {
            String action = entry.get("action").asText();
            JsonNode args = entry.get("args");
            Set<String> names = new HashSet<>();
            for (JsonNode name : entry.get("names")) {
                names.add(name.asText());
            }

            if ("SCMP_ACT_ALLOW".equals(action)) {
                allowedSyscalls.addAll(names);
                if (names.contains("clone")) {
                    if (args != null && args.isArray() && !args.isEmpty()) {
                        JsonNode arg0 = args.get(0);
                        if (arg0.get("index").asInt() == 0
                                && arg0.get("value").asLong() == 2114060288L
                                && arg0.get("valueTwo").asLong() == 0L
                                && "SCMP_CMP_MASKED_EQ".equals(arg0.get("op").asText())) {
                            hasConditionalCloneAllow = true;
                        }
                    } else {
                        hasUnconditionalCloneAllow = true;
                    }
                }
            } else if ("SCMP_ACT_ERRNO".equals(action)
                    && names.contains("clone")
                    && args != null
                    && args.isArray()
                    && !args.isEmpty()
                    && args.get(0).get("valueTwo").asLong() == 0L) {
                hasInvertedCloneDeny = true;
            }
        }

        // Essential JVM 21 execution, Alpine BusyBox sh fork, and timeout timer syscalls
        for (String required : Set.of(
                "read",
                "write",
                "openat",
                "close",
                "mmap",
                "mprotect",
                "futex",
                "execve",
                "exit_group",
                "getrandom",
                "clone",
                "fork",
                "vfork",
                "timer_create",
                "timer_settime",
                "timer_delete")) {
            assertTrue(allowedSyscalls.contains(required), "Missing required JVM/runtime syscall: " + required);
        }

        assertTrue(hasConditionalCloneAllow, "clone must be conditionally allowed only without namespace flags");
        assertFalse(hasUnconditionalCloneAllow, "clone must not be unconditionally allowed without flag masking");
        assertFalse(hasInvertedCloneDeny, "clone must not invert MASKED_EQ(0x7e020000, 0) into a normal-clone deny");

        // High-risk network, tracing, kernel module, mount, and escape syscalls must remain denied
        for (String dangerous : Set.of(
                "ptrace", "mount", "umount2", "kexec_load", "init_module", "finit_module",
                "bpf", "unshare", "setns", "pivot_root", "chroot", "socket", "connect", "bind", "listen", "accept",
                "userfaultfd", "perf_event_open", "open_by_handle_at", "keyctl", "add_key", "request_key", "reboot")) {
            assertFalse(allowedSyscalls.contains(dangerous), "Dangerous syscall must not be allowed: " + dangerous);
        }
    }
}
