package sk.upjs.ics.vulpix_server.modules.media;

import org.springframework.core.io.Resource;

public record StoredMedia(Resource resource, ImageFormat format) {}
