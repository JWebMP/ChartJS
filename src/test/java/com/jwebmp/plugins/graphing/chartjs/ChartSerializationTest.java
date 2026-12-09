package com.jwebmp.plugins.graphing.chartjs;

import com.jwebmp.plugins.graphing.chartjs.color.Color;
import com.jwebmp.plugins.graphing.chartjs.data.BarData;
import com.jwebmp.plugins.graphing.chartjs.data.LineData;
import com.jwebmp.plugins.graphing.chartjs.data.PieData;
import com.jwebmp.plugins.graphing.chartjs.dataset.BarDataset;
import com.jwebmp.plugins.graphing.chartjs.dataset.LineDataset;
import com.jwebmp.plugins.graphing.chartjs.dataset.PieDataset;
import com.jwebmp.plugins.graphing.chartjs.options.BarOptions;
import com.jwebmp.plugins.graphing.chartjs.options.Legend;
import com.jwebmp.plugins.graphing.chartjs.options.LineOptions;
import com.jwebmp.plugins.graphing.chartjs.options.Title;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ChartSerializationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static BarChart sampleBar() {
        return new BarChart(
                new BarData().addLabel("A").addLabel("B").addDataset(new BarDataset().setLabel("sales").setData(1, 2)),
                new BarOptions());
    }

    @Test
    void barChartSerialisesTypeLabelsAndDatasets() {
        JsonNode json = MAPPER.readTree(sampleBar().toJson());
        assertEquals("bar", json.path("type").stringValue(null));
        assertEquals("A", json.path("data").path("labels").get(0).stringValue(null));
        JsonNode dataset = json.path("data").path("datasets").get(0);
        assertEquals("sales", dataset.path("label").stringValue(null));
        assertEquals(2, dataset.path("data").get(1).asInt());
    }

    @Test
    void horizontalBarChartUsesChartJs4IndexAxisInsteadOfTheRemovedHorizontalBarType() {
        BarChart chart = sampleBar().setHorizontal();
        assertTrue(chart.isHorizontal());
        JsonNode json = MAPPER.readTree(chart.toJson());
        assertEquals("bar", json.path("type").stringValue(null));
        assertEquals("y", json.path("options").path("indexAxis").stringValue(null));

        JsonNode vertical = MAPPER.readTree(chart.setVertical().setOptions(new BarOptions()).toJson());
        assertFalse(vertical.path("options").has("indexAxis"), vertical.toString());

        // a horizontal chart created without any options still gets them
        JsonNode noOptions = MAPPER.readTree(new BarChart(sampleBar().getData()).setHorizontal().toJson());
        assertEquals("y", noOptions.path("options").path("indexAxis").stringValue(null));
    }

    @Test
    void parsingIsOnlyEmittedWhenExplicitlyConfigured() {
        JsonNode defaults = MAPPER.readTree(sampleBar().toJson());
        assertFalse(defaults.path("options").has("parsing"), "parsing:false would stop Chart.js parsing plain arrays");
        assertTrue(new BarOptions().isParsing());

        BarChart chart = sampleBar();
        chart.getOptions().setParsing(false);
        assertFalse(MAPPER.readTree(chart.toJson()).path("options").path("parsing").asBoolean(true));
    }

    @Test
    void legendTitleAndTooltipAreMirroredIntoThePluginsNamespaceForChartJs4() {
        BarChart chart = sampleBar();
        chart.getOptions()
                .setLegend(new Legend().setDisplay(true).setPosition(Legend.Position.BOTTOM))
                .setTitle(new Title().setDisplay(true).setText("Sales"));
        JsonNode options = MAPPER.readTree(chart.toJson()).path("options");

        // legacy root location is kept ...
        assertEquals("bottom", options.path("legend").path("position").stringValue(null));
        // ... and Chart.js 3+ reads the plugins namespace
        assertEquals("bottom", options.path("plugins").path("legend").path("position").stringValue(null));
        assertEquals("Sales", options.path("plugins").path("title").path("text").stringValue(null));
        assertFalse(options.path("plugins").has("tooltip"));
    }

    @Test
    void callerSuppliedPluginsWinAndUnconfiguredOptionsEmitNoPluginsKey() {
        assertFalse(MAPPER.readTree(sampleBar().toJson()).path("options").has("plugins"));

        BarChart chart = sampleBar();
        chart.getOptions()
                .setLegend(new Legend().setDisplay(true))
                .setPlugins(Map.of("legend", Map.of("display", false), "datalabels", Map.of("color", "red")));
        JsonNode plugins = MAPPER.readTree(chart.toJson()).path("options").path("plugins");
        assertFalse(plugins.path("legend").path("display").asBoolean(true));
        assertEquals("red", plugins.path("datalabels").path("color").stringValue(null));
    }

    @Test
    void lineAndPieChartsSerialiseTheirType() {
        LineChart line = new LineChart(
                new LineData().addLabel("Jan").addDataset(new LineDataset().setLabel("temp").setData(3d, 4d)),
                new LineOptions());
        JsonNode lineJson = MAPPER.readTree(line.toJson());
        assertEquals("line", lineJson.path("type").stringValue(null));
        assertEquals(4.0, lineJson.path("data").path("datasets").get(0).path("data").get(1).asDouble());

        PieChart pie = new PieChart(
                new PieData()
                        .addLabels("x", "y")
                        .addDataset(new PieDataset().addData(5).addBackgroundColor(Color.RED).addData(7)
                                .addBackgroundColor(Color.BLUE)));
        JsonNode pieJson = MAPPER.readTree(pie.toJson());
        assertEquals("pie", pieJson.path("type").stringValue(null));
        assertEquals(2, pieJson.path("data").path("datasets").get(0).path("backgroundColor").size());
    }

    @Test
    void chartsWithoutDataOrDatasetsAreNotDrawableInsteadOfFailing() {
        assertFalse(new BarChart().isDrawable());
        assertFalse(new LineChart().isDrawable());
        assertFalse(new PieChart().isDrawable());
        assertFalse(new MixedChart().isDrawable());

        assertFalse(new BarChart(new BarData(), new BarOptions()).isDrawable(), "no labels, no datasets");
        assertFalse(new LineChart(new LineData(), new LineOptions()).isDrawable());
        BarData noPoints = new BarData().addLabel("A").addDataset(new BarDataset().setLabel("empty"));
        assertFalse(new BarChart(noPoints).isDrawable(), "dataset without data points");
        assertTrue(sampleBar().isDrawable());
    }

    @Test
    void datasetReferencingAMissingAxisIsNotDrawable() {
        BarData data = new BarData().addLabel("A").addDataset(new BarDataset().setData(1).setYAxisID("right"));
        assertFalse(new BarChart(data, new BarOptions()).isDrawable());
    }

    @Test
    void emptyLabelAndDatasetCollectionsSerialiseAsEmptyArraysOrAreOmitted() {
        JsonNode json = MAPPER.readTree(new BarChart(new BarData(), new BarOptions()).toJson());
        assertEquals("bar", json.path("type").stringValue(null));
        JsonNode data = json.path("data");
        assertTrue(!data.has("labels") || data.path("labels").size() == 0, data.toString());
        assertTrue(!data.has("datasets") || data.path("datasets").size() == 0, data.toString());
    }
}
