package com.example.skin;

import java.util.UUID;

public record CachedSkin(UUID playerId, String username, byte[] png, String etag, boolean slim) {
}
