package com.factory.andon.web;

import com.factory.andon.model.RepairPhoto;
import com.factory.andon.repo.DraftRepository;
import com.factory.andon.repo.PhotoRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class PhotoController {
    private final PhotoRepository photos;
    private final DraftRepository drafts;
    private final PhotoStore store;

    public PhotoController(PhotoRepository photos, DraftRepository drafts, PhotoStore store) {
        this.photos = photos;
        this.drafts = drafts;
        this.store = store;
    }

    @GetMapping("/photos/{id}")
    public ResponseEntity<Resource> photo(@PathVariable Long id, Authentication auth) {
        RepairPhoto p = photos.findById(id).orElse(null);
        if (p == null) return ResponseEntity.notFound().build();
        boolean staff = auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_VIEWER"));
        if (!staff && (p.getDraftToken() == null || drafts.findById(p.getDraftToken())
                .filter(d -> d.getUsername().equals(auth.getName())).isEmpty())) {
            return ResponseEntity.notFound().build();
        }
        Path file = store.path(p.getFileName());
        if (!Files.isRegularFile(file)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
            .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
            .body(new FileSystemResource(file));
    }
}
