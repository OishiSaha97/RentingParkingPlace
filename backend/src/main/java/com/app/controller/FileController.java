package com.app.controller;

import com.app.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Tag(name = "Files", description = "Serve uploaded parking lot images")
public class FileController {

    private final FileStorageService fileStorageService;

    @Operation(summary = "Serve an uploaded lot image by filename")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Image file"),
            @ApiResponse(responseCode = "400", description = "Invalid filename"),
            @ApiResponse(responseCode = "404", description = "File not found")
    })
    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> serveFile(@PathVariable String filename) {
        FileStorageService.LoadedFile loaded = fileStorageService.loadFile(filename);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .body(loaded.resource());
    }
}
