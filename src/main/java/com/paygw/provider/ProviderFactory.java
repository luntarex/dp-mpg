package com.paygw.provider;

import com.paygw.provider.external.SimulationControl;
import java.util.EnumMap;
import java.util.Map;

/**
 * FACTORY METHOD pattern - role: <b>Client</b> of the creators.
 * <p>
 * The single entry point for creating providers. It picks the {@link ProviderCreator}
 * for a {@link ProviderType}; the creator decides which API and adapter are made.
 * Returns bare adapters; decorators are added by {@code SystemAssembler}. Also keeps
 * each API's {@link SimulationControl} so the demo and tests can simulate failures.
 * <p>
 * One factory makes at most one provider per type, so every control belongs to
 * exactly one provider. Use a new factory for a fresh system.
 */
public class ProviderFactory {

    private final Map<ProviderType, SimulationControl> simulationControls = new EnumMap<>(ProviderType.class);

    public PaymentProvider create(ProviderType type) {
        if (simulationControls.containsKey(type)) {
            throw new IllegalStateException(type + " was already created by this factory");
        }
        ProviderCreator.Created created = creatorFor(type).create();
        simulationControls.put(type, created.control());
        return created.provider();
    }

    /** The control of the API behind the provider created for {@code type}. */
    public SimulationControl getControl(ProviderType type) {
        SimulationControl control = simulationControls.get(type);
        if (control == null) {
            throw new IllegalStateException(type + " has not been created yet");
        }
        return control;
    }

    /** No default branch: adding a ProviderType without a creator is a compile error. */
    private static ProviderCreator<?> creatorFor(ProviderType type) {
        return switch (type) {
            case QUICKPAY -> new QuickPayCreator();
            case GLOBALCARD -> new GlobalCardCreator();
            case EASYWALLET -> new EasyWalletCreator();
        };
    }
}
