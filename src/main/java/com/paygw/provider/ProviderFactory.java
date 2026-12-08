package com.paygw.provider;
import com.paygw.provider.adapter.EasyWalletAdapter;
import com.paygw.provider.adapter.GlobalCardAdapter;
import com.paygw.provider.adapter.QuickPayAdapter;
import com.paygw.provider.external.EasyWalletApi;
import com.paygw.provider.external.GlobalCardApi;
import com.paygw.provider.external.QuickPayApi;
import com.paygw.provider.external.SimulationControl;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

/**
 * FACTORY pattern (Simple Factory) - role: <b>Factory</b>.
 * <p>
 * The only place where fake APIs and their adapters are created, and where the
 * fee rates are defined. Returns bare adapters; decorators are added by
 * {@code SystemAssembler}. Also keeps each API's {@link SimulationControl}
 * so the demo and tests can simulate failures.
 */
public class ProviderFactory {
private static final BigDecimal QUICKPAY_FEE = new BigDecimal("0.020");
private static final BigDecimal GLOBALCARD_FEE = new BigDecimal("0.029");
private static final BigDecimal EASYWALLET_FEE = new BigDecimal("0.015");

private final Map<ProviderType,SimulationControl> simulationControls;

public ProviderFactory(){
    this.simulationControls= new EnumMap<>(ProviderType.class);
}

public PaymentProvider create(ProviderType type){
    return switch (type) {
        case QUICKPAY -> {
            QuickPayApi quickPayApi = new QuickPayApi();
            simulationControls.put(type, quickPayApi);
            yield new QuickPayAdapter(quickPayApi, QUICKPAY_FEE);
        }
        case GLOBALCARD -> {
            GlobalCardApi globalCardApi = new GlobalCardApi();
            simulationControls.put(type, globalCardApi);
            yield new GlobalCardAdapter(globalCardApi, GLOBALCARD_FEE);
        }
        case EASYWALLET -> {
            EasyWalletApi easyWalletApi = new EasyWalletApi();
            simulationControls.put(type, easyWalletApi);
            yield new EasyWalletAdapter(easyWalletApi, EASYWALLET_FEE);
        }
        // no default: a new ProviderType makes this switch fail to compile
    };
}

/**
 * @throws IllegalStateException if {@code type} was never passed to {@link #create}
 */
public SimulationControl getControl(ProviderType type){
    SimulationControl control = simulationControls.get(type);
    if (control == null) {
        throw new IllegalStateException(type + " not created yet");
    }
    return control;
}
}
