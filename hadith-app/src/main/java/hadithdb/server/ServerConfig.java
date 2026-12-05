package hadithdb.server;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

import hadithdb.exception.ConfigurationException;

/**
 * RMI network settings of the Hadith server (AR-SV-01, AR-SV-02, AR-SV-11, AR-DP-01).
 *
 * Read from {@code server.properties} in the working directory, and every value can be overridden
 * on the command line with the same key as a system property, for example
 * {@code -Drmi.registry.port=2099}. Database settings stay in {@code config.properties}: they are
 * server-only and never part of this file or of anything sent to a client (AR-DP-02).
 *
 * Keys:
 * <ul>
 * <li>{@code rmi.registry.port}: port of the RMI registry, default 1099.</li>
 * <li>{@code rmi.service.name}: name the facade is bound under, default {@code HadithService}.</li>
 * <li>{@code rmi.server.host}: hostname or IP address advertised to clients on other machines; empty
 * means the JVM's own choice, which is fine on one machine but often wrong across a network.</li>
 * <li>{@code rmi.object.port}: fixed port for the exported facade so a firewall rule can allow it;
 * 0 means any free port.</li>
 * </ul>
 */
public final class ServerConfig {

    public static final String FILE_NAME = "server.properties";
    public static final String REGISTRY_PORT = "rmi.registry.port";
    public static final String SERVICE_NAME = "rmi.service.name";
    public static final String SERVER_HOST = "rmi.server.host";
    public static final String OBJECT_PORT = "rmi.object.port";

    public static final int DEFAULT_REGISTRY_PORT = 1099;
    public static final String DEFAULT_SERVICE_NAME = "HadithService";

    private final int registryPort;
    private final String serviceName;
    private final String serverHost;
    private final int objectPort;

    private ServerConfig(int registryPort, String serviceName, String serverHost, int objectPort) {
        this.registryPort = registryPort;
        this.serviceName = serviceName;
        this.serverHost = serverHost;
        this.objectPort = objectPort;
    }

    /** Settings from {@code server.properties} (optional) overridden by system properties. */
    public static ServerConfig load() {
        Properties file = new Properties();
        Path path = Paths.get(FILE_NAME);
        if (Files.isRegularFile(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                file.load(in);
            } catch (IOException e) {
                throw new ConfigurationException("Cannot read " + FILE_NAME + ".", e);
            }
        }
        return from(file, System.getProperties());
    }

    /** Settings from the given values; {@code overrides} wins over {@code file}. */
    public static ServerConfig from(Properties file, Properties overrides) {
        int registryPort = port(value(file, overrides, REGISTRY_PORT), DEFAULT_REGISTRY_PORT, REGISTRY_PORT, 1);
        int objectPort = port(value(file, overrides, OBJECT_PORT), 0, OBJECT_PORT, 0);
        String name = value(file, overrides, SERVICE_NAME);
        if (name == null) {
            name = DEFAULT_SERVICE_NAME;
        } else if (name.contains("/") || name.contains(" ")) {
            throw new ConfigurationException(SERVICE_NAME + " must be a single word without '/' or spaces.", null);
        }
        String host = value(file, overrides, SERVER_HOST);
        return new ServerConfig(registryPort, name, host, objectPort);
    }

    private static String value(Properties file, Properties overrides, String key) {
        String value = overrides == null ? null : overrides.getProperty(key);
        if (value == null || value.isBlank()) {
            value = file == null ? null : file.getProperty(key);
        }
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static int port(String text, int fallback, String key, int minimum) {
        if (text == null) {
            return fallback;
        }
        try {
            int port = Integer.parseInt(text);
            if (port < minimum || port > 65535) {
                throw new ConfigurationException(key + " must be a port number from " + minimum + " to 65535.", null);
            }
            return port;
        } catch (NumberFormatException e) {
            throw new ConfigurationException(key + " must be a whole number, not \"" + text + "\".", e);
        }
    }

    public int getRegistryPort() {
        return registryPort;
    }

    public String getServiceName() {
        return serviceName;
    }

    /** The advertised hostname, or null to let the JVM choose. */
    public String getServerHost() {
        return serverHost;
    }

    /** The port the facade is exported on; 0 means any free port. */
    public int getObjectPort() {
        return objectPort;
    }

    @Override
    public String toString() {
        return "registry port " + registryPort + ", service \"" + serviceName + "\", host "
                + (serverHost == null ? "(JVM default)" : serverHost) + ", object port "
                + (objectPort == 0 ? "(any)" : String.valueOf(objectPort));
    }
}
