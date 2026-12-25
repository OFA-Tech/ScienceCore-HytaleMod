package net.ofatech.sciencecore.fakes;

import net.ofatech.sciencecore.domain.result.Result;

/** The error code of a result, or "(success)", so a wrong success fails the assertion instead of throwing. */
public final class ErrorCode {

    private ErrorCode() {}

    public static String of(Result<?> result) {
        return result.isFailure() ? result.error().code() : "(success)";
    }
}
