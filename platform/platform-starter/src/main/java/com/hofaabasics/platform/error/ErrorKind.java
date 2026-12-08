package com.hofaabasics.platform.error;

/** What kind of failure happened. Plain Java: the domain uses it, the web layer maps it to a status. */
public enum ErrorKind { INVALID, NOT_FOUND, CONFLICT, UNPROCESSABLE, FORBIDDEN, UNAVAILABLE }