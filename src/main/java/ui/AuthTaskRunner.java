package ui;

import common.DataAccessException;
import common.Dialogs;
import common.ValidationException;
import javafx.concurrent.Task;
import javafx.scene.Parent;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Runs blocking authentication work outside the JavaFX Application Thread. */
final class AuthTaskRunner {
    private AuthTaskRunner() { }

    static <T> void run(Parent form, Callable<T> operation, Consumer<T> success) {
        if (form.isDisabled()) return;
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return operation.call(); }
        };
        form.setDisable(true);
        task.setOnSucceeded(event -> {
            form.setDisable(false);
            try {
                success.accept(task.getValue());
            } catch (RuntimeException e) {
                Dialogs.error("Navigation error", "Could not complete the requested action.");
            }
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            Throwable error = task.getException();
            if (error instanceof ValidationException) {
                Dialogs.warning("Check input", error.getMessage());
            } else if (error instanceof DataAccessException) {
                Dialogs.error("Database error", "Authentication unavailable. Check database configuration.");
            } else {
                Dialogs.error("Authentication error", "The operation could not be completed.");
            }
        });
        task.setOnCancelled(event -> form.setDisable(false));
        Thread worker = new Thread(task, "pims-authentication");
        worker.setDaemon(true);
        worker.start();
    }
}
