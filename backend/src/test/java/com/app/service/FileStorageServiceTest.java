package com.app.service;

import com.app.config.AppProperties;
import com.app.dto.response.LotImageResponse;
import com.app.entity.LotImage;
import com.app.entity.ParkingLot;
import com.app.exception.BadRequestException;
import com.app.exception.PayloadTooLargeException;
import com.app.mapper.LotMapper;
import com.app.repository.LotImageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Mock private LotImageRepository lotImageRepository;
    @Mock private LotService lotService;

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getUpload().setDir(tempDir.toString());
        props.getUpload().setMaxImagesPerLot(5);
        props.getUpload().setMaxFileSizeBytes(5_242_880L);
        fileStorageService = new FileStorageService(props, lotImageRepository, lotService, new LotMapper());
    }

    @Test
    void uploadImage_validJpg_storesWithUuidAndSanitizesTraversal() {
        ParkingLot lot = ParkingLot.builder().id(1L).build();
        when(lotService.requireOwnedLot(2L, 1L)).thenReturn(lot);
        when(lotImageRepository.countByLotId(1L)).thenReturn(0);
        when(lotImageRepository.save(any(LotImage.class))).thenAnswer(inv -> {
            LotImage img = inv.getArgument(0);
            img.setId(5L);
            return img;
        });

        MockMultipartFile file = new MockMultipartFile(
                "file", "../../evil.jpg", "image/jpeg", "fake-jpg-bytes".getBytes()
        );

        LotImageResponse res = fileStorageService.uploadImage(2L, 1L, file);

        assertThat(res.fileName()).endsWith(".jpg");
        assertThat(res.fileName()).doesNotContain("..");
        assertThat(Files.exists(tempDir.resolve(res.fileName()))).isTrue();
    }

    @Test
    void uploadImage_pdf_throwsBadRequest() {
        when(lotService.requireOwnedLot(2L, 1L)).thenReturn(ParkingLot.builder().id(1L).build());
        when(lotImageRepository.countByLotId(1L)).thenReturn(0);

        MockMultipartFile file = new MockMultipartFile(
                "file", "doc.pdf", "application/pdf", "pdf-bytes".getBytes()
        );

        assertThatThrownBy(() -> fileStorageService.uploadImage(2L, 1L, file))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void uploadImage_tooLarge_throwsPayloadTooLarge() {
        when(lotService.requireOwnedLot(2L, 1L)).thenReturn(ParkingLot.builder().id(1L).build());
        when(lotImageRepository.countByLotId(1L)).thenReturn(0);

        byte[] big = new byte[5_242_881];
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", big);

        assertThatThrownBy(() -> fileStorageService.uploadImage(2L, 1L, file))
                .isInstanceOf(PayloadTooLargeException.class);
    }

    @Test
    void uploadImage_exceedsMax5_throwsBadRequest() {
        when(lotService.requireOwnedLot(2L, 1L)).thenReturn(ParkingLot.builder().id(1L).build());
        when(lotImageRepository.countByLotId(1L)).thenReturn(5);

        MockMultipartFile file = new MockMultipartFile("file", "6th.jpg", "image/jpeg", "bytes".getBytes());

        assertThatThrownBy(() -> fileStorageService.uploadImage(2L, 1L, file))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void loadFile_pathTraversal_throwsBadRequest() {
        assertThatThrownBy(() -> fileStorageService.loadFile("../secret.txt"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void loadFile_andDeleteImage_workForStoredFile() throws Exception {
        Path file = tempDir.resolve("test-img.png");
        Files.write(file, "png-bytes".getBytes());

        LotImage img = LotImage.builder()
                .id(10L).fileName("test-img.png").contentType("image/png").build();
        when(lotImageRepository.findByFileName("test-img.png")).thenReturn(Optional.of(img));

        FileStorageService.LoadedFile loaded = fileStorageService.loadFile("test-img.png");
        assertThat(loaded.contentType()).isEqualTo("image/png");
        assertThat(loaded.resource().exists()).isTrue();

        when(lotService.requireOwnedLot(2L, 1L)).thenReturn(ParkingLot.builder().id(1L).build());
        when(lotImageRepository.findByIdAndLotId(10L, 1L)).thenReturn(Optional.of(img));
        fileStorageService.deleteImage(2L, 1L, 10L);
        assertThat(Files.exists(file)).isFalse();
        verify(lotImageRepository).delete(img);
    }
}
