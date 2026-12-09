package com.paygw.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.adapter.EasyWalletAdapter;
import com.paygw.provider.adapter.GlobalCardAdapter;
import com.paygw.provider.adapter.QuickPayAdapter;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProviderFactoryTest {

    private ProviderFactory factory;

    @BeforeEach
    void setUp() {
        factory = new ProviderFactory();
    }

    @Test
    void createsCorrectAdapterForEachType() {
        assertInstanceOf(QuickPayAdapter.class, factory.create(ProviderType.QUICKPAY));
        assertInstanceOf(GlobalCardAdapter.class, factory.create(ProviderType.GLOBALCARD));
        assertInstanceOf(EasyWalletAdapter.class, factory.create(ProviderType.EASYWALLET));
    }

    @Test
    void createdProvidersHaveCorrectFeeRates() {
        assertEquals(0, new BigDecimal("0.020").compareTo(factory.create(ProviderType.QUICKPAY).getFeeRate()));
        assertEquals(0, new BigDecimal("0.029").compareTo(factory.create(ProviderType.GLOBALCARD).getFeeRate()));
        assertEquals(0, new BigDecimal("0.015").compareTo(factory.create(ProviderType.EASYWALLET).getFeeRate()));
    }

    @Test
    void controlIsAvailableForEveryCreatedProvider() {
        for (ProviderType type : ProviderType.values()) {
            factory.create(type);
            assertNotNull(factory.getControl(type));
        }
    }

    @Test
    void controlAffectsTheCreatedProvider() {
        PaymentProvider easyWallet = factory.create(ProviderType.EASYWALLET);
        factory.getControl(ProviderType.EASYWALLET).setOnline(false);

        PaymentRequest request = new PaymentRequest("c1", new BigDecimal("100"), CurrencyCode.TRY, "wallet-1");

        assertEquals(PaymentStatus.FAILED, easyWallet.pay(request).getStatus());
    }

    @Test
    void createdProviderReportsItsType() {
        for (ProviderType type : ProviderType.values()) {
            assertEquals(type, factory.create(type).getType());
        }
    }

    @Test
    void controlBeforeCreateFailsFast() {
        assertThrows(IllegalStateException.class, () -> factory.getControl(ProviderType.QUICKPAY));
    }

    @Test
    void sameTypeCannotBeCreatedTwice() {
        factory.create(ProviderType.QUICKPAY);

        assertThrows(IllegalStateException.class, () -> factory.create(ProviderType.QUICKPAY));
    }
}
