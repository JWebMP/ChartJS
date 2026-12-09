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
package com.jwebmp.plugins.graphing.chartjs.options;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import com.jwebmp.plugins.graphing.chartjs.options.elements.RadarElements;
import com.jwebmp.plugins.graphing.chartjs.options.scales.RadialLinearScale;
import com.jwebmp.plugins.graphing.chartjs.options.scales.Scale;
import com.jwebmp.plugins.graphing.chartjs.options.scales.ScaleShape;

@JsonInclude(Include.NON_EMPTY)
@JsonAutoDetect(
        fieldVisibility = Visibility.ANY,
        getterVisibility = Visibility.NONE,
        setterVisibility = Visibility.NONE)
public class RadarOptions extends Options<RadarOptions> {

    /**
     * Static factory, constructs a {@link Scale} implementation appropriate
     * for a {@link RadarOptions} instance.
     *
     * @return a new {@link RadialLinearScale} instance
     */
    public static RadialLinearScale scales() {
        return new RadialLinearScale();
    }

    /**
     * @see #setScale(RadialLinearScale)
     */
    private RadialLinearScale scale;

    /**
     * @see #setRadarElements(RadarElements)
     */
    private RadarElements elements;

    /**
     * @see #setScale(RadialLinearScale)
     */
    public RadialLinearScale getScale() {
        return this.scale;
    }

    /**
     * Options for the one scale used on the chart. Use this to style the ticks,
     * labels, and grid lines.
     */
    public RadarOptions setScale(RadialLinearScale scale) {
        this.scale = scale;
        return this;
    }

    /**
     * @see #setElements(RadarElements)
     */
    public RadarElements getElements() {
        return this.elements;
    }

    /**
     * Options for all line elements used on the chart, as defined in the global
     * elements, duplicated here to show Radar chart specific defaults.
     */
    public RadarOptions setElements(RadarElements elements) {
        this.elements = elements;
        return this;
    }

    /**
     * Chart.js 3 and 4 read the radial scale as {@code scales.r}; the {@code scale} option of Chart.js 2 is ignored by them, so
     * the scale is emitted under both names.
     *
     * @return the {@code scales} object with the radial scale as {@code r}, or null when no scale is set
     */
    @JsonProperty("scales")
    private java.util.Map<String, tools.jackson.databind.node.ObjectNode> radialScaleForSerialisation() {
        return scale == null ? null : java.util.Map.of("r", ScaleShape.of(scale, "r"));
    }
}
