package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.UI;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class UiBackgroundTask {

    private UiBackgroundTask() {
    }

    static <T> void submit(UI ui, Supplier<T> work, Consumer<T> onSuccess,
                           Consumer<Throwable> onFailure, Runnable onFinished) {
        CompletableFuture.supplyAsync(work, ForkJoinPool.commonPool())
                .whenComplete((result, failure) -> {
                    ui.access(() -> {
                        if (!ui.isAttached()) {
                            return;
                        }
                        try {
                            if (failure == null) {
                                onSuccess.accept(result);
                            } else {
                                onFailure.accept(unwrap(failure));
                            }
                        } finally {
                            onFinished.run();
                        }
                    });
                });
    }

    private static Throwable unwrap(Throwable failure) {
        Throwable cause = failure;
        while (cause instanceof CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }
}