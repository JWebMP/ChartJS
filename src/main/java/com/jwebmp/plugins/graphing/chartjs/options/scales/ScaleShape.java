package com.jwebmp.plugins.graphing.chartjs.options.scales;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts the scale model, which was written for Chart.js 2, to the shape that Chart.js 3 and 4 read.
 * <p>
 * Chart.js 2 took {@code scales: {xAxes: [...], yAxes: [...]}} with the minimum and maximum inside {@code ticks}, the grid in
 * {@code gridLines} and the axis title in {@code scaleLabel}. Chart.js 3+ takes one object per scale id,
 * {@code scales: {x: {...}, y: {...}}}, the limits {@code min}, {@code max}, {@code suggestedMin}, {@code suggestedMax} and
 * {@code beginAtZero} on the scale itself, the grid in {@code grid} and the axis title in {@code title}. Chart.js 4 ignores the old
 * shape without a message, so a chart modelled with the old setters lost its stacking, its limits and its grid.
 * <p>
 * An axis that has no id is keyed {@code x}, {@code y}, then {@code x1}, {@code y1} and so on; an axis with an id is keyed by
 * that id, which is what the {@code xAxisID} and {@code yAxisID} of a dataset refer to.
 */
public final class ScaleShape {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** The tick settings that moved to the scale. */
    private static final List<String> LIMITS = List.of("min", "max", "suggestedMin", "suggestedMax", "beginAtZero");

    private ScaleShape() {
    }

    /**
     * Converts one scale, written with the Chart.js 2 property names, to the Chart.js 3+ names.
     *
     * @param scale the scale model, which may be null
     * @param axis  {@code x}, {@code y} or {@code r}, the axis that the scale lies on, or null when unknown
     * @return the scale as a Chart.js 3+ object, null when the scale is null
     */
    public static ObjectNode of(Object scale, String axis) {
        if (scale == null) {
            return null;
        }
        ObjectNode node = MAPPER.valueToTree(scale);
        if (node.get("ticks") instanceof ObjectNode ticks) {
            for (String limit : LIMITS) {
                if (ticks.has(limit)) {
                    JsonNode value = ticks.remove(limit);
                    if (!node.has(limit)) {
                        node.set(limit, value);
                    }
                }
            }
            if (ticks.isEmpty()) {
                node.remove("ticks");
            }
        }
        if (node.has("gridLines")) {
            ObjectNode grid = (ObjectNode) node.remove("gridLines");
            rename(grid, "tickMarkLength", "tickLength");
            rename(grid, "offsetGridLines", "offset");
            if (grid.has("drawBorder")) {
                JsonNode drawBorder = grid.remove("drawBorder");
                if (!node.has("border")) {
                    node.putObject("border").set("display", drawBorder);
                }
            }
            // the zero line has no counterpart: Chart.js 3+ colours single lines through scriptable options
            grid.remove("zeroLineWidth");
            grid.remove("zeroLineColor");
            if (!node.has("grid")) {
                node.set("grid", grid);
            }
        }
        if (node.has("scaleLabel")) {
            ObjectNode label = (ObjectNode) node.remove("scaleLabel");
            ObjectNode title = node.has("title") && node.get("title") instanceof ObjectNode existing ? existing : MAPPER.createObjectNode();
            move(label, "display", title, "display");
            move(label, "labelString", title, "text");
            move(label, "fontColor", title, "color");
            ObjectNode font = MAPPER.createObjectNode();
            move(label, "fontFamily", font, "family");
            move(label, "fontSize", font, "size");
            move(label, "fontStyle", font, "style");
            if (!font.isEmpty()) {
                title.set("font", font);
            }
            node.set("title", title);
        }
        if (axis != null && !node.has("axis") && !"r".equals(axis)) {
            node.put("axis", axis);
        }
        return node;
    }

    /**
     * Builds the {@code scales} entries for the axes of a chart: the explicit {@code x} and {@code y} first, then the axes listed
     * in the Chart.js 2 {@code xAxes} and {@code yAxes}, each under its id or under the first free of {@code x}, {@code x1},
     * {@code x2}... and {@code y}, {@code y1}...
     *
     * @param x      the explicit x scale, may be null
     * @param y      the explicit y scale, may be null
     * @param xAxes  the scales in the Chart.js 2 {@code xAxes} list
     * @param yAxes  the scales in the Chart.js 2 {@code yAxes} list
     * @return the entries keyed by scale id, empty when no axis is configured
     */
    public static Map<String, ObjectNode> entries(Object x, Object y, List<?> xAxes, List<?> yAxes) {
        Map<String, ObjectNode> out = new LinkedHashMap<>();
        add(out, x == null ? null : List.of(x), "x");
        add(out, y == null ? null : List.of(y), "y");
        add(out, xAxes, "x");
        add(out, yAxes, "y");
        return out;
    }

    private static void add(Map<String, ObjectNode> out, List<?> axes, String axis) {
        if (axes == null) {
            return;
        }
        for (Object scale : axes) {
            ObjectNode node = of(scale, axis);
            if (node == null) {
                continue;
            }
            String key = node.has("id") ? node.get("id").asString() : null;
            if (key == null || key.isEmpty()) {
                key = axis;
                for (int i = 1; out.containsKey(key); i++) {
                    key = axis + i;
                }
            }
            node.remove("id");
            out.put(key, node);
        }
    }

    private static void rename(ObjectNode node, String from, String to) {
        if (node.has(from)) {
            JsonNode value = node.remove(from);
            if (!node.has(to)) {
                node.set(to, value);
            }
        }
    }

    private static void move(ObjectNode from, String fromKey, ObjectNode to, String toKey) {
        if (from.has(fromKey)) {
            to.set(toKey, from.remove(fromKey));
        }
    }
}
