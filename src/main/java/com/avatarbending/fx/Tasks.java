package com.avatarbending.fx;

import com.avatarbending.AvatarBending;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntConsumer;

/** Tiny server-tick scheduler used by all abilities (no custom entities needed). */
public final class Tasks {
    public interface Task {
        /** @return true when finished */
        boolean tick();

        default void cancel() {}
    }

    private static final List<Task> ACTIVE = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    private Tasks() {}

    public static void add(Task t) {
        PENDING.add(t);
    }

    /** Runs body(t) for t = 0..duration-1, one per tick. */
    public static void timed(int duration, IntConsumer body) {
        add(new Task() {
            int t = 0;

            @Override
            public boolean tick() {
                body.accept(t);
                return ++t >= duration;
            }
        });
    }

    public static void tick() {
        if (!PENDING.isEmpty()) {
            ACTIVE.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<Task> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            boolean done;
            try {
                done = t.tick();
            } catch (Exception e) {
                AvatarBending.LOGGER.error("Bending task crashed", e);
                try { t.cancel(); } catch (Exception ignored) {}
                done = true;
            }
            if (done) it.remove();
        }
    }

    public static void cancelAll() {
        for (Task t : ACTIVE) t.cancel();
        for (Task t : PENDING) t.cancel();
        ACTIVE.clear();
        PENDING.clear();
    }
}
