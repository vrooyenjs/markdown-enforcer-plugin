package io.github.vrooyenjs.markdown.rule;

import io.github.vrooyenjs.markdown.read.Part;
import io.github.vrooyenjs.markdown.read.PartSize;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The rule that no part of a file is too long. A part over its soft limit is a soft break. One over
 * its hard limit, which is some percent above the soft one, is a hard break.
 *
 * @param limits the soft limit of each part; 0, or a part left out, has no limit
 * @param variance how many percent each hard limit is above the soft one
 */
public record SizeLimits(Map<Part, Integer> limits, int variance) {

    /** The percentage of a whole. */
    private static final double WHOLE = 100;

    /**
     * Holds the limits.
     *
     * @param limits the soft limit of each part; 0, or a part left out, has no limit
     * @param variance how many percent each hard limit is above the soft one
     * @throws IllegalArgumentException if a value is negative
     */
    public SizeLimits {
        limits = Map.copyOf(limits);
        limits.forEach((part, limit) -> requirePositive(part.setting(), limit));
        requirePositive("variance", variance);
    }

    /**
     * Stops at a negative value.
     *
     * @param setting the name of the setting
     * @param value its value
     * @throws IllegalArgumentException if the value is negative
     */
    private static void requirePositive(String setting, int value) {
        if (value < 0) {
            throw new IllegalArgumentException(
                    setting + " must be 0 or more, but is " + value + ".");
        }
    }

    /**
     * Checks the parts of a file. A part exactly at a limit keeps to it.
     *
     * @param sizes the sizes of the parts
     * @return the breaks, in the order of the sizes
     */
    public List<Finding> check(List<PartSize> sizes) {
        List<Finding> findings = new ArrayList<>();
        for (PartSize size : sizes) {
            int softLimit = limits.getOrDefault(size.part(), 0);
            if (softLimit == 0 || size.size() <= softLimit) {
                continue;
            }
            long hardLimit = softLimit + (long) Math.ceil(softLimit * (double) variance / WHOLE);
            boolean soft = size.size() <= hardLimit;
            String limit = soft ? "soft limit is " + softLimit : "hard limit is " + hardLimit;
            String why = "has " + size.part().describe(size.size()) + "; the " + limit + ".";
            findings.add(new Finding(Rule.TEXT_SIZE, soft, size.line(), why));
        }
        return findings;
    }
}
