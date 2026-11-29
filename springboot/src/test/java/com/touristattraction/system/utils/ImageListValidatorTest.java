package com.touristattraction.system.utils;

import com.touristattraction.system.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ImageListValidatorTest {

    @Test
    void acceptsLocalAndHttpsImagesAndDeduplicates() {
        String raw = "[\"/files/images/a.png\", \"https://example.com/b.jpg\", \"/files/images/a.png\"]";
        String result = ImageListValidator.validate(raw);
        assertNotNull(result);
        assertTrue(result.contains("/files/images/a.png"));
        assertTrue(result.contains("https://example.com/b.jpg"));
        assertEquals(2, result.split(",").length);
    }

    @Test
    void rejectsDangerousProtocols() {
        assertThrows(BusinessException.class,
                () -> ImageListValidator.validate("[\"javascript:alert(1)\"]"));
        assertThrows(BusinessException.class,
                () -> ImageListValidator.validate("[\"//evil.com/a.png\"]"));
        assertThrows(BusinessException.class,
                () -> ImageListValidator.validate("[\"data:image/svg+xml;base64,xxx\"]"));
    }

    @Test
    void rejectsMoreThanNineImages() {
        String raw = IntStream.range(0, 10)
                .mapToObj(i -> "\"/files/images/" + i + ".png\"")
                .collect(Collectors.joining(",", "[", "]"));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> ImageListValidator.validate(raw));
        assertEquals(400, ex.getCode());
    }

    @Test
    void emptyAndNullMeanNoImages() {
        assertNull(ImageListValidator.validate(null));
        assertNull(ImageListValidator.validate("[]"));
        assertNull(ImageListValidator.validate(""));
    }
}
