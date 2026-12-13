package me.retrodaredevil.solarthing.server.security.authentication;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.ClaimAccessor;
import org.springframework.security.oauth2.core.OAuth2Token;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.security.oauth2.core.oidc.StandardClaimNames;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;

import static java.util.Objects.requireNonNull;


@NullMarked
public record SolarThingAuth(
		Authentication authentication,
		Collection<GrantedAuthority> grantedAuthorities,
		Set<String> authorities,

		SolarThingAuthType type,

		@Nullable SolarThingAuthUser user,
		@Nullable SolarThingAuthApiKey apiKey
) {

	public boolean hasRole(String role) {
		return authorities.contains("ROLE_" + role);
	}
	public boolean hasAnyRole(String... roles) {
		for (String role : roles) {
			if (hasRole(role)) {
				return true;
			}
		}
		return false;
	}
	public boolean hasAnyRole(Iterable<String> roles) {
		for (String role : roles) {
			if (hasRole(role)) {
				return true;
			}
		}
		return false;
	}

	/// Creates a [SolarThingAuth] from the given [Authentication]
	///
	/// There are many possible ways to obtain data from the passed [Authentication].
	/// We focus on supporting
	/// * [OAuth2AuthenticationToken] for those logged in
	/// * [JwtAuthenticationToken] for those using JWT tokens (typically via Grafana's "forward OAuth identity")
	/// * [AnonymousAuthenticationToken] for anyone not logged in
	///
	/// ---
	///
	/// Below we document how to obtain data from the passed [Authentication]
	///
	/// ## [OAuth2AuthenticationToken]
	///
	/// * (list search) [Authentication#getAuthorities()]: authorities contains [OidcUserAuthority] ([GrantedAuthority#getAuthority()] gives `"OIDC_USER"`)
	///   * contains [OidcIdToken] - this has the claims (same as attributes)
	///   * contains [OidcUserInfo]
	///   * contains attributes
	/// * [Authentication#getPrincipal()] ([Object]) or [OAuth2AuthenticationToken#getPrincipal()] ([OAuth2User]): principal is a [DefaultOidcUser]
	///   * contains [OidcIdToken]
	///   * contains [OidcUserInfo]
	/// * [OAuth2AuthenticationToken#getAuthorizedClientRegistrationId()]: the client registration id (`"dex"` during local testing)
	///
	/// ## [JwtAuthenticationToken]
	///
	/// * (list search) [Authentication#getAuthorities()]: authorities contains [FactorGrantedAuthority] ([GrantedAuthority#getAuthority()] gives `"FACTOR_BEARER"`)
	///   * Contains issuedAt - this issuedAt is different from the issuedAt of the token itself, but rather represents when the token was issued by the authorization server (which should be almost exactly the same time at which the request came in)
	/// * [Authentication#getPrincipal()], [Authentication#getCredentials()], [JwtAuthenticationToken#getToken()] all contain [Jwt]
	///   * contains claims - [ClaimAccessor#getClaims()]
	///   * contains issuedAt, expiresAt - ([OAuth2Token#getIssuedAt()],[OAuth2Token#getExpiresAt()])
	/// * [JwtAuthenticationToken#getName()] contains the preferred username
	///
	/// ## [AnonymousAuthenticationToken]
	///
	/// * [Authentication#getPrincipal()] is always a [String] which is `"anonymousUser"`
	/// * [Authentication#getAuthorities()] always contains a [SimpleGrantedAuthority] of `"ROLE_ANONYMOUS"`
	public static SolarThingAuth from(Authentication authentication) {
		Collection<GrantedAuthority> grantedAuthorities = Collections.unmodifiableCollection(authentication.getAuthorities());
		Set<String> authorities = AuthorityUtils.authorityListToSet(grantedAuthorities);

		Object principal = authentication.getPrincipal();
		if (authorities.contains("ROLE_ANONYMOUS") || "anonymousUser".equals(principal)) {
			return new SolarThingAuth(
					authentication,
					grantedAuthorities,
					authorities,
					SolarThingAuthType.ANONYMOUS,
					null,
					null
			);
		}

		String tokenValue;
		if (principal instanceof OidcUser oidcUser) {
			tokenValue = oidcUser.getIdToken().getTokenValue();
		} else if (principal instanceof OAuth2Token oAuth2Token) {
			tokenValue = oAuth2Token.getTokenValue();
		} else {
			tokenValue = null;
		}

		// for OAuth2AuthenticationToken, its principal is a DefaultOidcUser, which implements ClaimAccessor/OAuth2User
		// for JwtAuthenticationToken, its principal is a Jwt, which implements ClaimAccessor/OAuth2Token
		if (principal instanceof ClaimAccessor claimAccessor) {
			// We perform requireNonNull assertions because any token containing claims must contain profile/preferred_username information.
			//   There's a chance we'll have to change that in the future, but for now these assertions should hold true for all the authentication cases we support
			String userId = requireNonNull(claimAccessor.getClaimAsString(IdTokenClaimNames.SUB), "user id (sub) is required!");
			String username = requireNonNull(claimAccessor.getClaimAsString(StandardClaimNames.PREFERRED_USERNAME), "preferred_username is required!");
			String email = requireNonNull(claimAccessor.getClaimAsString(StandardClaimNames.EMAIL), "email is required!");
			String name = requireNonNull(claimAccessor.getClaimAsString(StandardClaimNames.NAME), "name is required!");
			boolean emailVerified = requireNonNull(claimAccessor.getClaimAsBoolean(StandardClaimNames.EMAIL_VERIFIED), "email_verified is required!");
			Instant expiresAt = claimAccessor.getClaimAsInstant(IdTokenClaimNames.EXP);
			Instant issuedAt = claimAccessor.getClaimAsInstant(IdTokenClaimNames.IAT);
			SolarThingAuthType tunesAuthType;
			if (authentication instanceof OAuth2AuthenticationToken) {
				tunesAuthType = SolarThingAuthType.OAUTH2;
			} else if (authentication instanceof JwtAuthenticationToken) {
				tunesAuthType = SolarThingAuthType.JWT;
			} else {
				throw new IllegalStateException("Unexpected auth type: " + authentication.getClass().getName());
			}
			return new SolarThingAuth(
					authentication,
					grantedAuthorities,
					authorities,
					tunesAuthType,
					new SolarThingAuthUser(
							name,
							email,
							username
					),
					null
			);
		}

		// If authentication is a UsernamePasswordAuthenticationToken, assume SecurityConfig validated an API key
		if (authentication instanceof UsernamePasswordAuthenticationToken) {
			if (!(principal instanceof SolarThingAuthApiKey apiKey)) {
				throw new IllegalStateException("Got a UsernamePasswordAuthenticationToken and expected principal to be a SolarThingAuthApiKey, but got " + principal);
			}
			return new SolarThingAuth(
					authentication,
					grantedAuthorities,
					authorities,
					SolarThingAuthType.API_KEY,
					null,
					apiKey
			);
		}

		throw new IllegalStateException("Unsupported authentication type: " + authentication.getClass().getName());
	}
}
