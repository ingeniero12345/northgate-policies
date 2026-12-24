package com.northgate.policies.common;

/** Who performs the action. Declared by the caller: authentication is out of scope (A8). */
public record Agent(String name) {
}
