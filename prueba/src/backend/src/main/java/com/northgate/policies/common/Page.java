package com.northgate.policies.common;

import java.util.List;

public record Page<T>(List<T> items, int page, int size, long total) {

    public record Request(int page, int size) {

        public Request {
            if (page < 0) {
                throw ApiException.invalidField("page", "must be 0 or more");
            }
            if (size < 1 || size > 100) {
                throw ApiException.invalidField("size", "must be between 1 and 100");
            }
        }

        public long offset() {
            return (long) page * size;
        }
    }
}
