package com.firstbober.larpcraft.core;

import java.util.Set;
import java.util.TreeSet;

/**
 * How a joining client's set of Larpcraft modules differs from this server's.
 *
 * @param onlyServer modules the server has on that the client does not
 * @param onlyClient modules the client has on that the server does not
 */
public record FeatureMismatch(Set<String> onlyServer, Set<String> onlyClient) {
    public static final String PREFIX = "Larpcraft modules differ.";

    private static final int MAX_REASON = 100;
    private static final String HINT = " Check Larpcraft configs.";

    public FeatureMismatch {
        onlyServer = Set.copyOf(onlyServer);
        onlyClient = Set.copyOf(onlyClient);
    }

    public static FeatureMismatch between(Set<String> server, Set<String> client) {
        return new FeatureMismatch(difference(server, client), difference(client, server));
    }

    public boolean isEmpty() {
        return onlyServer.isEmpty() && onlyClient.isEmpty();
    }

    /** The disconnect reason shown on the client; meaningful only when this is not empty. */
    public String reason() {
        String full = format(false);
        if (full.length() <= MAX_REASON) return addHintIfFits(full);

        // The eight wire names always fit compactly.
        return addHintIfFits(format(true));
    }

    private String format(boolean compact) {
        String separator = compact ? "," : ", ";
        String server = formatSide(onlyServer, compact, separator);
        String client = formatSide(onlyClient, compact, separator);
        return compact
            ? PREFIX + " Server:" + server + " Yours:" + client
            : PREFIX + " Server: " + server + " Yours: " + client;
    }

    private static String formatSide(Set<String> modules, boolean compact, String separator) {
        return new TreeSet<>(modules).stream()
            .map(module -> compact ? compactName(module) : module)
            .collect(java.util.stream.Collectors.joining(separator, "[", "]"));
    }

    private static String compactName(String modId) {
        return modId.startsWith("larpcraft-") ? modId.substring("larpcraft-".length()) : modId;
    }

    private static String addHintIfFits(String reason) {
        return reason.length() + HINT.length() <= MAX_REASON ? reason + HINT : reason;
    }

    private static Set<String> difference(Set<String> from, Set<String> without) {
        Set<String> difference = new TreeSet<>(from);
        difference.removeAll(without);
        return difference;
    }
}
