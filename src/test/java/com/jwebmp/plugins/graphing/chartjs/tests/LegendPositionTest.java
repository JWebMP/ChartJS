/*
	Copyright 2020 Marceau Dewilde <m@ceau.be>

	Licensed under the Apache License, Version 2.0 (the "License");
	you may not use this file except in compliance with the License.
	You may obtain a copy of the License at

		http://www.apache.org/licenses/LICENSE-2.0

	Unless required by applicable law or agreed to in writing, software
	distributed under the License is distributed on an "AS IS" BASIS,
	WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
	See the License for the specific language governing permissions and
	limitations under the License.
*/
package com.jwebmp.plugins.graphing.chartjs.tests;

import com.jwebmp.plugins.graphing.chartjs.PieChart;
import com.jwebmp.plugins.graphing.chartjs.color.Color;
import com.jwebmp.plugins.graphing.chartjs.data.PieData;
import com.jwebmp.plugins.graphing.chartjs.dataset.PieDataset;
import com.jwebmp.plugins.graphing.chartjs.options.Legend;
import com.jwebmp.plugins.graphing.chartjs.options.PieOptions;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.BooleanNode;
import tools.jackson.databind.node.StringNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class LegendPositionTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    public void serializesVisibleBottomLegend() {
        JsonNode legend = serializedLegend(new Legend().setDisplay(true).setPosition(Legend.Position.BOTTOM));

        assertEquals(BooleanNode.TRUE, legend.get("display"));
        assertEquals(StringNode.valueOf("bottom"), legend.get("position"));
    }

    @Test
    public void serializesHiddenLeftLegend() {
        JsonNode legend = serializedLegend(new Legend().setDisplay(false).setPosition(Legend.Position.LEFT));

        assertEquals(BooleanNode.FALSE, legend.get("display"));
        assertEquals(StringNode.valueOf("left"), legend.get("position"));
    }

    @Test
    public void omitsUnsetLegendPosition() {
        JsonNode legend = serializedLegend(new Legend().setDisplay(true));

        assertEquals(BooleanNode.TRUE, legend.get("display"));
        assertFalse(legend.has("position"), "Unset legend position should be omitted");
    }

    private static JsonNode serializedLegend(Legend legend) {
        PieDataset dataset = new PieDataset()
                .addData(12)
                .addBackgroundColor(Color.RED)
                .addData(19)
                .addBackgroundColor(Color.GREEN)
                .addData(1)
                .addBackgroundColor(Color.BLUE);
        PieData data = new PieData().addDataset(dataset).addLabels("first", "second", "third");
        PieChart chart = new PieChart(data, new PieOptions().setLegend(legend));

        return MAPPER.readTree(chart.toJson()).at("/options/legend");
    }
}
