package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class FailureCodeTest {

    @Test
    void failureCodeIsSerializableEnum() {

        assertTrue(FailureCode.class.isEnum());

        assertTrue(
                Serializable.class.isAssignableFrom(
                        FailureCode.class)
        );
    }

    @Test
    void failureCodesHaveExpectedContractNames() {

        Set<String> expected = Set.of(
                "VALIDATION_ERROR",
                "NOT_FOUND",
                "BUSINESS_RULE_VIOLATION",
                "CONFLICT",
                "LINKS_CHANGED",
                "SERVER_ERROR"
        );

        Set<String> actual =
                Arrays.stream(FailureCode.values())
                        .map(Enum::name)
                        .collect(Collectors.toSet());

        assertEquals(expected, actual);
    }

    @Test
    void allFailureCodesSurviveSerialization()
            throws Exception {

        for (FailureCode code : FailureCode.values()) {

            FailureCode restored =
                    roundTrip(code, FailureCode.class);

            assertSame(code, restored);
        }
    }
}