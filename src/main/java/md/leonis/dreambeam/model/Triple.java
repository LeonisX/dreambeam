package md.leonis.dreambeam.model;

public record Triple<L, C, R>(L left, C center, R right) {

    public static <L, C, R> Triple<L, C, R> of(L left, C center, R right) {
        return new Triple<>(left, center, right);
    }
}
