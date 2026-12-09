package com.jwebmp.plugins.graphing.chartjs;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Every public concrete model class (options, data, datasets, elements) must be serialisable when empty. */
class OptionsModelSerialisationSweepTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void everyDefaultConstructibleModelClassSerialises() throws Exception {
        Path classes = Path.of(BarChart.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<String> failures = new ArrayList<>();
        int checked = 0;
        try (Stream<Path> files = Files.walk(classes.resolve("com/jwebmp/plugins/graphing/chartjs"))) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".class"))::iterator) {
                String rel = classes.relativize(file).toString().replace(java.io.File.separatorChar, '.');
                String name = rel.substring(0, rel.length() - ".class".length());
                if (name.contains("module-info") || name.contains("package-info") || name.contains("$")) {
                    continue;
                }
                Class<?> type = Class.forName(name);
                if (type.isEnum() || type.isInterface() || Modifier.isAbstract(type.getModifiers())
                        || !Modifier.isPublic(type.getModifiers()) || name.contains(".component.")
                        || name.contains(".implementations.")) {
                    continue;
                }
                try {
                    Object instance = type.getConstructor().newInstance();
                    MAPPER.writeValueAsString(instance);
                    checked++;
                } catch (NoSuchMethodException skip) {
                    // needs constructor arguments
                } catch (Exception e) {
                    Throwable root = e;
                    while (root.getCause() != null) {
                        root = root.getCause();
                    }
                    failures.add(name + ": " + root.getMessage());
                }
            }
        }
        assertTrue(checked > 60, "expected to sweep the model, only checked " + checked);
        assertTrue(failures.isEmpty(), "classes that cannot be serialised:\n" + String.join("\n", failures));
    }
}
