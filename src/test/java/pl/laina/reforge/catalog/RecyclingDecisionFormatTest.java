package pl.laina.reforge.catalog;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecyclingDecisionFormatTest {
    private static RecyclingDecisionQueueGenerator.DecisionQueue queue;

    @BeforeAll
    static void loadQueue() throws Exception {
        queue = RecyclingReviewPanelGenerator.parseQueue(Files.readString(
                Path.of("generated/recycling-decision-queue.yml"), StandardCharsets.UTF_8));
    }

    @Test
    void approvedAndRejectedRoundTripWithVisibleOwnerFields() {
        var approvedItem = queue.items().get(0);
        var rejectedItem = queue.items().get(1);
        var decisions = Map.of(approvedItem.logicalId(), approved(3), rejectedItem.logicalId(), rejected());

        String yaml = RecyclingDecisionFormat.render(queue, decisions, Map.of());
        var parsed = RecyclingDecisionFormat.parse(yaml, queue);

        assertTrue(yaml.contains("schema_version: 2"));
        assertTrue(yaml.contains("cmd: " + approvedItem.identities().getFirst().cmd()));
        assertTrue(yaml.contains("material: \"" + approvedItem.identities().getFirst().material() + "\""));
        assertTrue(yaml.contains("wiki_name: \"" + approvedItem.wiki() + "\""));
        assertEquals(decisions, parsed.decisions());
        assertFalse(parsed.legacy());
    }

    @Test
    void differentCmdItemsMayShareOneWikiName() {
        List<RecyclingDecisionQueueGenerator.QueueItem> items = queue.items().stream()
                .filter(item -> item.identities().size() == 1).limit(2).toList();
        assertFalse(items.get(0).identities().getFirst().cmd() == items.get(1).identities().getFirst().cmd());
        Map<String, RecyclingReviewPanelGenerator.ReviewDecision> decisions = Map.of(
                items.get(0).logicalId(), approved(2), items.get(1).logicalId(), rejected());
        Map<String, String> wiki = Map.of(
                items.get(0).logicalId(), "Pluszaki", items.get(1).logicalId(), "Pluszaki");

        var document = RecyclingDecisionFormat.parse(RecyclingDecisionFormat.render(queue, decisions, wiki), queue);

        assertEquals(2, document.entries().values().stream()
                .filter(item -> item.wikiName().equals("Pluszaki")).count());
        assertEquals(2, document.entries().values().stream()
                .flatMap(item -> item.identities().stream()).map(RecyclingDecisionFormat.IdentityRef::cmd)
                .distinct().count());
    }

    @Test
    void editingOrRemovingWikiNameDoesNotChangeIdentityOrDecision() {
        var item = queue.items().get(0);
        var decision = approved(4);
        var changed = RecyclingDecisionFormat.parse(RecyclingDecisionFormat.render(
                queue, Map.of(item.logicalId(), decision), Map.of(item.logicalId(), "Wspolne_Haslo")), queue);
        var absent = RecyclingDecisionFormat.parse(RecyclingDecisionFormat.render(
                queue, Map.of(item.logicalId(), decision), Map.of(item.logicalId(), "")), queue);

        var changedItem = changed.entries().values().iterator().next();
        var absentItem = absent.entries().values().iterator().next();
        assertEquals("Wspolne_Haslo", changedItem.wikiName());
        assertEquals("", absentItem.wikiName());
        assertEquals(changedItem.identities(), absentItem.identities());
        assertEquals(decision, absentItem.decision());
        assertEquals(1, RecyclingRuntimeCompiler.compile(queue, absent.decisions()).approved());
    }

    @Test
    void repeatedCmdAcrossMaterialsCannotSilentlyOverwriteAnotherItem() {
        Map<Integer, List<RecyclingDecisionQueueGenerator.QueueItem>> byCmd = queue.items().stream()
                .flatMap(item -> item.identities().stream().map(identity -> Map.entry(identity.cmd(), item)))
                .collect(java.util.stream.Collectors.groupingBy(Map.Entry::getKey,
                        java.util.stream.Collectors.mapping(Map.Entry::getValue, java.util.stream.Collectors.toList())));
        List<RecyclingDecisionQueueGenerator.QueueItem> collision = byCmd.values().stream()
                .filter(items -> items.stream().map(RecyclingDecisionQueueGenerator.QueueItem::logicalId)
                        .distinct().count() > 1).findFirst().orElseThrow();
        var first = collision.get(0);
        var second = collision.stream().filter(item -> !item.logicalId().equals(first.logicalId()))
                .findFirst().orElseThrow();

        String yaml = RecyclingDecisionFormat.render(queue,
                Map.of(first.logicalId(), approved(2), second.logicalId(), rejected()), Map.of());
        var document = RecyclingDecisionFormat.parse(yaml, queue);

        assertEquals(2, document.decisions().size());
        assertEquals(2, document.entries().keySet().stream().map(key -> key.substring(0, key.indexOf(':')))
                .distinct().count());
    }

    @Test
    void multiIdentityLogicalItemHasOneDecisionAndAllExactIdentities() {
        var item = queue.items().stream().filter(candidate -> candidate.identities().size() > 1)
                .findFirst().orElseThrow();

        var document = RecyclingDecisionFormat.parse(RecyclingDecisionFormat.render(
                queue, Map.of(item.logicalId(), approved(5)), Map.of()), queue);

        assertEquals(1, document.entries().size());
        assertEquals(item.identities().size(), document.entries().values().iterator().next().identities().size());
        assertEquals(item.identities().size(), RecyclingRuntimeCompiler.compile(queue, document.decisions())
                .registry().size());
    }

    @Test
    void tamperedIdentityFailsClosedEvenWhenNamesAndDecisionRemainValid() {
        var item = queue.items().get(0);
        String yaml = RecyclingDecisionFormat.render(queue, Map.of(item.logicalId(), approved(3)), Map.of());
        int cmd = item.identities().getFirst().cmd();
        String tampered = yaml.replace("        cmd: " + cmd, "        cmd: " + (cmd + 1));

        assertThrows(IllegalArgumentException.class, () -> RecyclingDecisionFormat.parse(tampered, queue));
    }

    @Test
    void legacyLogicalIdFormatRemainsReadableButNewExportsUseVersionTwo() {
        var item = queue.items().get(0);
        String legacy = """
                items:
                  "%s":
                    status: REJECTED
                    recyclable: false
                    shards: 0
                    reviewed_by: "owner"
                    reviewed_at: "2026-09-08T12:00:00Z"
                    note: ""
                """.formatted(item.logicalId());

        var parsed = RecyclingDecisionFormat.parse(legacy, queue);

        assertTrue(parsed.legacy());
        assertEquals(rejected().status(), parsed.decisions().get(item.logicalId()).status());
        assertTrue(RecyclingDecisionFormat.render(queue, parsed.decisions(), Map.of())
                .startsWith("# Exported by LainaReforge Recycling Review Panel\nschema_version: 2\n"));
    }

    @Test
    void emptyVersionTwoDocumentCreatesNoAutomaticApproval() {
        var document = RecyclingDecisionFormat.parse("schema_version: 2\nitems: {}\n", queue);

        assertTrue(document.decisions().isEmpty());
        assertEquals(0, RecyclingRuntimeCompiler.compile(queue, document.decisions()).registry().size());
    }

    private static RecyclingReviewPanelGenerator.ReviewDecision approved(int shards) {
        return RecyclingReviewPanelGenerator.validateReviewDecision(
                "APPROVED", true, shards, "owner", "2026-09-08T12:00:00Z", "");
    }

    private static RecyclingReviewPanelGenerator.ReviewDecision rejected() {
        return RecyclingReviewPanelGenerator.validateReviewDecision(
                "REJECTED", false, 0, "owner", "2026-09-08T12:00:00Z", "");
    }
}
