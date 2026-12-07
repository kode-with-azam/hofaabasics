package com.hofaabasics.platform.money;

/** An amount in Canadian cents. Plain Java, so any domain may use it. Never a double. */
public record Money(long cents) {
    public static final Money ZERO = new Money(0);

    public static Money ofCents(long cents) { return new Money(cents); }

    public Money add(Money other) { return new Money(Math.addExact(cents, other.cents)); }

    public Money times(int quantity) { return new Money(Math.multiplyExact(cents, quantity)); }

    public boolean isNegative() { return cents < 0; }
}