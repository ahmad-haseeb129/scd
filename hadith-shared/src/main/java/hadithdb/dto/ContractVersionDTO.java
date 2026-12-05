package hadithdb.dto;

import java.io.Serializable;

public final class ContractVersionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int CURRENT_VERSION = 1;

    private final int version;

    public ContractVersionDTO(int version) {
        if (version <= 0) {
            throw new IllegalArgumentException(
                    "Contract version must be positive.");
        }

        this.version = version;
    }

    public static ContractVersionDTO current() {
        return new ContractVersionDTO(CURRENT_VERSION);
    }

    public int getVersion() {
        return version;
    }

    public boolean isCompatibleWith(ContractVersionDTO other) {
        return other != null
                && version > 0
                && version == other.version;
    }

    @Override
    public String toString() {
        return "Contract version " + version;
    }
}