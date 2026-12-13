package me.retrodaredevil.solarthing.server.security;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;

import java.util.UUID;

import static java.util.Objects.requireNonNull;

/// An authority representing a [SiteFragmentPermission] for a given site and fragment.
/// In the case of a null [#fragmentId()], represents a [SiteFragmentPermission] given to all fragments on a given site.
@Deprecated
@NullMarked
public record SiteFragmentAuthority(
		SiteFragmentPermission permission,
		UUID siteUuid,
		@Nullable Integer fragmentId
) implements GrantedAuthority {

	public SiteFragmentAuthority {
		requireNonNull(permission);
		requireNonNull(siteUuid);
	}

	@Override
	public String getAuthority() {
		return "ROLE_SITE_FRAGMENT_" + permission + "_" + siteUuid + (fragmentId == null ? "_ALL" : "_" + fragmentId);
	}
}
