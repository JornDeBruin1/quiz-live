package com.pubquiz.backend.controller;

import com.pubquiz.backend.api.MediaApi;
import com.pubquiz.backend.api.model.MediaResponse;
import com.pubquiz.backend.service.MediaStorageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class MediaController implements MediaApi {

    private final MediaStorageService mediaStorageService;

    public MediaController(MediaStorageService mediaStorageService) {
        this.mediaStorageService = mediaStorageService;
    }

    @Override
    public ResponseEntity<MediaResponse> uploadMedia(MultipartFile file) {
        MediaStorageService.StoredMedia media = mediaStorageService.store(file);
        return ResponseEntity.ok(new MediaResponse()
                .mediaType(media.mediaType())
                .mediaUrl(media.mediaUrl()));
    }
}
