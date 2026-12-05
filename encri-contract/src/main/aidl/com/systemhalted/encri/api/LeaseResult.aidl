package com.systemhalted.encri.api;

parcelable LeaseResult {
    int status;
    /**
     * How long this app's lease has left, in milliseconds, from the moment encri answered (L29). A
     * duration rather than a time of day, so neither clock has to be right.
     */
    long remainingMillis;
    @nullable String message;
}
