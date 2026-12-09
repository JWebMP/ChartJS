package com.jwebmp.plugins.graphing.chartjs;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class ChartJSComponentTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void rendersCanvasBoundToTheNg2ChartsSignals() {
        String html = new ChartJSComp().toString(true);
        assertTrue(html.contains("<canvas"), html);
        assertTrue(html.contains("baseChart"), html);
        assertTrue(html.contains("[data]=\"chartData()\""), html);
        assertTrue(html.contains("[options]=\"chartOptions()\""), html);
        assertTrue(html.contains("[labels]=\"labels()\""), html);
        assertTrue(html.contains("[type]=\"chartType\""), html);
        assertTrue(html.contains("id=\"ch\""), html);
        // the canvas only renders once the configuration has arrived over the websocket
        assertTrue(html.contains("chartConfiguration() && chartData() && chartOptions() && labels() && chartType"), html);
    }

    @Test
    void initialOptionsAreDeliveredAsChartJsConfiguration() {
        BarChart chart = new ChartJSComp().getInitialOptions().await().indefinitely();
        JsonNode json = MAPPER.readTree(chart.toJson());
        assertEquals("bar", json.path("type").stringValue(null));
        assertEquals(3, json.path("data").path("labels").size());
        assertEquals("Category 2", json.path("data").path("labels").get(1).stringValue(null));
        assertEquals("Data Label 1", json.path("data").path("datasets").get(0).path("label").stringValue(null));
    }

    @Test
    void componentWithoutInitialDataDeliversNothing() {
        assertNull(new ChartJSComp().getInitialData().await().indefinitely());
        assertNull(new ChartJSComp().getOptions());
    }
}
