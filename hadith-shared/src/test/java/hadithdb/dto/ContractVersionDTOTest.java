package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.io.ObjectStreamClass;

import org.junit.jupiter.api.Test;

class ContractVersionDTOTest {

    @Test
    void currentReturnsExpectedContractVersion() {

        ContractVersionDTO version =
                ContractVersionDTO.current();

        assertEquals(ContractVersionDTO.CURRENT_VERSION,
                version.getVersion());
    }

    @Test
    void identicalVersionsAreCompatible() {

        ContractVersionDTO client =
                new ContractVersionDTO(1);

        ContractVersionDTO server =
                new ContractVersionDTO(1);

        assertTrue(client.isCompatibleWith(server));
        assertTrue(server.isCompatibleWith(client));
    }

    @Test
    void differentVersionsAreIncompatible() {

        ContractVersionDTO client =
                new ContractVersionDTO(1);

        ContractVersionDTO server =
                new ContractVersionDTO(2);

        assertFalse(client.isCompatibleWith(server));
        assertFalse(server.isCompatibleWith(client));
    }

    @Test
    void nullVersionIsIncompatible() {

        ContractVersionDTO version =
                ContractVersionDTO.current();

        assertFalse(version.isCompatibleWith(null));
    }

    @Test
    void invalidVersionsAreRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ContractVersionDTO(0));

        assertThrows(
                IllegalArgumentException.class,
                () -> new ContractVersionDTO(-1));
    }

    @Test
    void contractVersionSurvivesSerialization()
            throws Exception {

        ContractVersionDTO original =
                ContractVersionDTO.current();

        ContractVersionDTO restored =
                roundTrip(original, ContractVersionDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getVersion(),
                restored.getVersion());

        assertTrue(original.isCompatibleWith(restored));
    }

    @Test
    void contractVersionHasExpectedSerialVersionUID() {

        assertEquals(
                1L,
                ObjectStreamClass
                        .lookup(ContractVersionDTO.class)
                        .getSerialVersionUID()
        );
    }

    @Test
    void contractVersionProvidesReadableDescription() {

        ContractVersionDTO version =
                new ContractVersionDTO(2);

        assertEquals("Contract version 2",
                version.toString());
    }
}