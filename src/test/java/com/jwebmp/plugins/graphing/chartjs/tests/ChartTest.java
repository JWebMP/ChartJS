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

import java.io.IOException;

import com.jwebmp.plugins.graphing.chartjs.Chart;
import com.jwebmp.plugins.graphing.chartjs.tests.util.Opener;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Abstract superclass for chart type specific test
 */
public abstract class ChartTest {

    public abstract Chart createChart();

    @Test
    public void chartTest() throws IOException {
        Chart chart = createChart();

        if (!chart.isDrawable()) {
            // random test data may be too sparse for the chart type; the contract is then a clear rejection
            assertThrows(IllegalArgumentException.class, chart::toJson, "undrawable chart must refuse to serialise");
            return;
        }
        Opener.inBrowser(chart);

        // toJson may legitimately contain raw JavaScript callbacks, so assert on the text rather than parse it
        String json = chart.toJson();
        assertTrue(json.contains("\"type\""), "serialised chart must declare its type: " + json);
        assertTrue(json.contains("\"" + chart.getType() + "\""), "serialised chart type must be " + chart.getType());
        assertTrue(json.contains("\"data\""), "serialised chart must carry its data: " + json);
    }
}
