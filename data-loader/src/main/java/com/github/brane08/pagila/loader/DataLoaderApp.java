package com.github.brane08.pagila.loader;

import com.github.brane08.pagila.loader.loaders.ActorLoader;
import io.ebean.Database;

import java.io.PrintStream;
import java.util.Map;
import java.util.function.Supplier;

public class DataLoaderApp {

    private static final Map<String, TableLoader> LOADERS = Map.of(
            "actor", new ActorLoader()
    );

    public static void main(String[] args) {
        int code = run(args, LOADERS, DatabaseBootstrap::open, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    static int run(String[] args, Map<String, TableLoader> loaders, Supplier<Database> dbSupplier,
                   PrintStream out, PrintStream err) {
        String table = argValue(args, "--table");
        String countArg = argValue(args, "--count");
        String seedArg = argValue(args, "--seed");

        if (table == null || countArg == null) {
            err.println("Usage: --table <name> --count <n> [--seed <n>]");
            err.println("Known tables: " + loaders.keySet());
            return 1;
        }

        TableLoader loader = loaders.get(table);
        if (loader == null) {
            err.println("Unknown table '" + table + "'. Known tables: " + loaders.keySet());
            return 1;
        }

        int count;
        long seed;
        try {
            count = Integer.parseInt(countArg);
            seed = seedArg != null ? Long.parseLong(seedArg) : System.nanoTime();
        } catch (NumberFormatException e) {
            err.println("--count and --seed must be integers");
            return 1;
        }
        if (count < 0) {
            err.println("--count must not be negative");
            return 1;
        }

        int inserted;
        try {
            Database db = dbSupplier.get();
            inserted = loader.load(db, count, seed);
        } catch (RuntimeException e) {
            err.println("Load into '" + table + "' failed: " + e);
            return 2;
        }
        out.println("Inserted " + inserted + " rows into '" + table + "' (seed=" + seed + ")");
        return 0;
    }

    private static String argValue(String[] args, String flag) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals(flag) && !args[i + 1].startsWith("--")) {
                return args[i + 1];
            }
        }
        return null;
    }
}
