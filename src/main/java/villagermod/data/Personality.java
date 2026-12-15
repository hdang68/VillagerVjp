package villagermod.data;

public enum Personality {
    CHEERFUL, GRUMPY, GREEDY, SHY, LAZY, BOASTFUL, GOSSIPER, STOIC, ECCENTRIC;

    // Hàm tiện ích để bốc ngẫu nhiên 1 tính cách khi dân làng sinh ra
    public static Personality getRandom(net.minecraft.util.math.random.Random random) {
        Personality[] values = values();
        return values[random.nextInt(values.length)];
    }
}