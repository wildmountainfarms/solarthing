package me.retrodaredevil.solarthing.type.closed.authorization;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.retrodaredevil.solarthing.annotations.IsCouchDbSpecific;
import me.retrodaredevil.solarthing.annotations.JsonExplicit;
import me.retrodaredevil.solarthing.packets.security.crypto.InvalidKeyException;
import me.retrodaredevil.solarthing.packets.security.crypto.KeyUtil;
import org.jspecify.annotations.NullMarked;

import java.security.PublicKey;

import static java.util.Objects.requireNonNull;

/**
 * Represents the permissions that a particular sender has. This used to contain actual permissions, but those were
 * never used, so they were removed. In the future permissions may be added to this object again, but they must be manually
 * checked each time a particular permission needs to be used.
 */
@JsonExplicit
@JsonIgnoreProperties(value = {"fragments"}) // "fragments" field became deprecated in 2022, but its getter provided a null value until late 2026 (for compatibility reasons), so data before 2027 in solarthing_closed's authorized document still contains this field, hence the need to ignore it
@IsCouchDbSpecific
@NullMarked
public final class PermissionObject {
	private final String publicKey;
	private final PublicKey publicKeyObject;
	@JsonCreator
	public PermissionObject(
			@JsonProperty(value = "publicKey", required = true) String publicKey
	) throws InvalidKeyException {
		this.publicKey = requireNonNull(publicKey);
		publicKeyObject = KeyUtil.decodePublicKey(publicKey);
	}

	@JsonProperty("publicKey")
	public String getPublicKey() {
		return publicKey;
	}

	public PublicKey getPublicKeyObject() {
		return publicKeyObject;
	}
}
