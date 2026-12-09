package com.jwebmp.plugins.graphing.chartjs;

import com.jwebmp.plugins.graphing.chartjs.data.BarData;
import com.jwebmp.plugins.graphing.chartjs.data.LineData;
import com.jwebmp.plugins.graphing.chartjs.data.RadarData;
import com.jwebmp.plugins.graphing.chartjs.dataset.BarDataset;
import com.jwebmp.plugins.graphing.chartjs.options.BarOptions;
import com.jwebmp.plugins.graphing.chartjs.options.LineOptions;
import com.jwebmp.plugins.graphing.chartjs.options.RadarOptions;
import com.jwebmp.plugins.graphing.chartjs.options.scales.BarScale;
import com.jwebmp.plugins.graphing.chartjs.options.scales.GridLines;
import com.jwebmp.plugins.graphing.chartjs.options.scales.LinearScale;
import com.jwebmp.plugins.graphing.chartjs.options.scales.LinearScales;
import com.jwebmp.plugins.graphing.chartjs.options.scales.RadialLinearScale;
import com.jwebmp.plugins.graphing.chartjs.options.scales.ScaleLabel;
import com.jwebmp.plugins.graphing.chartjs.options.ticks.LinearTicks;
import com.jwebmp.plugins.graphing.chartjs.options.ticks.RadialLinearTicks;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The scale model was written for Chart.js 2; Chart.js 4 silently ignores that shape. The scales must be serialised the way Chart.js 3
 * and 4 read them (verified against Chart.js in Chrome by the browser specs).
 */
class ScaleShapeTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static JsonNode scales(Chart<?, ?> chart) {
        return MAPPER.readTree(chart.toJson()).path("options").path("scales");
    }

    private static BarChart bar(BarScale scale) {
        return new BarChart(new BarData().addLabel("A").addDataset(new BarDataset().setLabel("s").setData(1)), new BarOptions().setScales(scale));
    }

    @Test
    void axesAddedToTheChartJs2ListsAreEmittedPerScaleIdWithTheLimitsOnTheScale() {
        JsonNode scales = scales(bar(new BarScale()
                .addxAxes(BarScale.xAxis().setStacked(true))
                .addyAxes(BarScale.yAxis().setStacked(true).setTicks(new LinearTicks().setMin(0).setMax(20).setStepSize(5)))));

        assertFalse(scales.has("xAxes"), scales.toString());
        assertFalse(scales.has("yAxes"), scales.toString());
        assertTrue(scales.path("x").path("stacked").asBoolean());
        assertEquals("x", scales.path("x").path("axis").asString());
        JsonNode y = scales.path("y");
        assertTrue(y.path("stacked").asBoolean());
        assertEquals(0, y.path("min").asInt(-1));
        assertEquals(20, y.path("max").asInt(-1));
        assertEquals(5, y.path("ticks").path("stepSize").asInt(-1));
        assertFalse(y.path("ticks").has("min"), "the limits are not ticks options in Chart.js 3+: " + y);
        assertFalse(y.path("ticks").has("max"), y.toString());
    }

    @Test
    void anAxisWithAnIdIsKeyedByItAndASecondAxisWithoutOneGetsTheNextFreeKey() {
        JsonNode scales = scales(bar(new BarScale()
                .addyAxes(BarScale.yAxis().setId("left"))
                .addyAxes(BarScale.yAxis())
                .addyAxes(BarScale.yAxis())
                .setY(BarScale.yAxis().setStacked(true))));

        assertEquals("[\"y\",\"left\",\"y1\",\"y2\"]", MAPPER.writeValueAsString(scales.propertyNames().stream().toList()).replace(" ", ""));
        assertTrue(scales.path("y").path("stacked").asBoolean(), "the explicit y keeps the plain key");
        assertFalse(scales.path("left").has("id"), scales.toString());
    }

    @Test
    void aScaleWrittenWithTheChartJs3ShapeIsLeftAlone() {
        JsonNode scales = scales(bar(new BarScale().setX(BarScale.xAxis().setStacked(true))
                .setY(BarScale.yAxis().setTicks(new LinearTicks().setStepSize(5)))));

        assertTrue(scales.path("x").path("stacked").asBoolean());
        assertEquals(5, scales.path("y").path("ticks").path("stepSize").asInt(-1));
        assertEquals(2, scales.size(), scales.toString());
    }

    @Test
    void gridLinesAndScaleLabelAreEmittedAsGridAndTitle() {
        LineChart chart = new LineChart(new LineData().addLabel("Jan"), new LineOptions().setScales(new LinearScales()
                .addyAxis(new LinearScale().setId("visits")
                        .setGridLines(new GridLines().setDisplay(false).setTickMarkLength(7).setOffsetGridLines(true).setDrawBorder(false))
                        .setScaleLabel(new ScaleLabel().setDisplay(true).setLabelString("Visits").setFontSize(BigDecimal.valueOf(14))))));

        JsonNode visits = scales(chart).path("visits");

        assertFalse(visits.has("gridLines"), visits.toString());
        assertFalse(visits.path("grid").path("display").asBoolean(true));
        assertEquals(7, visits.path("grid").path("tickLength").asInt(-1));
        assertTrue(visits.path("grid").path("offset").asBoolean());
        assertFalse(visits.path("border").path("display").asBoolean(true));
        assertFalse(visits.has("scaleLabel"), visits.toString());
        assertEquals("Visits", visits.path("title").path("text").asString());
        assertTrue(visits.path("title").path("display").asBoolean());
        assertEquals(14, visits.path("title").path("font").path("size").asInt(-1));
    }

    @Test
    void theRadialScaleIsEmittedAsScalesR() {
        RadarChart chart = new RadarChart(new RadarData().addLabel("p"), new RadarOptions().setScale(
                new RadialLinearScale().setTicks(new RadialLinearTicks().setMin(BigDecimal.ZERO).setMax(BigDecimal.TEN))));

        JsonNode r = scales(chart).path("r");

        assertEquals("radialLinear", r.path("type").asString());
        assertEquals(0, r.path("min").asInt(-1));
        assertEquals(10, r.path("max").asInt(-1));
    }

    @Test
    void aChartWithoutScalesEmitsNone() {
        assertTrue(scales(bar(null)).isMissingNode() || scales(bar(null)).isEmpty());
    }
}
