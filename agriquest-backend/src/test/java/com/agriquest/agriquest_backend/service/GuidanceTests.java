package com.agriquest.agriquest_backend.service;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class GuidanceTests {
    private final ObjectMapper json = new ObjectMapper();
    private Guidance ask(String question, String snapshot) {
        return Guidance.resolve(question,json.readTree(snapshot),"STUDENT",()->12L);
    }
    private final String farm = """
        {"route":"/farm","activity":{"panel":"actions"},"liveFarm":{"selectedPlotId":"B3","totalPlots":16,
        "plantedPlots":3,"step":"HARVEST","availableActions":["perform_current_step"]}}
        """;

    @Test void teluguQuestionsResolveTheSameLiveControls() {
        assertEquals("dashboard",ask("నా అభ్యాస పురోగతి ఎక్కడ కనిపిస్తుంది?",farm).target());
        assertEquals("harvesting",ask("పంట కోత బటన్ ఎక్కడ ఉంది?",farm).target());
        assertEquals("planting",ask("పంట ఎలా నాటాలి?",farm).target());
        assertEquals("B3",ask("నా ప్లాట్ చూపించండి",farm).target());
    }
    @Test void vagueFollowUpOffersClarificationWhileNamedDashboardResolvesDirectly() {
        assertTrue(Guidance.asksForDestination("Guide me where it is?"));
        assertTrue(Guidance.asksForDestination("Show me"));
        assertFalse(Guidance.asksForDestination("Where is the harvesting option?"));
        assertEquals("dashboard",ask("Show me the dashboard",farm).target());
    }
    @Test void harvestingReflectsCurrentPanelAndStep() {
        assertEquals("harvesting",ask("Where is the harvesting option?",farm).target());
        assertEquals("harvesting",ask("Where is the harvesting option?",farm.replace("perform_current_step","select_plot")).target());
        assertEquals("harvesting",ask("Where is the harvesting option?","{\"route\":\"/diary\"}").target());
        assertEquals("dashboard",ask("Where can I find my learning progress?","{\"route\":\"/learn\"}").target());
        assertEquals("IRRIGATE",ask("Where is the irrigation button?",farm.replace("HARVEST","IRRIGATE")).target());
    }
    @Test void selectedPlotIsResolvedFromSnapshot() {
        assertEquals("B3",ask("Show me the selected farm plot.",farm).target());
        assertEquals("FOCUS_PLOT",ask("Focus on my plot",farm).type());
        assertNull(ask("Show my plot",farm.replace("B3","Z8")));
    }
    @Test void tourRequiresSpaceAndReadOnlyLookupRejectsOtherTargets() {
        var guide = ask("Guide me through planting a crop.",farm);
        assertEquals("START_GUIDED_TOUR",guide.type());
        assertEquals("Unavailable target",new Guidance.Lookup(guide).inspectGuidance("harvest-all"));
        assertEquals("planting",ask("Guide me through planting a crop.",farm.replace("Plots\":3","Plots\":16")).target());
        assertEquals("farm-planting",ask("Guide me through planting a crop.","{\"route\":\"/dashboard\"}").target());
    }
    @Test void lessonLinksUsePublishedRecordsAndStudentRole() {
        assertEquals("12",ask("Recommend a lesson",farm).target());
        assertNull(Guidance.resolve("Recommend a lesson",json.readTree(farm),"FARMER",()->12L));
    }
}
