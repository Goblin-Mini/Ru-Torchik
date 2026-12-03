package com.github.dimzon.rutorushka.tv.data;

/** Factory for the single request executor used by the parser. */
public final class RutorRequestFactory {

    private static volatile RutorRequestExecutor instance;
    private static volatile RutorRequestExecutor kvnOnly;

    private RutorRequestFactory() {
    }

    /** Drops cached strategies so a settings reload starts from the direct path again. */
    public static synchronized void reset() {
        instance = null;
        kvnOnly = null;
    }

    public static RutorRequestExecutor get() {
        RutorRequestExecutor created = instance;
        if (created != null) {
            return created;
        }
        synchronized (RutorRequestFactory.class) {
            if (instance == null) {
                NetworkClient client = NetworkClient.getInstance();
                instance = new RutorRequestExecutor(
                        new DirectRequestStrategy(client),
                        new KvnRequestStrategy(client, client.appContext()));
            }
            return instance;
        }
    }

    /** Executor that starts from the KVN strategy, for an explicit second pass. */
    public static RutorRequestExecutor kvnOnly() {
        RutorRequestExecutor created = kvnOnly;
        if (created != null) {
            return created;
        }
        synchronized (RutorRequestFactory.class) {
            if (kvnOnly == null) {
                NetworkClient client = NetworkClient.getInstance();
                KvnRequestStrategy kvn = new KvnRequestStrategy(client, client.appContext());
                kvnOnly = new RutorRequestExecutor(kvn, kvn);
            }
            return kvnOnly;
        }
    }
}
