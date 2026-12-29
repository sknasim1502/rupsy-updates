package com.myapp.autoreply;

import java.util.regex.Pattern;

/**
 * Last-resort guard for generated text before it is sent to another person.
 * This is intentionally conservative and supplements (does not replace) prompt rules.
 */
final class ReplySafety {
    private static final Pattern SECRET = Pattern.compile(
            "(?i)\\b(?:otp|one[- ]time password|pin|password|passcode|verification code)\\b|ওটিপি|পাসওয়ার্ড|পিন");
    private static final Pattern UNSUPPORTED_COMMITMENT = Pattern.compile(
            "(?i)\\b(?:i have|i've|we have|we've)\\s+(?:already\\s+)?(?:paid|sent the payment|booked|placed the order|ordered|confirmed the booking)\\b"
            + "|\\b(?:payment is done|order is confirmed|booking is confirmed|i confirm the meeting)\\b"
            + "|(?:পেমেন্ট করে দিয়েছি|অর্ডার কনফার্ম|বুকিং কনফার্ম|টাকা পাঠিয়ে দিয়েছি)");

    private ReplySafety() { }

    /** Returns a short reason when a generated reply must not be auto-sent; null means pass. */
    static String rejectionReason(String reply) {
        if (reply == null || reply.trim().isEmpty()) return "empty AI response";
        if (SECRET.matcher(reply).find()) return "reply may contain an authentication secret";
        if (UNSUPPORTED_COMMITMENT.matcher(reply).find()) return "reply appears to make a payment, order or booking commitment";
        return null;
    }
}
