package com.smartnote.localchat;

import com.google.ai.edge.litertlm.*;
import java.util.Collections;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** One CPU engine per process. A fresh session per request prevents context leaks. */
public final class LocalEngine {
    private LocalEngine() {}
    private static Engine engine;
    private static final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private static long generation;

    public static synchronized void release() {
        ++generation;
        Engine old = engine;
        engine = null;
        if (old != null) old.close();
    }

    private static synchronized void expire(long id) {
        if (generation == id) release();
    }

    public static synchronized String answer(String model, String cache, String prompt,
            Consumer<String> progress, BooleanSupplier stopped) throws Exception {
        final long id = ++generation;
        try {
            if (engine == null) {
                Engine created = new Engine(new EngineConfig(model, Backend.CPU, null, null, 2048, cache));
                created.initialize();
                engine = created;
            }
            if (stopped.getAsBoolean()) throw new CancellationException();
            // Qwen3 ChatML with an empty reasoning prefix, matching the model's non-thinking template.
            String input = "<|im_start|>user\n" + prompt.replace("<|", "< |")
                    + "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
            SessionConfig config = new SessionConfig(new SamplerConfig(1, 1.0, 0.1, 42));
            try (Session session = engine.createSession(config)) {
                CountDownLatch finished = new CountDownLatch(1);
                AtomicReference<Throwable> error = new AtomicReference<>();
                StringBuffer output = new StringBuffer();
                session.generateContentStream(Collections.singletonList(new InputData.Text(input)),
                        new ResponseCallback() {
                            public void onNext(String chunk) {
                                output.append(chunk);
                                progress.accept(output.toString());
                            }
                            public void onDone() { finished.countDown(); }
                            public void onError(Throwable t) { error.set(t); finished.countDown(); }
                        });
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
                while (!finished.await(100, TimeUnit.MILLISECONDS)) {
                    boolean cancel = stopped.getAsBoolean();
                    if (cancel || System.nanoTime() >= deadline) {
                        session.cancelProcess();
                        finished.await(5, TimeUnit.SECONDS);
                        if (cancel) throw new CancellationException();
                        if (output.length() == 0) throw new TimeoutException();
                        return output + "\n\n[Đã dừng sau 2 phút]";
                    }
                }
                if (error.get() != null) throw new IllegalStateException(error.get());
                return output.toString();
            }
        } catch (CancellationException e) {
            throw e;
        } catch (Exception e) {
            release();
            throw e;
        } finally {
            if (engine != null) timer.schedule(() -> expire(id), 90, TimeUnit.SECONDS);
        }
    }
}
