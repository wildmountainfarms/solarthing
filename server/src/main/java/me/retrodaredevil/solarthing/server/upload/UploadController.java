package me.retrodaredevil.solarthing.server.upload;

import org.jspecify.annotations.NullMarked;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Controller
@NullMarked
public class UploadController {

	@PostMapping("/upload")
	@PreAuthorize("""
			hasAnyAuthority(
				'ROLE_UPLOAD_' + #siteUuid + '_' + #fragmentId,
				'ROLE_UPLOAD_' + #siteUuid + '_ALL'
			)
			""")
	public void upload(
			@RequestParam UUID siteUuid,
			@RequestParam int fragmentId
	) {

	}
}
