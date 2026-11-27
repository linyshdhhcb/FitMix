package com.fitmix.analysis.application;

import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.provider.domain.GeneratedImage;
import com.fitmix.provider.domain.ReferenceImage;
import com.fitmix.provider.domain.ReferenceImageRole;
import org.springframework.core.io.ClassPathResource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

final class AnalysisOutputStyle {
    private AnalysisOutputStyle() { }

    static List<ReferenceImage> references(AnalysisResultType type, ReferenceImage source) {
        return switch (type) {
            case BACKGROUND -> List.of(source);
            case GARMENT -> List.of(source, reference("costume/covers/AUT-0001.webp", "image/webp"));
            case POSE -> List.of(source, reference("pose/covers/full_sexy_P001_front.jpg", "image/jpeg"));
        };
    }

    private static ReferenceImage reference(String path, String mediaType) {
        try (var stream = new ClassPathResource("analysis-style/" + path).getInputStream()) {
            return ReferenceImage.inline(stream.readAllBytes(), mediaType, ReferenceImageRole.STYLE);
        } catch (IOException exception) {
            throw new UncheckedIOException("Missing analysis style reference: " + path, exception);
        }
    }

    static void verify(AnalysisResultType type, GeneratedImage generated) {
        if (type == AnalysisResultType.BACKGROUND) return;
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(generated.content()));
            if (image == null || image.getHeight() <= image.getWidth()
                    || (type == AnalysisResultType.POSE && !looksLikeLineArt(image))) {
                throw new AnalysisStyleMismatchException();
            }
        } catch (IOException exception) {
            throw new AnalysisStyleMismatchException(exception);
        }
    }

    private static boolean looksLikeLineArt(BufferedImage image) {
        int samples = 0;
        int light = 0;
        int dark = 0;
        int colored = 0;
        for (int y = 0; y < image.getHeight(); y += 3) {
            for (int x = 0; x < image.getWidth(); x += 3) {
                int pixel = image.getRGB(x, y);
                int red = (pixel >>> 16) & 0xff;
                int green = (pixel >>> 8) & 0xff;
                int blue = pixel & 0xff;
                int min = Math.min(red, Math.min(green, blue));
                int max = Math.max(red, Math.max(green, blue));
                samples++;
                if (min >= 235 && (pixel >>> 24) >= 250) light++;
                if (max <= 125) dark++;
                if (max - min > 16) colored++;
            }
        }
        // An inexpensive guard against photo-like outputs, blank images and colored scenes.
        return light >= samples * 0.65 && dark >= samples * 0.001
                && dark <= samples * 0.25 && colored <= samples * 0.02;
    }
}
