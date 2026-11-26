package com.nhantech.store;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModuleArchitectureTest {

    @Test
    void verifiesModularMonolithBoundaries() {
        ApplicationModules modules = ApplicationModules.of(StoreApplication.class);
        modules.verify();
    }
}
