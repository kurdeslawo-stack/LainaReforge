package pl.laina.reforge.resonance;

/** Immutable progression state of one weapon. Each objective belongs to exactly one rank. */
record WeaponRank(int level, int points, Path path) {
    enum Path { NONE, HUNTER, REAPER }
    enum Task { HIT, COMBO, TECHNIQUE, HUNT, ULTIMATE, COMPLETE }
    private static final int[] GOALS = {8, 4, 6, 10, 3, 0};
    private static final int[] COSTS = {32, 64, 128, 256, 512, 0};

    static final WeaponRank NEW = new WeaponRank(1, 0, Path.NONE);
    static final WeaponRank LEGACY = new WeaponRank(5, 0, Path.NONE);

    WeaponRank {
        if (level < 1 || level > 6 || points < 0 || points > GOALS[level - 1]
                || path == null || (level == 6) != (path != Path.NONE)) {
            throw new IllegalArgumentException("Invalid weapon rank");
        }
    }

    int goal() { return GOALS[level - 1]; }
    int price() { return COSTS[level - 1]; }
    Task task() { return Task.values()[level - 1]; }
    boolean ready() { return level < 6 && points == goal(); }
    WeaponRank credit(Task action) {
        if (action != task() || level == 6 || ready()) return this;
        return new WeaponRank(level, points + 1, path);
    }
    WeaponRank advance(Path choice) {
        if (!ready()) throw new IllegalStateException("Mission incomplete");
        return new WeaponRank(level + 1, 0, choice);
    }
    double ultimate(double base, boolean boss) {
        return base * (path == Path.HUNTER && boss ? 1.25 : path == Path.REAPER && !boss ? 1.15 : 1);
    }
}
