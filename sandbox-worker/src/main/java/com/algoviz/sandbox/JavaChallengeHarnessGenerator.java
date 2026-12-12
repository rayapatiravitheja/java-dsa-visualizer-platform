package com.algoviz.sandbox;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JavaChallengeHarnessGenerator {

    private static final Pattern SIGNATURE_PATTERN =
            Pattern.compile("^\\s*(?:public\\s+)?(?:static\\s+)?([A-Za-z0-9_<>,\\s\\[\\]]+?)\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\((.*)\\)\\s*;?\\s*$");

    public record MethodSpec(String returnType, String methodName, List<String> paramTypes) {}

    private JavaChallengeHarnessGenerator() {}

    public static MethodSpec parseSignature(String methodSignature) {
        if (methodSignature == null || methodSignature.isBlank()) {
            throw new IllegalArgumentException("Method signature cannot be blank");
        }
        Matcher m = SIGNATURE_PATTERN.matcher(methodSignature.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("Unsupported method signature: " + methodSignature);
        }
        String returnType = normalizeType(m.group(1));
        String methodName = m.group(2).trim();
        String rawParams = m.group(3).trim();
        List<String> paramTypes = new ArrayList<>();
        if (!rawParams.isEmpty()) {
            for (String param : splitTopLevelCommas(rawParams)) {
                paramTypes.add(extractParamType(param));
            }
        }
        return new MethodSpec(returnType, methodName, List.copyOf(paramTypes));
    }

    public static String encodeRunnerInput(String nonce, List<SandboxModels.SandboxTestSpec> specs) {
        StringBuilder sb = new StringBuilder();
        sb.append(nonce).append('\n');
        sb.append(specs.size()).append('\n');
        for (SandboxModels.SandboxTestSpec spec : specs) {
            String rawInput = spec.inputPayload() != null ? spec.inputPayload() : "";
            String b64 = Base64.getEncoder().encodeToString(rawInput.getBytes(StandardCharsets.UTF_8));
            sb.append(spec.ordinal()).append(':').append(b64).append('\n');
        }
        return sb.toString();
    }

    public static String generateRunnerSource(String methodSignature) {
        MethodSpec spec = parseSignature(methodSignature);
        StringBuilder parseArgs = new StringBuilder();
        StringBuilder argCallList = new StringBuilder();
        for (int i = 0; i < spec.paramTypes().size(); i++) {
            String type = spec.paramTypes().get(i);
            parseArgs.append("                    ")
                    .append(type)
                    .append(" arg")
                    .append(i)
                    .append(" = ")
                    .append(converterExpr(type, "__parts[" + i + "]"))
                    .append(";\n");
            if (i > 0) {
                argCallList.append(", ");
            }
            argCallList.append("arg").append(i);
        }

        String invocation;
        if ("void".equals(spec.returnType())) {
            String fallbackExpr = spec.paramTypes().isEmpty() ? "\"\"" : "arg0";
            invocation = "                    __target."
                    + spec.methodName()
                    + "("
                    + argCallList
                    + ");\n"
                    + "                    String __actual = __format("
                    + fallbackExpr
                    + ");\n";
        } else {
            invocation = "                    Object __res = __target."
                    + spec.methodName()
                    + "("
                    + argCallList
                    + ");\n"
                    + "                    String __actual = __format(__res);\n";
        }

        return """
                import java.io.*;
                import java.nio.charset.StandardCharsets;
                import java.util.*;

                public class _AlgoVizRunner {

                    public static void main(String[] args) throws Exception {
                        final PrintStream __realOut = System.out;
                        final BufferedReader __br = new BufferedReader(
                                new InputStreamReader(System.in, StandardCharsets.UTF_8));
                        final String __nonce = __br.readLine();
                        final String __countLine = __br.readLine();
                        if (__nonce == null || __countLine == null) {
                            return;
                        }
                        final int __count = Integer.parseInt(__countLine.trim());
                        final int[] __ordinals = new int[__count];
                        final String[] __inputs = new String[__count];
                        for (int i = 0; i < __count; i++) {
                            String __line = __br.readLine();
                            int __sep = __line.indexOf(':');
                            __ordinals[i] = Integer.parseInt(__line.substring(0, __sep));
                            byte[] __decoded = Base64.getDecoder().decode(__line.substring(__sep + 1));
                            __inputs[i] = new String(__decoded, StandardCharsets.UTF_8);
                        }

                        // Seal standard streams before instantiating untrusted user code
                        System.setIn(new ByteArrayInputStream(new byte[0]));
                        System.setOut(new PrintStream(OutputStream.nullOutputStream(), true, StandardCharsets.UTF_8));

                        for (int i = 0; i < __count; i++) {
                            try {
                                String[] __parts = __inputs[i].split("\\\\|", -1);
                                Solution __target = new Solution();
                %s%s                String __b64 = Base64.getEncoder()
                                        .encodeToString(__actual.getBytes(StandardCharsets.UTF_8));
                                __realOut.println("__AV_CASE__:" + __nonce + ":" + __ordinals[i] + ":OK:" + __b64);
                            } catch (Throwable __t) {
                                String __msg = __t.getClass().getSimpleName()
                                        + (__t.getMessage() != null ? ": " + __t.getMessage() : "");
                                String __b64 = Base64.getEncoder()
                                        .encodeToString(__msg.getBytes(StandardCharsets.UTF_8));
                                __realOut.println("__AV_CASE__:" + __nonce + ":" + __ordinals[i] + ":ERR:" + __b64);
                            }
                        }
                        __realOut.println("__AV_END__:" + __nonce);
                        __realOut.flush();
                    }

                    private static int[] __parseIntArray(String raw) {
                        String cleaned = __stripBrackets(raw);
                        if (cleaned.isEmpty()) {
                            return new int[0];
                        }
                        String[] tokens = cleaned.split(",");
                        int[] out = new int[tokens.length];
                        for (int i = 0; i < tokens.length; i++) {
                            out[i] = Integer.parseInt(tokens[i].trim());
                        }
                        return out;
                    }

                    private static long[] __parseLongArray(String raw) {
                        String cleaned = __stripBrackets(raw);
                        if (cleaned.isEmpty()) {
                            return new long[0];
                        }
                        String[] tokens = cleaned.split(",");
                        long[] out = new long[tokens.length];
                        for (int i = 0; i < tokens.length; i++) {
                            out[i] = Long.parseLong(tokens[i].trim());
                        }
                        return out;
                    }

                    private static String[] __parseStringArray(String raw) {
                        String cleaned = __stripBrackets(raw);
                        if (cleaned.isEmpty()) {
                            return new String[0];
                        }
                        String[] tokens = cleaned.split(",");
                        for (int i = 0; i < tokens.length; i++) {
                            tokens[i] = __unquote(tokens[i].trim());
                        }
                        return tokens;
                    }

                    private static List<Integer> __parseIntList(String raw) {
                        int[] arr = __parseIntArray(raw);
                        List<Integer> list = new ArrayList<>(arr.length);
                        for (int v : arr) {
                            list.add(v);
                        }
                        return list;
                    }

                    private static List<String> __parseStringList(String raw) {
                        return Arrays.asList(__parseStringArray(raw));
                    }

                    private static String __stripBrackets(String raw) {
                        String s = raw == null ? "" : raw.trim();
                        if (s.startsWith("[") && s.endsWith("]") && s.length() >= 2) {
                            s = s.substring(1, s.length() - 1).trim();
                        }
                        return s;
                    }

                    private static String __unquote(String s) {
                        if (s.length() >= 2 && s.startsWith("\\"") && s.endsWith("\\"")) {
                            return s.substring(1, s.length() - 1);
                        }
                        return s;
                    }

                    private static String __format(Object value) {
                        if (value == null) {
                            return "null";
                        }
                        if (value instanceof int[] a) {
                            return Arrays.toString(a).replace(" ", "");
                        }
                        if (value instanceof long[] a) {
                            return Arrays.toString(a).replace(" ", "");
                        }
                        if (value instanceof double[] a) {
                            return Arrays.toString(a).replace(" ", "");
                        }
                        if (value instanceof boolean[] a) {
                            return Arrays.toString(a).replace(" ", "");
                        }
                        if (value instanceof String[] a) {
                            return Arrays.toString(a).replace(", ", ",");
                        }
                        if (value instanceof Collection<?> c) {
                            StringBuilder sb = new StringBuilder("[");
                            boolean first = true;
                            for (Object item : c) {
                                if (!first) {
                                    sb.append(',');
                                }
                                sb.append(item instanceof Collection<?> ? __format(item) : String.valueOf(item));
                                first = false;
                            }
                            sb.append(']');
                            return sb.toString();
                        }
                        return String.valueOf(value);
                    }
                }
                """.formatted(parseArgs.toString(), invocation);
    }

    private static String converterExpr(String type, String expr) {
        return switch (type) {
            case "int" -> "Integer.parseInt(" + expr + ".trim())";
            case "long" -> "Long.parseLong(" + expr + ".trim())";
            case "double" -> "Double.parseDouble(" + expr + ".trim())";
            case "boolean" -> "Boolean.parseBoolean(" + expr + ".trim())";
            case "String" -> "__unquote(" + expr + ".trim())";
            case "int[]" -> "__parseIntArray(" + expr + ")";
            case "long[]" -> "__parseLongArray(" + expr + ")";
            case "String[]" -> "__parseStringArray(" + expr + ")";
            case "List<Integer>" -> "__parseIntList(" + expr + ")";
            case "List<String>" -> "__parseStringList(" + expr + ")";
            default -> throw new IllegalArgumentException("Unsupported parameter type in methodSignature: " + type);
        };
    }

    private static List<String> splitTopLevelCommas(String text) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '<') {
                depth++;
            } else if (c == '>' && depth > 0) {
                depth--;
            } else if (c == ',' && depth == 0) {
                parts.add(text.substring(start, i).trim());
                start = i + 1;
            }
        }
        parts.add(text.substring(start).trim());
        return parts;
    }

    private static String extractParamType(String paramDecl) {
        int lastSpace = paramDecl.lastIndexOf(' ');
        if (lastSpace <= 0) {
            throw new IllegalArgumentException("Invalid parameter declaration: " + paramDecl);
        }
        return normalizeType(paramDecl.substring(0, lastSpace));
    }

    private static String normalizeType(String raw) {
        return raw.trim().replaceAll("\\s+", "");
    }
}
