package pl.laina.reforge.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static pl.laina.reforge.catalog.RecyclingDecisionQueueGenerator.DecisionQueue;
import static pl.laina.reforge.catalog.RecyclingDecisionQueueGenerator.QueueItem;

/** Versioned owner-facing decision document with strict identity normalization. */
final class RecyclingDecisionFormat {
    static final int SCHEMA_VERSION = 2;

    private static final Pattern ENTRY = Pattern.compile("^  \\\"(.*)\\\":$");
    private static final Pattern FIELD = Pattern.compile("^    ([a-z_]+): (.*)$");
    private static final Pattern IDENTITY_MATERIAL = Pattern.compile("^      - material: \\\"(.*)\\\"$");
    private static final Pattern IDENTITY_CMD = Pattern.compile("^        cmd: ([0-9]+)$");

    private RecyclingDecisionFormat() {
    }

    static Document parse(String yaml, DecisionQueue queue) {
        List<String> lines = yaml.lines().toList();
        int first = firstContentLine(lines, 0);
        if (first < 0) {
            throw new IllegalArgumentException("Decision document is empty");
        }
        if (lines.get(first).equals("items:") || lines.get(first).equals("items: {}")) {
            return parseLegacy(lines, first, queue);
        }
        if (!lines.get(first).equals("schema_version: " + SCHEMA_VERSION)) {
            throw new IllegalArgumentException("Unsupported decision schema; expected schema_version: "
                    + SCHEMA_VERSION);
        }
        int itemsLine = firstContentLine(lines, first + 1);
        if (itemsLine < 0 || (!lines.get(itemsLine).equals("items:")
                && !lines.get(itemsLine).equals("items: {}"))) {
            throw new IllegalArgumentException("schema_version must be followed by items:");
        }
        if (lines.get(itemsLine).equals("items: {}")) {
            if (firstContentLine(lines, itemsLine + 1) >= 0) {
                throw new IllegalArgumentException("Unexpected content after items: {}");
            }
            return new Document(Map.of(), false);
        }
        return parseVersionTwo(lines, itemsLine + 1, queue);
    }

    static String render(
            DecisionQueue queue,
            Map<String, RecyclingReviewPanelGenerator.ReviewDecision> decisions,
            Map<String, String> wikiNames
    ) {
        Map<String, QueueItem> queueById = queueById(queue);
        List<ReviewedItem> entries = new ArrayList<>();
        for (Map.Entry<String, RecyclingReviewPanelGenerator.ReviewDecision> entry : decisions.entrySet()) {
            QueueItem item = queueById.get(entry.getKey());
            if (item == null) {
                throw new IllegalArgumentException("Unknown logical item: " + entry.getKey());
            }
            entries.add(new ReviewedItem(item.logicalId(), item.name(),
                    wikiNames.getOrDefault(item.logicalId(), item.wiki()), identityRefs(item), entry.getValue()));
        }
        entries.sort(Comparator.comparing(RecyclingDecisionFormat::primaryKey));

        StringBuilder yaml = new StringBuilder("# Exported by LainaReforge Recycling Review Panel\n")
                .append("schema_version: ").append(SCHEMA_VERSION).append("\n");
        if (entries.isEmpty()) {
            return yaml.append("items: {}\n").toString();
        }
        yaml.append("items:\n");
        for (ReviewedItem entry : entries) {
            appendEntry(yaml, entry);
        }
        return yaml.toString();
    }

    private static Document parseVersionTwo(List<String> lines, int start, DecisionQueue queue) {
        Map<String, QueueItem> queueById = queueById(queue);
        Map<String, ReviewedItem> entries = new LinkedHashMap<>();
        Set<IdentityRef> claimedIdentities = new LinkedHashSet<>();
        int index = start;
        while ((index = firstContentLine(lines, index)) >= 0) {
            Matcher entryMatcher = ENTRY.matcher(lines.get(index));
            if (!entryMatcher.matches()) {
                throw new IllegalArgumentException("Invalid item entry at line " + (index + 1));
            }
            String documentKey = unquote(entryMatcher.group(1));
            if (entries.containsKey(documentKey)) {
                throw new IllegalArgumentException("Duplicate decision key: " + documentKey);
            }
            index++;
            Map<String, String> fields = new LinkedHashMap<>();
            List<IdentityRef> identities = new ArrayList<>();
            while (index < lines.size() && !ENTRY.matcher(lines.get(index)).matches()) {
                String line = lines.get(index);
                if (line.isBlank() || line.stripLeading().startsWith("#")) {
                    index++;
                    continue;
                }
                if (line.equals("    identities:")) {
                    index = parseIdentities(lines, index + 1, identities);
                    continue;
                }
                Matcher fieldMatcher = FIELD.matcher(line);
                if (!fieldMatcher.matches()) {
                    throw new IllegalArgumentException("Invalid decision field at line " + (index + 1));
                }
                if (fields.putIfAbsent(fieldMatcher.group(1), fieldMatcher.group(2)) != null) {
                    throw new IllegalArgumentException("Duplicate field " + fieldMatcher.group(1)
                            + " in " + documentKey);
                }
                index++;
            }
            ReviewedItem reviewed = normalize(documentKey, fields, identities, queueById);
            if (entries.values().stream().anyMatch(existing -> existing.logicalId().equals(reviewed.logicalId()))) {
                throw new IllegalArgumentException("Duplicate logical item: " + reviewed.logicalId());
            }
            for (IdentityRef identity : reviewed.identities()) {
                if (!claimedIdentities.add(identity)) {
                    throw new IllegalArgumentException("Identity appears in multiple decisions: " + identity.key());
                }
            }
            entries.put(documentKey, reviewed);
        }
        return new Document(Collections.unmodifiableMap(entries), false);
    }

    private static int parseIdentities(List<String> lines, int start, List<IdentityRef> identities) {
        int index = start;
        while (index < lines.size()) {
            Matcher material = IDENTITY_MATERIAL.matcher(lines.get(index));
            if (!material.matches()) {
                break;
            }
            if (index + 1 >= lines.size()) {
                throw new IllegalArgumentException("Missing CMD after identity material at line " + (index + 1));
            }
            Matcher cmd = IDENTITY_CMD.matcher(lines.get(index + 1));
            if (!cmd.matches()) {
                throw new IllegalArgumentException("Invalid identity CMD at line " + (index + 2));
            }
            identities.add(new IdentityRef(unquote(material.group(1)), Integer.parseInt(cmd.group(1))));
            index += 2;
        }
        return index;
    }

    private static ReviewedItem normalize(
            String documentKey,
            Map<String, String> fields,
            List<IdentityRef> identities,
            Map<String, QueueItem> queueById
    ) {
        Set<String> expected = Set.of("logical_id", "display_name", "wiki_name", "status", "recyclable",
                "shards", "reviewed_by", "reviewed_at", "note");
        if (!fields.keySet().equals(expected)) {
            throw new IllegalArgumentException("Invalid fields for " + documentKey + ": " + fields.keySet());
        }
        String logicalId = quoted(fields, "logical_id", documentKey);
        QueueItem item = queueById.get(logicalId);
        if (item == null) {
            throw new IllegalArgumentException("Unknown logical item: " + logicalId);
        }
        String displayName = quoted(fields, "display_name", documentKey);
        if (!displayName.equals(item.name())) {
            throw new IllegalArgumentException("display_name does not match queue for " + logicalId);
        }
        if (identities.isEmpty()) {
            throw new IllegalArgumentException("Missing identities for " + logicalId);
        }
        List<IdentityRef> actual = sortedDistinct(identities, logicalId);
        List<IdentityRef> expectedIdentities = identityRefs(item);
        if (!actual.equals(expectedIdentities)) {
            throw new IllegalArgumentException("Identities do not match queue for " + logicalId);
        }
        String expectedKey = primaryKey(actual);
        if (!documentKey.equals(expectedKey)) {
            throw new IllegalArgumentException("Decision key must be primary identity " + expectedKey
                    + " for " + logicalId);
        }
        RecyclingReviewPanelGenerator.ReviewDecision decision =
                RecyclingReviewPanelGenerator.validateReviewDecision(
                        raw(fields, "status", documentKey), parseBoolean(raw(fields, "recyclable", documentKey), logicalId),
                        parseInteger(raw(fields, "shards", documentKey), logicalId),
                        quoted(fields, "reviewed_by", documentKey), quoted(fields, "reviewed_at", documentKey),
                        quoted(fields, "note", documentKey));
        return new ReviewedItem(logicalId, displayName, quoted(fields, "wiki_name", documentKey),
                actual, decision);
    }

    private static Document parseLegacy(List<String> lines, int itemsLine, DecisionQueue queue) {
        Map<String, QueueItem> queueById = queueById(queue);
        if (lines.get(itemsLine).equals("items: {}")) {
            return new Document(Map.of(), true);
        }
        Map<String, ReviewedItem> entries = new LinkedHashMap<>();
        int index = itemsLine + 1;
        while ((index = firstContentLine(lines, index)) >= 0) {
            Matcher keyMatcher = ENTRY.matcher(lines.get(index));
            if (!keyMatcher.matches()) {
                throw new IllegalArgumentException("Invalid legacy item entry at line " + (index + 1));
            }
            String logicalId = unquote(keyMatcher.group(1));
            QueueItem item = queueById.get(logicalId);
            if (item == null) {
                throw new IllegalArgumentException("Unknown logical item: " + logicalId);
            }
            Map<String, String> fields = new LinkedHashMap<>();
            index++;
            while (index < lines.size() && !ENTRY.matcher(lines.get(index)).matches()) {
                String line = lines.get(index);
                if (!line.isBlank() && !line.stripLeading().startsWith("#")) {
                    Matcher fieldMatcher = FIELD.matcher(line);
                    if (!fieldMatcher.matches() || fields.putIfAbsent(fieldMatcher.group(1), fieldMatcher.group(2)) != null) {
                        throw new IllegalArgumentException("Invalid legacy field at line " + (index + 1));
                    }
                }
                index++;
            }
            Set<String> expected = Set.of("status", "recyclable", "shards", "reviewed_by", "reviewed_at", "note");
            if (!fields.keySet().equals(expected)) {
                throw new IllegalArgumentException("Invalid legacy fields for " + logicalId + ": " + fields.keySet());
            }
            var decision = RecyclingReviewPanelGenerator.validateReviewDecision(
                    raw(fields, "status", logicalId), parseBoolean(raw(fields, "recyclable", logicalId), logicalId),
                    parseInteger(raw(fields, "shards", logicalId), logicalId),
                    quoted(fields, "reviewed_by", logicalId), quoted(fields, "reviewed_at", logicalId),
                    quoted(fields, "note", logicalId));
            String key = primaryKey(item);
            if (entries.putIfAbsent(key, new ReviewedItem(logicalId, item.name(), item.wiki(),
                    identityRefs(item), decision)) != null) {
                throw new IllegalArgumentException("Duplicate legacy item: " + logicalId);
            }
        }
        return new Document(Collections.unmodifiableMap(entries), true);
    }

    private static void appendEntry(StringBuilder yaml, ReviewedItem entry) {
        yaml.append("  ").append(quote(primaryKey(entry))).append(":\n")
                .append("    logical_id: ").append(quote(entry.logicalId())).append("\n")
                .append("    display_name: ").append(quote(entry.displayName())).append("\n")
                .append("    wiki_name: ").append(quote(entry.wikiName())).append("\n")
                .append("    identities:\n");
        for (IdentityRef identity : entry.identities()) {
            yaml.append("      - material: ").append(quote(identity.material())).append("\n")
                    .append("        cmd: ").append(identity.cmd()).append("\n");
        }
        var decision = entry.decision();
        yaml.append("    status: ").append(decision.status()).append("\n")
                .append("    recyclable: ").append(decision.recyclable()).append("\n")
                .append("    shards: ").append(decision.shards()).append("\n")
                .append("    reviewed_by: ").append(quote(decision.reviewedBy())).append("\n")
                .append("    reviewed_at: ").append(quote(decision.reviewedAt())).append("\n")
                .append("    note: ").append(quote(decision.note())).append("\n");
    }

    private static Map<String, QueueItem> queueById(DecisionQueue queue) {
        Map<String, QueueItem> result = new TreeMap<>();
        for (QueueItem item : queue.items()) {
            if (result.putIfAbsent(item.logicalId(), item) != null) {
                throw new IllegalArgumentException("Duplicate logical item in queue: " + item.logicalId());
            }
        }
        return result;
    }

    private static List<IdentityRef> identityRefs(QueueItem item) {
        return item.identities().stream().map(identity -> new IdentityRef(identity.material(), identity.cmd()))
                .sorted().toList();
    }

    private static List<IdentityRef> sortedDistinct(List<IdentityRef> identities, String logicalId) {
        List<IdentityRef> sorted = identities.stream().sorted().toList();
        if (new LinkedHashSet<>(sorted).size() != sorted.size()) {
            throw new IllegalArgumentException("Duplicate identity in " + logicalId);
        }
        return sorted;
    }

    private static String primaryKey(QueueItem item) {
        return primaryKey(identityRefs(item));
    }

    private static String primaryKey(ReviewedItem item) {
        return primaryKey(item.identities());
    }

    private static String primaryKey(List<IdentityRef> identities) {
        return identities.stream().min(Comparator.naturalOrder()).orElseThrow().key();
    }

    private static int firstContentLine(List<String> lines, int start) {
        for (int index = start; index < lines.size(); index++) {
            if (!lines.get(index).isBlank() && !lines.get(index).stripLeading().startsWith("#")) {
                return index;
            }
        }
        return -1;
    }

    private static String raw(Map<String, String> fields, String field, String item) {
        String value = fields.get(field);
        if (value == null) {
            throw new IllegalArgumentException("Missing " + field + " for " + item);
        }
        return value;
    }

    private static String quoted(Map<String, String> fields, String field, String item) {
        String value = raw(fields, field, item);
        if (value.length() < 2 || value.charAt(0) != '"' || value.charAt(value.length() - 1) != '"') {
            throw new IllegalArgumentException("Invalid " + field + " for " + item);
        }
        return unquote(value.substring(1, value.length() - 1));
    }

    private static Boolean parseBoolean(String value, String logicalId) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid recyclable for " + logicalId);
        };
    }

    private static Integer parseInteger(String value, String logicalId) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid shards for " + logicalId);
        }
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\"";
    }

    private static String unquote(String value) {
        StringBuilder result = new StringBuilder();
        boolean escaped = false;
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (escaped) {
                result.append(switch (character) {
                    case 'n' -> '\n';
                    case 'r' -> '\r';
                    case 't' -> '\t';
                    case '\\' -> '\\';
                    case '"' -> '"';
                    default -> throw new IllegalArgumentException("Unsupported YAML escape: \\" + character);
                });
                escaped = false;
            } else if (character == '\\') {
                escaped = true;
            } else {
                result.append(character);
            }
        }
        if (escaped) {
            throw new IllegalArgumentException("Invalid trailing YAML escape");
        }
        return result.toString();
    }

    record Document(Map<String, ReviewedItem> entries, boolean legacy) {
        Map<String, RecyclingReviewPanelGenerator.ReviewDecision> decisions() {
            Map<String, RecyclingReviewPanelGenerator.ReviewDecision> result = new TreeMap<>();
            for (ReviewedItem item : entries.values()) {
                result.put(item.logicalId(), item.decision());
            }
            return Collections.unmodifiableMap(result);
        }
    }

    record ReviewedItem(
            String logicalId,
            String displayName,
            String wikiName,
            List<IdentityRef> identities,
            RecyclingReviewPanelGenerator.ReviewDecision decision
    ) {
        ReviewedItem {
            identities = List.copyOf(identities);
        }
    }

    record IdentityRef(String material, int cmd) implements Comparable<IdentityRef> {
        String key() {
            return material + ":" + cmd;
        }

        @Override
        public int compareTo(IdentityRef other) {
            int materialOrder = material.compareTo(other.material);
            return materialOrder != 0 ? materialOrder : Integer.compare(cmd, other.cmd);
        }
    }
}
