package com.e2ee.winkk;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;
import org.junit.jupiter.params.shadow.de.siegmar.fastcsv.util.Nullable;

@Slf4j
public class TestLogger implements TestWatcher {

    @Override
    public void testSuccessful(ExtensionContext context) {
        log.info("TEST PASSED {}", context.getDisplayName());
    }

    @Override
    public void testFailed(ExtensionContext context, @Nullable Throwable cause) {
        log.info("TEST FAILED {}", context.getDisplayName(), cause);
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        log.warn("TEST ABORTED {}", context.getDisplayName());
    }
}
