package com.randompickerwheel.draw;

class DrawProblem extends RuntimeException {
    enum Code {
        INVALID_CAPACITY,
        NOT_FOUND
    }

    private final Code code;

    DrawProblem(Code code, String message) {
        super(message);
        this.code = code;
    }

    Code code() {
        return code;
    }
}
