package vn.address.domain;

public enum Level {
    PROVINCE, DISTRICT, WARD;

    /** Cấp cha trong thời kỳ tương ứng, null nếu là cấp cao nhất. */
    public Level parentIn(Era era) {
        return switch (this) {
            case PROVINCE -> null;
            case DISTRICT -> PROVINCE;
            case WARD -> era == Era.OLD ? DISTRICT : PROVINCE;
        };
    }
}
