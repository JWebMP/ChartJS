package com.jwebmp.plugins.graphing.chartjs;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.base.html.Canvas;
import com.jwebmp.core.base.html.DivSimple;
import com.jwebmp.core.base.html.Script;
import com.jwebmp.plugins.graphing.chartjs.component.ChartJSPageConfigurator;
import com.jwebmp.plugins.graphing.chartjs.data.BarData;
import com.jwebmp.plugins.graphing.chartjs.data.Data;
import com.jwebmp.plugins.graphing.chartjs.data.DoughnutData;
import com.jwebmp.plugins.graphing.chartjs.data.LineData;
import com.jwebmp.plugins.graphing.chartjs.data.PieData;
import com.jwebmp.plugins.graphing.chartjs.data.PolarData;
import com.jwebmp.plugins.graphing.chartjs.data.RadarData;
import com.jwebmp.plugins.graphing.chartjs.dataset.BarDataset;
import com.jwebmp.plugins.graphing.chartjs.dataset.DoughnutDataset;
import com.jwebmp.plugins.graphing.chartjs.dataset.LineDataset;
import com.jwebmp.plugins.graphing.chartjs.dataset.PieDataset;
import com.jwebmp.plugins.graphing.chartjs.dataset.PolarDataset;
import com.jwebmp.plugins.graphing.chartjs.dataset.RadarDataset;
import com.jwebmp.plugins.graphing.chartjs.options.BarOptions;
import com.jwebmp.plugins.graphing.chartjs.options.LineOptions;
import com.jwebmp.plugins.graphing.chartjs.options.RadarOptions;
import com.jwebmp.plugins.graphing.chartjs.options.scales.GridLines;
import com.jwebmp.plugins.graphing.chartjs.options.scales.RadialLinearScale;
import com.jwebmp.plugins.graphing.chartjs.options.scales.ScaleLabel;
import com.jwebmp.plugins.graphing.chartjs.options.ticks.RadialLinearTicks;
import com.jwebmp.plugins.graphing.chartjs.options.scales.BarScale;
import com.jwebmp.plugins.graphing.chartjs.options.scales.LinearScale;
import com.jwebmp.plugins.graphing.chartjs.options.scales.LinearScales;
import com.jwebmp.plugins.graphing.chartjs.options.ticks.LinearTicks;
import com.jwebmp.testing.BrowserFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes the page the headless-browser specs in {@code src/test/browser} drive in Chrome (run them with
 * {@code node ../../testlib/browser/run.mjs .} after this test).
 * <p>
 * The Chart.js plugin only exists as a generated Angular component: the Java chart model is serialised with
 * {@link Chart#toJson()}, pushed over the event bus, and ng2-charts hands that object to {@code new Chart(canvas, config)}.
 * The fixture therefore contains one canvas per chart, rendered with the real page, and the exact {@code toJson()} of each chart
 * in {@code window.chartConfigs}, and the spec constructs a real Chart.js from it. The npm dependencies are the plugin's
 * {@code @TsDependency} declarations, and Chart.js is loaded from its UMD build, which the Angular build replaces by an import.
 */
class ChartJSBrowserFixtureTest {

    private static BarChart bar() {
        return new BarChart(
                new BarData().addLabel("A").addLabel("B").addLabel("C")
                        .addDataset(new BarDataset().setLabel("sales").setData(3, 5, 4))
                        .addDataset(new BarDataset().setLabel("cost").setData(2, 3, 1)),
                new BarOptions());
    }

    /** Stacked bar with a fixed value axis, built the way the plugin's own StackedBarTest builds it: arrays of axes. */
    private static BarChart barStackedWithAxisArrays() {
        BarChart chart = bar();
        chart.getOptions().setScales(new BarScale()
                .addxAxes(BarScale.xAxis().setStacked(true))
                .addyAxes(BarScale.yAxis().setTicks(new LinearTicks().setMin(0).setMax(20).setStepSize(5)).setStacked(true)));
        return chart;
    }

    /** The same chart with the Chart.js 3+ shape of the scales: one object per scale id. */
    private static BarChart barStackedWithScaleIds() {
        BarChart chart = bar();
        chart.getOptions().setScales(new BarScale()
                .setX(BarScale.xAxis().setStacked(true))
                .setY(BarScale.yAxis().setTicks(new LinearTicks().setStepSize(5)).setStacked(true)));
        return chart;
    }

    /** A line chart whose dataset is drawn against the scale with the id {@code visits}. */
    private static LineChart lineWith(LineOptions options) {
        return new LineChart(new LineData().addLabel("Jan").addLabel("Feb").addLabel("Mar")
                .addDataset(new LineDataset().setLabel("visits").setYAxisID("visits").setData(65d, 59d, 80d)), options);
    }

    private static LineChart line(LineOptions options) {
        return new LineChart(new LineData().addLabel("Jan").addLabel("Feb").addLabel("Mar")
                .addDataset(new LineDataset().setLabel("visits").setData(65d, 59d, 80d)), options);
    }

    @Test
    @DisplayName("Charts of every supported type, empty and scaled, for the browser")
    void chartsFixture() {
        Map<String, Chart<?, ?>> charts = new LinkedHashMap<>();
        charts.put("bar", bar());
        charts.put("barHorizontal", bar().setHorizontal());
        charts.put("barStackedAxisArrays", barStackedWithAxisArrays());
        charts.put("barStackedScaleIds", barStackedWithScaleIds());
        charts.put("line", line(new LineOptions()));
        charts.put("lineAxisArrays", line(new LineOptions().setScales(new LinearScales()
                .addyAxis(new LinearScale().setTicks(new LinearTicks().setMin(0).setMax(100).setStepSize(25))))));
        charts.put("lineAxisIds", lineWith(new LineOptions().setScales(new LinearScales()
                .addyAxis(new LinearScale().setId("visits")
                        .setTicks(new LinearTicks().setMin(0).setMax(200))
                        .setGridLines(new GridLines().setDisplay(false))
                        .setScaleLabel(new ScaleLabel().setDisplay(true).setLabelString("Visits per month"))))));
        charts.put("radarScale", new RadarChart(new RadarData().addLabel("p").addLabel("q").addLabel("r")
                .addDataset(new RadarDataset().setLabel("skill").setData(1d, 2d, 3d)),
                new RadarOptions().setScale(new RadialLinearScale().setTicks(new RadialLinearTicks().setMin(BigDecimal.ZERO).setMax(BigDecimal.TEN)))));
        charts.put("pie", new PieChart(new PieData().addLabel("x").addLabel("y")
                .addDataset(new PieDataset().setLabel("share").setData(30, 70))));
        charts.put("doughnut", new DoughnutChart(new DoughnutData().addLabel("x").addLabel("y")
                .addDataset(new DoughnutDataset().setLabel("share").setData(30, 70))));
        charts.put("radar", new RadarChart(new RadarData().addLabel("p").addLabel("q").addLabel("r")
                .addDataset(new RadarDataset().setLabel("skill").setData(1d, 2d, 3d))));
        charts.put("polar", new PolarChart(new PolarData().addLabel("p").addLabel("q")
                .addDataset(new PolarDataset().setLabel("area").setData(4, 6))));
        charts.put("mixed", new MixedChart(new Data().addLabel("a").addLabel("b")
                .addDataset(new LineDataset().setLabel("line").setData(4.0, 2.0))
                .addDataset(new BarDataset().setLabel("bar").setData(2.0, 3.0))));
        charts.put("barNoDatasets", new BarChart(new BarData().addLabel("A").addLabel("B"), new BarOptions()));
        charts.put("barEmptyData", new BarChart(new BarData().addLabel("A").addDataset(new BarDataset().setLabel("none")), new BarOptions()));
        charts.put("lineNoData", new LineChart(new LineData(), new LineOptions()));

        Page<?> page = new Page<>();
        page.getOptions().setDynamicRender(false);
        page.getOptions().setTitle("Chart.js");
        DivSimple<?> body = new DivSimple<>();
        StringBuilder script = new StringBuilder("window.chartConfigs = {");
        boolean first = true;
        for (Map.Entry<String, Chart<?, ?>> e : charts.entrySet()) {
            body.add(new Canvas<>().setID(e.getKey()));
            script.append(first ? "" : ",").append('"').append(e.getKey()).append("\":").append(e.getValue().toJson());
            first = false;
        }
        script.append("};");
        page.getBody().add(body);
        page.getBody().add(new Script<>().setText(script.toString()));

        Map<String, String> dependencies = new TreeMap<>();
        for (TsDependency d : ChartJSPageConfigurator.class.getAnnotationsByType(TsDependency.class)) {
            dependencies.put(d.value(), d.version());
        }
        assertTrue(dependencies.containsKey("chart.js"), dependencies.toString());
        assertEquals("^4.6.3", dependencies.get("chart.js"));

        String html = page.toString(true);
        assertTrue(html.indexOf("</head>") > 0 && html.indexOf("</head>") < html.indexOf("<body"), "head must precede the body: " + html);
        // the Angular build imports chart.js; a browser page loads the UMD build of the same package
        html = html.replace("</head>", "<script src=\"/node_modules/chart.js/dist/chart.umd.js\"></script>\n</head>");
        BrowserFixture.write("chartjs-charts", html, dependencies);
    }
}
