package com.jwebmp.plugins.graphing.chartjs;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.angular.client.annotations.boot.NgBootImportProvider;
import com.jwebmp.core.base.angular.client.annotations.boot.NgBootImportReference;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.plugins.graphing.chartjs.component.ChartJSPageConfigurator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ChartJSPageConfiguratorTest {

    @AfterEach
    void restore() {
        ChartJSPageConfigurator.enabled = true;
    }

    @Test
    void contributesChartJsAndNg2ChartsFromNpm() {
        Map<String, String> deps = new HashMap<>();
        for (TsDependency d : ChartJSPageConfigurator.class.getAnnotationsByType(TsDependency.class)) {
            deps.put(d.value(), d.version());
        }
        assertEquals(Map.of("chart.js", "^4.6.3", "ng2-charts", "^11.0.0"), deps);
    }

    @Test
    void registersDefaultChartTypesAtBoot() {
        assertEquals(
                "provideCharts(withDefaultRegisterables())",
                ChartJSPageConfigurator.class.getAnnotation(NgBootImportProvider.class).value());
        Map<String, String> refs = new HashMap<>();
        for (NgBootImportReference r : ChartJSPageConfigurator.class.getAnnotationsByType(NgBootImportReference.class)) {
            refs.put(r.value(), r.reference());
        }
        assertEquals("ng2-charts", refs.get("provideCharts"));
        assertEquals("ng2-charts", refs.get("withDefaultRegisterables"));
    }

    @Test
    void isServiceRegisteredAndCanBeDisabled() throws Exception {
        try (var in = ChartJSPageConfigurator.class.getResourceAsStream(
                "/META-INF/services/com.jwebmp.core.services.IPageConfigurator")) {
            assertNotNull(in);
            assertTrue(new String(in.readAllBytes()).contains(ChartJSPageConfigurator.class.getName()));
        }
        ChartJSPageConfigurator configurator = new ChartJSPageConfigurator();
        assertTrue(configurator.enabled());
        ChartJSPageConfigurator.enabled = false;
        assertFalse(configurator.enabled());
        Page<?> page = new Page<>();
        assertSame(page, configurator.configure(page));
    }
}
