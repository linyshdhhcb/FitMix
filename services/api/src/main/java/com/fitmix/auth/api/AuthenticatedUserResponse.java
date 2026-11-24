package com.fitmix.auth.api;

import java.util.UUID;

public record AuthenticatedUserResponse(UUID id, String email) {
}
