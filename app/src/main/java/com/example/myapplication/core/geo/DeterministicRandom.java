package com.example.myapplication.core.geo;

/**
 * Bộ sinh số ngẫu nhiên tất định (Linear Congruential Generator).
 *
 * <p>Không dùng {@code java.util.Random} vì hạt giống mặc định thay đổi theo thời gian,
 * khiến dữ liệu mô phỏng không tái lập được giữa các lần build. Lớp này cho ra
 * cùng một chuỗi số khi dùng cùng một hạt giống, nên có thể kiểm thử đơn vị
 * trực tiếp trên JVM.
 */
public final class DeterministicRandom {

    private long state;

    public DeterministicRandom(long seed) {
        // Tránh trạng thái 0 vì nó làm LCG kẹt ở 0.
        this.state = (seed == 0L) ? 0x9E3779B97F4A7C15L : seed;
    }

    /** Trả về số nguyên trong khoảng [0, bound). */
    public int nextInt(int bound) {
        if (bound <= 0) throw new IllegalArgumentException("bound must be positive");
        state = state * 6364136223846793005L + 1442695040888963407L;
        // state >>> 33 nằm trong [0, 2^31) nên phép chia dư luôn không âm.
        return (int) ((state >>> 33) % bound);
    }

    /** Trả về số nguyên trong khoảng [min, max] (bao gồm cả hai đầu). */
    public int nextInt(int min, int max) {
        if (max < min) throw new IllegalArgumentException("max must be >= min");
        return min + nextInt(max - min + 1);
    }

    /** Trả về số thực trong khoảng [0, 1). */
    public double nextDouble() {
        state = state * 6364136223846793005L + 1442695040888963407L;
        return ((state >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
    }

    /** Trả về số thực trong khoảng [min, max). */
    public double nextDouble(double min, double max) {
        return min + nextDouble() * (max - min);
    }

    /** Trả về giá trị ngẫu nhiên trong danh sách. */
    public <T> T pick(T[] values) {
        return values[nextInt(values.length)];
    }

    /** Trả về true với xác suất cho trước. */
    public boolean chance(double probability) {
        return nextDouble() < probability;
    }

    /** Hoán đổi ngẫu nhiên hai phần tử trong mảng (Fisher-Yates một bước). */
    public void swap(Object[] values, int i, int j) {
        Object tmp = values[i];
        values[i] = values[j];
        values[j] = tmp;
    }
}
