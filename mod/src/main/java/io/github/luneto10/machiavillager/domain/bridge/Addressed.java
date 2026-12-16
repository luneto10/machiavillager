package io.github.luneto10.machiavillager.domain.bridge;

/**
 * Why the mod forwarded a chat line. The wire names (see Wire) are the contract's values, set by the mod and read by
 * the backend. Pure Java: no Minecraft imports.
 */
public enum Addressed {
    /** The player used his name. */
    NAME,
    /** The line continues a conversation the mod is tracking. */
    CONVERSATION,
    /** Nearby speech without his name. */
    NEAR,
    /** The player talked over him while he was speaking. */
    BUTT_IN,
    /** The @m channel: private text, never voice. */
    PRIVATE
}
