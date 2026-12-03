package dev.w00t.argonium.config.tuner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.w00t.argonium.W00tMod;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class ConfigFormatEditors {
    private static final Gson PRETTY_GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    @FunctionalInterface
    public interface LineTransform {
        int transform(List<String> inputLines, List<String> outputLines);
    }

    private ConfigFormatEditors() {}

    public static void ensureBackup(Path path) throws IOException {
        Path bak = path.resolveSibling(path.getFileName().toString() + ".w00t.bak");
        if (!Files.exists(bak) && Files.exists(path)) {
            Files.copy(path, bak, StandardCopyOption.COPY_ATTRIBUTES);
        }
    }

    public static TuneOutcome editLines(Path path, String label, LineTransform transform) {
        if (!Files.isRegularFile(path)) {
            return TuneOutcome.notFound();
        }
        String raw;
        try {
            raw = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to read {}", path, e);
            return TuneOutcome.foundUnchanged();
        }
        String lineSep = raw.contains("\r\n") ? "\r\n" : "\n";
        boolean trailingNewline = raw.endsWith("\n");
        String[] lines = raw.split("\\r?\\n", -1);
        int limit = trailingNewline && lines.length > 0 && lines[lines.length - 1].isEmpty()
                ? lines.length - 1
                : lines.length;

        List<String> input = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) {
            input.add(lines[i]);
        }
        List<String> output = new ArrayList<>(limit + 4);
        int changed = transform.transform(input, output);
        if (changed > 0 && writeLinesWithBackup(path, output, lineSep, trailingNewline)) {
            return TuneOutcome.of(label, changed);
        }
        return TuneOutcome.foundUnchanged();
    }

    private static boolean writeLinesWithBackup(Path path, List<String> lines, String lineSep, boolean trailingNewline) {
        try {
            ensureBackup(path);
            String joined = String.join(lineSep, lines) + (trailingNewline ? lineSep : "");
            Files.writeString(path, joined, StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to write config {}", path, e);
            return false;
        }
    }

    public static TuneOutcome editJson(Path path, String label, Function<JsonObject, Integer> mutator) {
        if (!Files.isRegularFile(path)) {
            return TuneOutcome.notFound();
        }
        JsonObject root;
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(raw);
            if (parsed == null || !parsed.isJsonObject()) {
                return TuneOutcome.foundUnchanged();
            }
            root = parsed.getAsJsonObject();
        } catch (Exception e) {
            W00tMod.LOGGER.warn("[Argonium] Failed to parse JSON config {}", path, e);
            return TuneOutcome.foundUnchanged();
        }

        int changed = mutator.apply(root);
        if (changed > 0) {
            try {
                ensureBackup(path);
                Files.writeString(path, PRETTY_GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
                return TuneOutcome.of(label, changed);
            } catch (IOException e) {
                W00tMod.LOGGER.warn("[Argonium] Failed to write JSON config {}", path, e);
            }
        }
        return TuneOutcome.foundUnchanged();
    }

    public static JsonObject resolveObject(JsonObject root, String dotPath) {
        if (root == null) {
            return null;
        }
        if (dotPath == null || dotPath.isEmpty()) {
            return root;
        }
        JsonObject cur = root;
        int start = 0;
        while (start <= dotPath.length()) {
            int dot = dotPath.indexOf('.', start);
            String seg = dot < 0 ? dotPath.substring(start) : dotPath.substring(start, dot);
            JsonElement next = cur.get(seg);
            if (next == null || !next.isJsonObject()) {
                return null;
            }
            cur = next.getAsJsonObject();
            if (dot < 0) {
                break;
            }
            start = dot + 1;
        }
        return cur;
    }

    public static int setBoolIfPresent(JsonObject obj, String key, boolean desired) {
        if (obj == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonPrimitive() || !cur.getAsJsonPrimitive().isBoolean()) {
            return 0;
        }
        if (cur.getAsBoolean() == desired) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    public static int setBoolOrAdd(JsonObject obj, String key, boolean desired) {
        if (obj == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur != null && cur.isJsonPrimitive() && cur.getAsJsonPrimitive().isBoolean()
                && cur.getAsBoolean() == desired) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    public static int setIntIfPresent(JsonObject obj, String key, int desired) {
        if (obj == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonPrimitive() || !cur.getAsJsonPrimitive().isNumber()) {
            return 0;
        }
        if (cur.getAsInt() == desired) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    public static int setIntOrAdd(JsonObject obj, String key, int desired) {
        if (obj == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur != null && cur.isJsonPrimitive() && cur.getAsJsonPrimitive().isNumber() && cur.getAsInt() == desired) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    public static int setIntCappedIfPresent(JsonObject obj, String key, int maxAllowed) {
        if (obj == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonPrimitive() || !cur.getAsJsonPrimitive().isNumber()) {
            return 0;
        }
        if (cur.getAsInt() <= maxAllowed) {
            return 0;
        }
        obj.addProperty(key, maxAllowed);
        return 1;
    }

    public static int setDoubleIfPresent(JsonObject obj, String key, double desired) {
        if (obj == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonPrimitive() || !cur.getAsJsonPrimitive().isNumber()) {
            return 0;
        }
        if (Math.abs(cur.getAsDouble() - desired) <= 1e-9) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    public static int setStringIfPresent(JsonObject obj, String key, String desired) {
        if (obj == null || desired == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonPrimitive() || !cur.getAsJsonPrimitive().isString()) {
            return 0;
        }
        if (desired.equals(cur.getAsString())) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    public static int setStringOrAdd(JsonObject obj, String key, String desired) {
        if (obj == null || desired == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur != null && cur.isJsonPrimitive() && cur.getAsJsonPrimitive().isString()
                && desired.equals(cur.getAsString())) {
            return 0;
        }
        obj.addProperty(key, desired);
        return 1;
    }

    public static int ensureStringArrayContains(JsonObject obj, String key, List<String> required) {
        if (obj == null || required == null) {
            return 0;
        }
        JsonElement cur = obj.get(key);
        if (cur == null || !cur.isJsonArray()) {
            return 0;
        }
        JsonArray arr = cur.getAsJsonArray();
        int added = 0;
        for (String entry : required) {
            boolean found = false;
            for (JsonElement elem : arr) {
                if (elem.isJsonPrimitive() && elem.getAsJsonPrimitive().isString()
                        && entry.equals(elem.getAsString())) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                arr.add(entry);
                added++;
            }
        }
        return added;
    }

    public static int setPathBoolIfPresent(JsonObject root, String dotPath, boolean desired) {
        int lastDot = dotPath.lastIndexOf('.');
        String parentPath = lastDot < 0 ? "" : dotPath.substring(0, lastDot);
        String key = lastDot < 0 ? dotPath : dotPath.substring(lastDot + 1);
        return setBoolIfPresent(resolveObject(root, parentPath), key, desired);
    }

    public static int setPathIntIfPresent(JsonObject root, String dotPath, int desired) {
        int lastDot = dotPath.lastIndexOf('.');
        String parentPath = lastDot < 0 ? "" : dotPath.substring(0, lastDot);
        String key = lastDot < 0 ? dotPath : dotPath.substring(lastDot + 1);
        return setIntIfPresent(resolveObject(root, parentPath), key, desired);
    }

    public static int setPathIntOrAdd(JsonObject root, String dotPath, int desired) {
        int lastDot = dotPath.lastIndexOf('.');
        String parentPath = lastDot < 0 ? "" : dotPath.substring(0, lastDot);
        String key = lastDot < 0 ? dotPath : dotPath.substring(lastDot + 1);
        return setIntOrAdd(resolveObject(root, parentPath), key, desired);
    }

    public static int setPathDoubleIfPresent(JsonObject root, String dotPath, double desired) {
        int lastDot = dotPath.lastIndexOf('.');
        String parentPath = lastDot < 0 ? "" : dotPath.substring(0, lastDot);
        String key = lastDot < 0 ? dotPath : dotPath.substring(lastDot + 1);
        return setDoubleIfPresent(resolveObject(root, parentPath), key, desired);
    }

    public static int setPathStringIfPresent(JsonObject root, String dotPath, String desired) {
        int lastDot = dotPath.lastIndexOf('.');
        String parentPath = lastDot < 0 ? "" : dotPath.substring(0, lastDot);
        String key = lastDot < 0 ? dotPath : dotPath.substring(lastDot + 1);
        return setStringIfPresent(resolveObject(root, parentPath), key, desired);
    }

    public static int setPathStringOrAdd(JsonObject root, String dotPath, String desired) {
        int lastDot = dotPath.lastIndexOf('.');
        String parentPath = lastDot < 0 ? "" : dotPath.substring(0, lastDot);
        String key = lastDot < 0 ? dotPath : dotPath.substring(lastDot + 1);
        return setStringOrAdd(resolveObject(root, parentPath), key, desired);
    }

    public static TuneOutcome editJson5(Path path, String label, Map<String, String> dottedKeyToLiteral) {
        return editLines(path, label, (input, output) -> {
            Deque<String> scopeStack = new ArrayDeque<>();
            boolean inBlockComment = false;
            String pendingKey = null;
            int changed = 0;

            for (String line : input) {
                String currentLine = line;
                int len = line.length();
                int i = 0;
                int firstCodeChar = -1;
                int colonIdx = -1;
                String candidateKey = null;
                List<Integer> bracePositions = new ArrayList<>(2);

                while (i < len) {
                    char c = line.charAt(i);
                    if (inBlockComment) {
                        if (c == '*' && i + 1 < len && line.charAt(i + 1) == '/') {
                            inBlockComment = false;
                            i += 2;
                            continue;
                        }
                        i++;
                        continue;
                    }
                    if (c == '/' && i + 1 < len) {
                        char next = line.charAt(i + 1);
                        if (next == '/') {
                            break;
                        }
                        if (next == '*') {
                            inBlockComment = true;
                            i += 2;
                            continue;
                        }
                    }
                    if (c == '"' || c == '\'') {
                        if (firstCodeChar < 0) {
                            firstCodeChar = i;
                        }
                        i = skipQuoted(line, i, c);
                        continue;
                    }
                    if (!Character.isWhitespace(c) && firstCodeChar < 0) {
                        firstCodeChar = i;
                    }
                    if (c == ':' && colonIdx < 0 && firstCodeChar >= 0) {
                        String rawKey = line.substring(firstCodeChar, i).trim();
                        String unquoted = unquoteAny(rawKey);
                        if (!unquoted.isEmpty() && !unquoted.contains("{") && !unquoted.contains("}")
                                && !unquoted.contains("[") && !unquoted.contains("]")) {
                            colonIdx = i;
                            candidateKey = unquoted;
                        }
                    }
                    if (c == '{' || c == '}' || c == '[' || c == ']') {
                        bracePositions.add(i);
                    }
                    i++;
                }

                if (colonIdx >= 0 && candidateKey != null) {
                    ValueSlice slice = findJson5ValueSlice(line, colonIdx + 1);
                    if (slice != null) {
                        String val = line.substring(slice.start(), slice.end());
                        if (!val.startsWith("{") && !val.startsWith("[") && !val.isEmpty()) {
                            String prefix = joinScope(scopeStack);
                            String fullKey = prefix.isEmpty() ? candidateKey : prefix + "." + candidateKey;
                            String desired = dottedKeyToLiteral.get(fullKey);
                            if (desired != null && !desired.equals(val)) {
                                currentLine = line.substring(0, slice.start()) + desired + line.substring(slice.end());
                                changed++;
                            }
                            pendingKey = null;
                        } else {
                            pendingKey = candidateKey;
                        }
                    } else {
                        pendingKey = candidateKey;
                    }
                } else if (firstCodeChar >= 0) {
                    char fc = line.charAt(firstCodeChar);
                    if (fc != '{') {
                        pendingKey = null;
                    }
                }

                for (int idx : bracePositions) {
                    char bc = line.charAt(idx);
                    if (bc == '{') {
                        scopeStack.push(pendingKey != null ? pendingKey : "");
                        pendingKey = null;
                    } else if (bc == '[') {
                        scopeStack.push("");
                        pendingKey = null;
                    } else if (bc == '}' || bc == ']') {
                        if (!scopeStack.isEmpty()) {
                            scopeStack.pop();
                        }
                        pendingKey = null;
                    }
                }

                output.add(currentLine);
            }
            return changed;
        });
    }

    private record ValueSlice(int start, int end) {}

    private static ValueSlice findJson5ValueSlice(String line, int fromIdx) {
        int len = line.length();
        int i = fromIdx;
        while (i < len && Character.isWhitespace(line.charAt(i))) {
            i++;
        }
        if (i >= len) {
            return null;
        }
        if (line.charAt(i) == '/' && i + 1 < len && (line.charAt(i + 1) == '/' || line.charAt(i + 1) == '*')) {
            return null;
        }
        int start = i;
        int end = i;
        while (i < len) {
            char c = line.charAt(i);
            if (c == '"' || c == '\'') {
                i = skipQuoted(line, i, c);
                end = i;
                continue;
            }
            if (c == ',' || c == '}' || c == ']') {
                break;
            }
            if (c == '/' && i + 1 < len && (line.charAt(i + 1) == '/' || line.charAt(i + 1) == '*')) {
                break;
            }
            if (!Character.isWhitespace(c)) {
                end = i + 1;
            }
            i++;
        }
        if (end <= start) {
            return null;
        }
        return new ValueSlice(start, end);
    }

    private static int skipQuoted(String s, int startIdx, char quote) {
        int i = startIdx + 1;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\') {
                i += 2;
                continue;
            }
            if (c == quote) {
                return i + 1;
            }
            i++;
        }
        return s.length();
    }

    private static String unquoteAny(String s) {
        if (s.length() >= 2) {
            char first = s.charAt(0);
            char last = s.charAt(s.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return s.substring(1, s.length() - 1);
            }
        }
        return s;
    }

    private static String joinScope(Deque<String> scopeStack) {
        if (scopeStack.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>(scopeStack.size());
        var it = scopeStack.descendingIterator();
        while (it.hasNext()) {
            String part = it.next();
            if (!part.isEmpty()) {
                parts.add(part);
            }
        }
        return String.join(".", parts);
    }

    public static TuneOutcome editToml(Path path, String label, Map<String, Map<String, String>> sectionToKeys) {
        return editLines(path, label, (input, output) -> {
            String currentSection = "";
            int changed = 0;

            for (String line : input) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    output.add(line);
                    continue;
                }
                if (trimmed.startsWith("[") && trimmed.endsWith("]") && !trimmed.contains("=")) {
                    String header = trimmed.substring(1, trimmed.length() - 1).trim();
                    if (header.startsWith("[") && header.endsWith("]")) {
                        header = header.substring(1, header.length() - 1).trim();
                    }
                    currentSection = header;
                    output.add(line);
                    continue;
                }
                int eqIdx = line.indexOf('=');
                if (eqIdx < 0) {
                    output.add(line);
                    continue;
                }
                Map<String, String> desiredMap = lookupTomlSection(sectionToKeys, currentSection);
                if (desiredMap == null || desiredMap.isEmpty()) {
                    output.add(line);
                    continue;
                }
                String key = unquoteAny(line.substring(0, eqIdx).trim());
                String targetVal = desiredMap.get(key);
                if (targetVal == null) {
                    output.add(line);
                    continue;
                }
                String right = line.substring(eqIdx + 1);
                String currentVal = extractTomlValue(right);
                if (targetVal.equals(currentVal)) {
                    output.add(line);
                    continue;
                }
                String indent = leadingWhitespace(line);
                String inlineComment = extractTomlInlineComment(right);
                output.add(indent + key + " = " + targetVal + (inlineComment.isEmpty() ? "" : " " + inlineComment));
                changed++;
            }
            return changed;
        });
    }

    private static Map<String, String> lookupTomlSection(
            Map<String, Map<String, String>> sectionToKeys,
            String rawSection
    ) {
        Map<String, String> exact = sectionToKeys.get(rawSection);
        if (exact != null || rawSection.isEmpty()) {
            return exact;
        }
        String normalized = normalizeTomlSection(rawSection);
        return sectionToKeys.get(normalized);
    }

    private static String normalizeTomlSection(String raw) {
        StringBuilder sb = new StringBuilder(raw.length());
        int i = 0;
        while (i < raw.length()) {
            char c = raw.charAt(i);
            if (c == '"' || c == '\'') {
                int end = skipQuoted(raw, i, c);
                sb.append(raw, i + 1, Math.max(i + 1, end - 1));
                i = end;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString().trim();
    }

    public static String extractTomlValue(String rightSide) {
        int commentIdx = findUnquotedComment(rightSide, '#');
        String valuePart = commentIdx >= 0 ? rightSide.substring(0, commentIdx) : rightSide;
        return valuePart.trim();
    }

    public static String extractTomlInlineComment(String rightSide) {
        int commentIdx = findUnquotedComment(rightSide, '#');
        return commentIdx >= 0 ? rightSide.substring(commentIdx).trim() : "";
    }

    private static int findUnquotedComment(String s, char commentChar) {
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '"' || c == '\'') {
                i = skipQuoted(s, i, c);
                continue;
            }
            if (c == commentChar) {
                return i;
            }
            i++;
        }
        return -1;
    }

    public static TuneOutcome editProperties(
            Path path,
            String label,
            Map<String, String> updateIfPresent,
            Map<String, String> upsertKeys,
            String writeSep
    ) {
        return editLines(path, label, (input, output) -> {
            Map<String, Boolean> seen = new LinkedHashMap<>();
            int changed = 0;

            for (String line : input) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!") || trimmed.startsWith("//")) {
                    output.add(line);
                    continue;
                }
                int eqIdx = trimmed.indexOf('=');
                if (eqIdx <= 0) {
                    output.add(line);
                    continue;
                }
                String key = trimmed.substring(0, eqIdx).trim();
                String val = trimmed.substring(eqIdx + 1).trim();
                String target = upsertKeys != null ? upsertKeys.get(key) : null;
                if (target == null && updateIfPresent != null) {
                    target = updateIfPresent.get(key);
                }
                if (target != null) {
                    seen.put(key, Boolean.TRUE);
                    if (!target.equals(val)) {
                        String indent = leadingWhitespace(line);
                        output.add(indent + key + writeSep + target);
                        changed++;
                        continue;
                    }
                }
                output.add(line);
            }

            if (upsertKeys != null) {
                for (Map.Entry<String, String> entry : upsertKeys.entrySet()) {
                    if (!seen.containsKey(entry.getKey())) {
                        output.add(entry.getKey() + writeSep + entry.getValue());
                        changed++;
                    }
                }
            }
            return changed;
        });
    }

    public static TuneOutcome editColonTxt(
            Path path,
            String label,
            Map<String, String> desired,
            boolean spaceAfterColon
    ) {
        String sep = spaceAfterColon ? ": " : ":";
        return editLines(path, label, (input, output) -> {
            int changed = 0;
            for (String line : input) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                    output.add(line);
                    continue;
                }
                int colonIdx = line.indexOf(':');
                if (colonIdx <= 0) {
                    output.add(line);
                    continue;
                }
                String key = line.substring(0, colonIdx).trim();
                String target = desired.get(key);
                if (target == null) {
                    output.add(line);
                    continue;
                }
                String currentVal = line.substring(colonIdx + 1).trim();
                if (target.equals(currentVal)) {
                    output.add(line);
                    continue;
                }
                String indent = leadingWhitespace(line);
                output.add(indent + key + sep + target);
                changed++;
            }
            return changed;
        });
    }

    private record YamlFrame(int indent, String key) {}

    public static TuneOutcome editYaml(Path path, String label, Map<String, String> dottedKeyToValue) {
        return editLines(path, label, (input, output) -> {
            Deque<YamlFrame> stack = new ArrayDeque<>();
            int changed = 0;

            for (String line : input) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("-")) {
                    output.add(line);
                    continue;
                }
                int colonIdx = line.indexOf(':');
                if (colonIdx <= 0) {
                    output.add(line);
                    continue;
                }
                int indent = leadingSpaceCount(line);
                while (!stack.isEmpty() && stack.peek().indent() >= indent) {
                    stack.pop();
                }

                String key = unquoteAny(line.substring(0, colonIdx).trim());
                String afterColon = line.substring(colonIdx + 1);
                String valPart = extractTomlValue(afterColon);
                String comment = extractTomlInlineComment(afterColon);

                if (valPart.isEmpty()) {
                    stack.push(new YamlFrame(indent, key));
                    output.add(line);
                    continue;
                }

                String prefix = joinYamlFrames(stack);
                String fullKey = prefix.isEmpty() ? key : prefix + "." + key;
                String target = dottedKeyToValue.get(fullKey);
                if (target != null && !target.equals(valPart)) {
                    String lead = leadingWhitespace(line);
                    output.add(lead + key + ": " + target + (comment.isEmpty() ? "" : " " + comment));
                    changed++;
                } else {
                    output.add(line);
                }
            }
            return changed;
        });
    }

    private static int leadingSpaceCount(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static String joinYamlFrames(Deque<YamlFrame> stack) {
        if (stack.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>(stack.size());
        var it = stack.descendingIterator();
        while (it.hasNext()) {
            parts.add(it.next().key());
        }
        return String.join(".", parts);
    }

    public static String leadingWhitespace(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return line.substring(0, i);
    }
}
