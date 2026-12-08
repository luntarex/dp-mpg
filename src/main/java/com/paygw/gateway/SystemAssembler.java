package com.paygw.gateway;

import com.paygw.decorator.FraudCheckDecorator;
import com.paygw.decorator.FraudRules;
import com.paygw.decorator.LoggingDecorator;
import com.paygw.decorator.RetryDecorator;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderFactory;
import com.paygw.provider.ProviderType;
import com.paygw.proxy.AccessControlProxy;
import com.paygw.proxy.CustomerRegistry;
import com.paygw.strategy.LowestFeeStrategy;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * The single place where all objects are created and wired together.
 * <p>
 * {@code Main}, the demo mode and the integration test all use {@link #build(Clock)},
 * so they always get the same chain, and every call returns a fresh system with
 * empty counters and history.
 * <pre>
 * CLI -> AccessControlProxy -> PaymentGateway -> [Logging -> Fraud -> Retry -> Adapter] x 3 providers
 * </pre>
 */
public final class SystemAssembler {

    private static final int MAX_RETRY_ATTEMPTS = 3;

    private SystemAssembler() {
    }

    /** The objects the CLI needs. */
    public static final class AppSystem {
        private final PaymentService service;
        private final GatewayAdmin admin;
        private final ProviderFactory factory;

        AppSystem(PaymentService service, GatewayAdmin admin, ProviderFactory factory) {
            this.service = service;
            this.admin = admin;
            this.factory = factory;
        }

        /** Payments always go through here (the proxy). */
        public PaymentService getService() {
            return service;
        }

        /**
         * Management only: changing strategy, history and report. This is
         * {@link GatewayAdmin}, not {@link PaymentService}, so {@code process()}
         * is not reachable from here and the proxy cannot be bypassed by accident.
         */
        public GatewayAdmin getAdmin() {
            return admin;
        }

        /** Access to the SimulationControl of each fake API (demo and tests). */
        public ProviderFactory getFactory() {
            return factory;
        }
    }

    public static AppSystem build(Clock clock) {
        // One shared instance for all three provider chains, so the velocity counter is not split
        FraudRules fraudRules = new FraudRules(clock);
        ProviderFactory factory = new ProviderFactory();

        // Provider level: a separate decorator chain around every provider.
        // Order matters: Fraud is outside Retry, so a retried payment is checked (and counted) once.
        List<PaymentProvider> providers = new ArrayList<>();
        for (ProviderType type : ProviderType.values()) {
            PaymentProvider p = factory.create(type);           // Adapter (bare)
            p = new RetryDecorator(p, MAX_RETRY_ATTEMPTS);
            p = new FraudCheckDecorator(p, fraudRules);
            p = new LoggingDecorator(p);
            providers.add(p);
        }
        PaymentGateway gateway = new PaymentGateway(providers, new LowestFeeStrategy(), clock);

        // Service level: one proxy in front of the gateway
        PaymentService service = new AccessControlProxy(gateway, new CustomerRegistry(clock));

        return new AppSystem(service, gateway, factory);
    }
}
