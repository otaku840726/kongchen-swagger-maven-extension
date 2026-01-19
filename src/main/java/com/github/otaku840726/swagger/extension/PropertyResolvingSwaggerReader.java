package com.github.otaku840726.swagger.extension;

import com.github.kongchen.swagger.docgen.GenerateException;
import com.github.kongchen.swagger.docgen.reader.ClassSwaggerReader;
import com.github.kongchen.swagger.docgen.reader.SpringMvcApiReader;
import io.swagger.models.Path;
import io.swagger.models.Swagger;
import org.apache.commons.lang3.StringUtils;
import org.apache.maven.plugin.logging.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Custom Reader to resolve placeholders like ${DB_NAME} in swagger paths.
 * It simulates Spring Boot property loading:
 * 1. Load application.properties (Base)
 * 2. If -Denv=xxx is set, load application-xxx.properties and override base values.
 */
public class PropertyResolvingSwaggerReader extends SpringMvcApiReader implements ClassSwaggerReader {

    private final Pattern variablePattern = Pattern.compile("\\$\\{([\\w.-_]+)}");

    public PropertyResolvingSwaggerReader(Swagger swagger, Log log) {
        super(swagger, log);
    }

    @Override
    public Swagger read(Set<Class<?>> classes) throws GenerateException {
        Swagger swagger = super.read(classes);
        String userDir = System.getProperty("user.dir");
        Properties properties = new Properties();

        // 1. Load Base: application.properties
        loadProperties(properties, new File(userDir, "src/main/resources/application.properties"));

        // 2. Load Environment Override: application-{env}.properties
        String env = System.getProperty("env"); // No default value, adhering to Spring rules
        if (StringUtils.isNotBlank(env)) {
            LOG.info("[SwaggerExtension] Active Profile detected: " + env);
            loadProperties(properties, new File(userDir, "src/main/resources/application-" + env + ".properties"));
        } else {
            LOG.info("[SwaggerExtension] No profile specified (use -Denv=dev to set one). Using default application.properties only.");
        }

        // 3. Replace placeholders
        if (!properties.isEmpty()) {
            Map<String, Path> newPaths = new HashMap<>();
            for (Map.Entry<String, Path> pathEntry : swagger.getPaths().entrySet()) {
                String oldKey = pathEntry.getKey();
                String newKey = oldKey;
                Matcher matcher = variablePattern.matcher(oldKey);

                while (matcher.find()) {
                    if (matcher.groupCount() == 1) {
                        String propertyName = matcher.group(1);
                        String propertyValue = properties.getProperty(propertyName);

                        if (propertyValue != null) {
                            String target = matcher.group();
                            newKey = newKey.replace(target, propertyValue);
                        } else {
                            // Don't warn too aggressively, maybe it's resolved elsewhere
                            LOG.debug("[SwaggerExtension] Property " + propertyName + " not found.");
                        }
                    }
                }
                newKey = StringUtils.prependIfMissing(newKey, "/");
                newPaths.put(newKey, swagger.getPaths().get(oldKey));
            }
            swagger.setPaths(newPaths);
            LOG.info("[SwaggerExtension] Placeholders resolved.");
        }

        return swagger;
    }

    private void loadProperties(Properties props, File file) {
        if (file.exists()) {
            try (FileInputStream fis = new FileInputStream(file)) {
                // Properties.load() appends/overrides existing keys, mimicking Spring behavior
                props.load(fis);
                LOG.info("[SwaggerExtension] Loaded: " + file.getName());
            } catch (IOException e) {
                LOG.warn("[SwaggerExtension] Failed to read " + file.getName() + ": " + e.getMessage());
            }
        } else {
            // Only warn if it's the base file, specific env files might not exist which is fine
            LOG.debug("[SwaggerExtension] File not found (skipping): " + file.getAbsolutePath());
        }
    }
}