package net.k2;

import net.k2.vmgcard.wsdl.ServiceProvider;
import net.k2.vmgcard.wsdl.ServiceProviderServiceLocator;
import org.junit.Test;

public class WsVmgCardTest {

    @Test
    public void test() throws Exception {
        ServiceProvider service = new ServiceProviderServiceLocator().getbillingService();
        String result = service.receiveCharging("EPAY", "truong", "VMS", "123", "456", "VMG");
        System.out.println(result);
    }

}
