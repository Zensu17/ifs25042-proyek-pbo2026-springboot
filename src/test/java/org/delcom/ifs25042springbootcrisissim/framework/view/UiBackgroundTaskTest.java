package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.Command;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UiBackgroundTaskTest {

    @Test
    void runsWorkOffRequestThreadAndMarshalsSuccessThroughUi() throws InterruptedException {
        UI ui = uiMockExecutingAccess();
        Thread requestThread = Thread.currentThread();
        AtomicReference<Thread> workerThread = new AtomicReference<>();
        AtomicReference<String> result = new AtomicReference<>();
        CountDownLatch finished = new CountDownLatch(1);

        UiBackgroundTask.submit(ui, () -> {
            workerThread.set(Thread.currentThread());
            return "generated";
        }, result::set, error -> {
            throw new AssertionError(error);
        }, finished::countDown);

        assertTrue(finished.await(5, TimeUnit.SECONDS));
        assertNotSame(requestThread, workerThread.get());
        assertEquals("generated", result.get());
    }

    @Test
    void reportsBackgroundFailureAndRunsCompletionCallback() throws InterruptedException {
        UI ui = uiMockExecutingAccess();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch finished = new CountDownLatch(1);

        UiBackgroundTask.submit(ui, () -> {
            throw new IllegalStateException("AI unavailable");
        }, value -> {
            throw new AssertionError("Unexpected success");
        }, failure::set, finished::countDown);

        assertTrue(finished.await(5, TimeUnit.SECONDS));
        assertInstanceOf(IllegalStateException.class, failure.get());
        assertEquals("AI unavailable", failure.get().getMessage());
    }

    @Test
    void skipsCallbacksWhenUiHasDetached() throws InterruptedException {
        UI ui = mock(UI.class);
        when(ui.isAttached()).thenReturn(false);
        CountDownLatch accessAttempted = new CountDownLatch(1);
        AtomicReference<Boolean> callbackRan = new AtomicReference<>(false);
        doAnswer(invocation -> {
            Command command = invocation.getArgument(0);
            command.execute();
            accessAttempted.countDown();
            return null;
        }).when(ui).access(any(Command.class));

        UiBackgroundTask.submit(ui, () -> "generated", value -> callbackRan.set(true),
                error -> callbackRan.set(true), () -> callbackRan.set(true));

        assertTrue(accessAttempted.await(5, TimeUnit.SECONDS));
        assertFalse(callbackRan.get());
    }

    private static UI uiMockExecutingAccess() {
        UI ui = mock(UI.class);
        when(ui.isAttached()).thenReturn(true);
        doAnswer(invocation -> {
            Command command = invocation.getArgument(0);
            command.execute();
            return null;
        }).when(ui).access(any(Command.class));
        return ui;
    }
}