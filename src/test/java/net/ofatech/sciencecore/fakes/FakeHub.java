package net.ofatech.sciencecore.fakes;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.controlcore.api.HubPagesApi;
import net.ofatech.controlcore.domain.event.Subscription;
import net.ofatech.controlcore.domain.model.hub.HubPage;

/** Only keeps the pages; asking it anything else fails the test. */
public final class FakeHub {

    public final Map<String, HubPage> pages = new ConcurrentHashMap<>();
    public final HubPagesApi api = (HubPagesApi) Proxy.newProxyInstance(
            FakeHub.class.getClassLoader(), new Class<?>[] {HubPagesApi.class}, (proxy, method, args) -> {
                if (!method.getName().equals("register")) {
                    throw new UnsupportedOperationException(method.getName());
                }
                HubPage page = (HubPage) args[2];
                pages.put(page.id(), page);
                return (Subscription) () -> pages.remove(page.id());
            });
}
