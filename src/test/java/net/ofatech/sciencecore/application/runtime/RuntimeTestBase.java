package net.ofatech.sciencecore.application.runtime;

import net.ofatech.sciencecore.fakes.FakePlatform;
import org.junit.jupiter.api.AfterEach;

abstract class RuntimeTestBase {

    final FakePlatform platform = new FakePlatform();
    final ModRuntime runtime = new ModRuntime(platform, RuntimeTestBase.class.getClassLoader());

    @AfterEach
    void shutDown() {
        runtime.shutdown();
    }
}
