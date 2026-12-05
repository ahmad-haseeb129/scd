package hadithdb.server;

import java.rmi.NoSuchObjectException;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.ExportException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import hadithdb.bll.BLLFacade;
import hadithdb.dal.AbstractDAOFactory;
import hadithdb.dal.DALFacade;
import hadithdb.dal.DBConnection;
import hadithdb.dto.ContractVersionDTO;
import hadithdb.exception.ConfigurationException;
import hadithdb.exception.DataAccessException;
import hadithdb.remote.IRemoteHadithFacade;

/**
 * The Hadith server process (WP-02, AR-SV-01, AR-SV-02, AR-SV-10, AR-DP-08).
 *
 * It is the only process that opens the database: it builds the DAL and the business layer once,
 * exports one {@link RemoteHadithFacade} and binds it in the RMI registry under the configured
 * name. Clients only ever see that facade's contract and its DTOs.
 *
 * Start it with {@code java hadithdb.server.HadithServer} in the folder holding
 * {@code config.properties} (database) and, optionally, {@code server.properties} (network). It
 * runs until the process is stopped; a shutdown hook unbinds the service and releases the exported
 * object, so clients get a clean "server unavailable" rather than a half-dead stub.
 */
public final class HadithServer {

    private static final Logger LOG = Logger.getLogger(HadithServer.class.getName());

    private final ServerConfig config;
    private final IRemoteHadithFacade facade;

    private Registry registry;
    private boolean ownsRegistry;
    private boolean running;

    public HadithServer(ServerConfig config, IRemoteHadithFacade facade) {
        this.config = Objects.requireNonNull(config, "config");
        this.facade = Objects.requireNonNull(facade, "facade");
    }

    /** Exports the facade and binds it in the registry; returns once clients can connect. */
    public synchronized void start() throws RemoteException {
        if (running) {
            return;
        }
        if (config.getServerHost() != null) {
            System.setProperty("java.rmi.server.hostname", config.getServerHost());
        }
        IRemoteHadithFacade stub =
                (IRemoteHadithFacade) UnicastRemoteObject.exportObject(facade, config.getObjectPort());
        try {
            registry = openRegistry(config.getRegistryPort());
            registry.rebind(config.getServiceName(), stub);
        } catch (RemoteException | RuntimeException e) {
            unexport();
            closeRegistry();
            throw e;
        }
        running = true;
        LOG.info(() -> "Hadith server ready: " + config + ", contract version "
                + ContractVersionDTO.current().getVersion());
    }

    /** Unbinds the service and releases the exported facade; safe to call more than once. */
    public synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        try {
            registry.unbind(config.getServiceName());
        } catch (NotBoundException e) {
            LOG.fine("Service was already unbound.");
        } catch (RemoteException e) {
            LOG.log(Level.WARNING, "Could not unbind " + config.getServiceName(), e);
        }
        unexport();
        closeRegistry();
        LOG.info("Hadith server stopped.");
    }

    public synchronized boolean isRunning() {
        return running;
    }

    /** The registry this server is bound in; for tests and diagnostics. */
    synchronized Registry registry() {
        return registry;
    }

    private Registry openRegistry(int port) throws RemoteException {
        try {
            Registry created = LocateRegistry.createRegistry(port);
            ownsRegistry = true;
            return created;
        } catch (ExportException alreadyThere) {
            // Another registry already listens on this port (e.g. a stand-alone rmiregistry); use it.
            LOG.info(() -> "Using the RMI registry already running on port " + port + ".");
            ownsRegistry = false;
            return LocateRegistry.getRegistry(port);
        }
    }

    private void unexport() {
        try {
            UnicastRemoteObject.unexportObject(facade, true);
        } catch (NoSuchObjectException e) {
            LOG.fine("Facade was not exported.");
        }
    }

    private void closeRegistry() {
        if (ownsRegistry && registry != null) {
            try {
                UnicastRemoteObject.unexportObject(registry, true);
            } catch (NoSuchObjectException e) {
                LOG.fine("Registry was already closed.");
            }
        }
        registry = null;
        ownsRegistry = false;
    }

    /** Builds the server from the configuration files: database, DAL, business layer, facade. */
    public static HadithServer fromConfiguration() {
        ServerConfig config = ServerConfig.load();
        DBConnection.initializeSchema();
        BLLFacade business = new BLLFacade(new DALFacade(AbstractDAOFactory.getInstance()));
        return new HadithServer(config, new RemoteHadithFacade(business));
    }

    public static void main(String[] args) throws InterruptedException {
        HadithServer server;
        try {
            server = fromConfiguration();
            server.start();
        } catch (ConfigurationException | DataAccessException e) {
            LOG.log(Level.SEVERE, "The Hadith server could not start: " + e.getMessage(), e);
            return;
        } catch (RemoteException e) {
            LOG.log(Level.SEVERE, "The Hadith server could not open its network port. "
                    + "Check that the configured ports are free.", e);
            return;
        }
        HadithServer running = server;
        Runtime.getRuntime().addShutdownHook(new Thread(running::stop, "hadith-server-shutdown"));
        // The RMI runtime keeps non-daemon threads alive; this only waits for an orderly stop.
        synchronized (HadithServer.class) {
            while (running.isRunning()) {
                HadithServer.class.wait(60_000);
            }
        }
    }
}
