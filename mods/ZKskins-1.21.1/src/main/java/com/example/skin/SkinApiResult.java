package com.example.skin;

public record SkinApiResult(Status status, byte[] png, String etag) {
	public enum Status {
		OK,
		NOT_MODIFIED,
		NOT_FOUND,
		ERROR
	}

	public static SkinApiResult ok(byte[] png, String etag) {
		return new SkinApiResult(Status.OK, png, etag);
	}

	public static SkinApiResult notModified(String etag) {
		return new SkinApiResult(Status.NOT_MODIFIED, new byte[0], etag);
	}

	public static SkinApiResult notFound() {
		return new SkinApiResult(Status.NOT_FOUND, new byte[0], null);
	}

	public static SkinApiResult error() {
		return new SkinApiResult(Status.ERROR, new byte[0], null);
	}
}
