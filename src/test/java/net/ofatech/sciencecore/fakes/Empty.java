package net.ofatech.sciencecore.fakes;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Stands in for a ControlCore port that has nothing to say, so ControlCore's own classes can run in a test. */
public final class Empty {

    private Empty() {}

    public static <T> T of(Class<T> port) {
        return port.cast(
                Proxy.newProxyInstance(Empty.class.getClassLoader(), new Class<?>[] {port}, (proxy, method, args) -> {
                    Class<?> answer = method.getReturnType();
                    if (answer == Optional.class) {
                        return Optional.empty();
                    }
                    if (answer == List.class) {
                        return List.of();
                    }
                    return answer == Map.class ? Map.of() : null;
                }));
    }
}
