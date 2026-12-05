package hadithdb.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.ServerSocket;
import java.rmi.NotBoundException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Properties;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import hadithdb.dto.ContractVersionDTO;
import hadithdb.dto.DeletionPreviewDTO;
import hadithdb.dto.DeletionTarget;
import hadithdb.dto.FailureCode;
import hadithdb.dto.TopicDTO;
import hadithdb.remote.IRemoteHadithFacade;
import hadithdb.remote.RemoteBusinessException;

/**
 * WP-02 completion check: the server starts on its own, binds the configured service, and reads,
 * writes and failures all cross a real RMI boundary (over the stub data layer, no MySQL needed).
 */
class HadithServerRmiTest {

    private static final String SERVICE = "HadithServiceTest";

    private StubServerDAL dal;
    private HadithServer server;
    private int port;

    @BeforeEach
    void start() throws Exception {
        port = freePort();
        Properties settings = new Properties();
        settings.setProperty(ServerConfig.REGISTRY_PORT, String.valueOf(port));
        settings.setProperty(ServerConfig.SERVICE_NAME, SERVICE);
        settings.setProperty(ServerConfig.SERVER_HOST, "127.0.0.1");
        dal = new StubServerDAL();
        server = new HadithServer(ServerConfig.from(settings, null),
                new RemoteHadithFacade(new StubServerBLL(dal)));
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private IRemoteHadithFacade lookUp() throws Exception {
        Registry registry = LocateRegistry.getRegistry("127.0.0.1", port);
        return (IRemoteHadithFacade) registry.lookup(SERVICE);
    }

    @Test
    void aClientFindsTheServiceAndChecksTheContractVersion() throws Exception {
        assertTrue(server.isRunning());
        assertTrue(ContractVersionDTO.current().isCompatibleWith(lookUp().getContractVersion()));
    }

    @Test
    void readsAndWritesRoundTripThroughTheServer() throws Exception {
        IRemoteHadithFacade remote = lookUp();
        int id = remote.createTopic(new TopicDTO(0, "Knowledge", "Ilm"));
        TopicDTO seen = remote.getTopic(id);
        assertEquals("Knowledge", seen.getName());

        remote.updateTopic(seen, new TopicDTO(id, "Knowledge (Ilm)", seen.getDescription()));
        assertEquals("Knowledge (Ilm)", dal.topics.get(id).getName(), "the write reached the data layer");

        DeletionPreviewDTO preview = remote.previewDeletion(DeletionTarget.TOPIC, id);
        remote.confirmDeletion(preview.getConfirmationToken());
        assertTrue(remote.listTopics().isEmpty());
    }

    @Test
    void aBusinessFailureArrivesAsAStructuredRemoteBusinessException() throws Exception {
        IRemoteHadithFacade remote = lookUp();
        RemoteBusinessException e = assertThrows(RemoteBusinessException.class,
                () -> remote.createTopic(new TopicDTO(0, "", null)));
        assertEquals(FailureCode.VALIDATION_ERROR, e.getFailure().getCode());
        assertEquals("Name", e.getFailure().getField());
    }

    @Test
    void aDatabaseFailureReachesTheClientWithoutInternals() throws Exception {
        IRemoteHadithFacade remote = lookUp();
        dal.databaseDown = true;
        RemoteBusinessException e = assertThrows(RemoteBusinessException.class, remote::listTopics);
        assertEquals(FailureCode.SERVER_ERROR, e.getFailure().getCode());
        assertFalse(e.getFailure().getMessage().contains("jdbc"));
        assertTrue(e.getCause() == null, "no server exception is chained to the client");
    }

    @Test
    void stopUnbindsTheServiceAndIsSafeToRepeat() throws Exception {
        server.stop();
        assertFalse(server.isRunning());
        server.stop();
        Registry registry = LocateRegistry.getRegistry("127.0.0.1", port);
        assertThrows(Exception.class, () -> registry.lookup(SERVICE));
    }

    @Test
    void theServerCanBeStartedAgainAfterStopping() throws Exception {
        server.stop();
        server.start();
        assertEquals(ContractVersionDTO.CURRENT_VERSION, lookUp().getContractVersion().getVersion());
    }

    @Test
    void aSecondServerOnTheSamePortReusesTheRegistry() throws Exception {
        Properties settings = new Properties();
        settings.setProperty(ServerConfig.REGISTRY_PORT, String.valueOf(port));
        settings.setProperty(ServerConfig.SERVICE_NAME, SERVICE + "2");
        HadithServer second = new HadithServer(ServerConfig.from(settings, null),
                new RemoteHadithFacade(new StubServerBLL(new StubServerDAL())));
        second.start();
        try {
            Registry registry = LocateRegistry.getRegistry("127.0.0.1", port);
            registry.lookup(SERVICE + "2");
            registry.lookup(SERVICE);
        } finally {
            second.stop();
        }
        assertThrows(NotBoundException.class,
                () -> LocateRegistry.getRegistry("127.0.0.1", port).lookup(SERVICE + "2"));
    }
}
