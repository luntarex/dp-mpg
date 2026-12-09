package com.paygw.provider;

import com.paygw.provider.external.SimulatedApi;
import com.paygw.provider.external.SimulationControl;

/**
 * FACTORY METHOD pattern - role: <b>Creator</b>.
 * <p>
 * {@link #create()} is the same for every provider: make the (simulated) API, wrap it
 * in its adapter, and keep the API's {@link SimulationControl}. Which API and which
 * adapter are made is left to the subclasses, through the two factory methods
 * {@link #createApi()} and {@link #createAdapter}. Adding a provider means adding one
 * ConcreteCreator; this class does not change.
 *
 * @param <A> the provider's API type, so each adapter gets exactly its own API
 */
abstract class ProviderCreator<A extends SimulatedApi> {

    /** A new provider and the control of the API behind it. */
    record Created(PaymentProvider provider, SimulationControl control) {
    }

    /** Factory method: the provider's own API. */
    protected abstract A createApi();

    /** Factory method: the adapter that turns this API into a {@link PaymentProvider}. */
    protected abstract PaymentProvider createAdapter(A api);

    final Created create() {
        A api = createApi();
        return new Created(createAdapter(api), api);
    }
}
