package org.ungs.cli;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.aeonbits.owner.ConfigFactory;

/**
 * Loads the bundled simulation configuration, optionally overridden by an external properties file.
 */
public final class SimulationConfigLoaderFactory {

  public static final String CONFIG_PATH_PROPERTY = "simulation.config";
  public static final String CONFIG_PATH_ENVIRONMENT_VARIABLE = "SIMULATION_CONFIG";

  private SimulationConfigLoaderFactory() {}

  public static SimulationConfigLoader load() {
    Path externalConfig = selectedExternalConfig();
    if (externalConfig == null) {
      return ConfigFactory.create(SimulationConfigLoader.class);
    }

    if (!Files.isRegularFile(externalConfig)) {
      throw new IllegalArgumentException(
          "Selected simulation configuration file does not exist or is not a regular file: "
              + externalConfig);
    }

    Properties overrides = new Properties();
    try (InputStream input = Files.newInputStream(externalConfig)) {
      overrides.load(input);
    } catch (IOException e) {
      throw new IllegalArgumentException(
          "Could not read selected simulation configuration file: " + externalConfig, e);
    }

    // OWNER imports have higher priority than the @Config.Sources classpath defaults.
    return ConfigFactory.create(SimulationConfigLoader.class, overrides);
  }

  public static InputStream openEffectiveProperties() throws IOException {
    Path externalConfig = selectedExternalConfig();
    if (externalConfig != null) {
      return Files.newInputStream(externalConfig);
    }

    InputStream input =
        SimulationConfigLoaderFactory.class
            .getClassLoader()
            .getResourceAsStream("application.properties");
    if (input == null) {
      throw new IOException("Bundled application.properties was not found on the classpath");
    }
    return input;
  }

  private static Path selectedExternalConfig() {
    String configuredPath = System.getProperty(CONFIG_PATH_PROPERTY);
    if (configuredPath == null || configuredPath.isBlank()) {
      configuredPath = System.getenv(CONFIG_PATH_ENVIRONMENT_VARIABLE);
    }
    if (configuredPath == null || configuredPath.isBlank()) {
      return null;
    }
    return Path.of(configuredPath).toAbsolutePath().normalize();
  }
}
