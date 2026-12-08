package com.hofaabasics.platform.web;

/** A malformed or tampered cursor. Step 1.9 turns it into 400 Problem Details with code INVALID_CURSOR. */
public class InvalidCursor extends RuntimeException {
    public InvalidCursor() { super("The cursor is not valid"); }
}