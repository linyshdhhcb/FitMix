package com.fitmix.catalog.application;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.fitmix.catalog.domain.MaterialCatalog;
import com.fitmix.catalog.domain.MaterialCatalogItem;
import com.fitmix.catalog.domain.MaterialSlot;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MaterialCatalogService {
    private static final int MAX_INDEX_BYTES = 16 * 1024 * 1024;
    private static final int MAX_IMAGE_BYTES = 50 * 1024 * 1024;
    private static final Duration CACHE_TTL = Duration.ofMinutes(5);
    private static final Map<MaterialSlot, Source> SOURCES = Map.of(
            MaterialSlot.POSE, new Source("POSE-DB-01", "https://ai-pose-gallery.pages.dev"),
            MaterialSlot.GARMENT, new Source("COSTUME-DB-01", "https://ai-costume-gallery.pages.dev"),
            MaterialSlot.FACE, new Source("FACE REFERENCE", "https://ai-portrait-gallery.pages.dev")
    );

    private final RestClient client = RestClient.builder().build();
    private final ObjectMapper objectMapper;
    private final Map<String, CachedCatalog> cache = new ConcurrentHashMap<>();

    public MaterialCatalogService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public MaterialCatalog catalog(MaterialSlot slot, boolean includeAdult) {
        if (slot == MaterialSlot.BACKGROUND) {
            return new MaterialCatalog(slot, "FITMIX-BACKGROUNDS", "", List.of(), List.of());
        }
        Source source = SOURCES.get(slot);
        String key = slot.name() + ":" + includeAdult;
        CachedCatalog cached = cache.get(key);
        if (cached != null && cached.expiresAt().isAfter(Instant.now())) return cached.catalog();
        MaterialCatalog catalog = parse(slot, source, fetchIndex(slot, source.origin()));
        List<MaterialCatalogItem> visible = catalog.items().stream()
                .filter(item -> includeAdult || !item.adult()).toList();
        List<String> groups = visible.stream().map(MaterialCatalogItem::group)
                .filter(value -> value != null && !value.isBlank()).distinct().toList();
        MaterialCatalog result = new MaterialCatalog(slot, source.code(), source.origin(), groups, visible);
        cache.put(key, new CachedCatalog(result, Instant.now().plus(CACHE_TTL)));
        return result;
    }

    public FetchedMaterial fetchSelected(MaterialSlot slot, String id) {
        if (id == null || id.isBlank() || slot == MaterialSlot.BACKGROUND) {
            throw new MaterialCatalogException("图库素材选择无效");
        }
        MaterialCatalogItem item = catalog(slot, true).items().stream()
                .filter(candidate -> candidate.id().equals(id)).findFirst()
                .orElseThrow(() -> new MaterialCatalogException("图库素材不存在或已下架"));
        try {
            return client.get().uri(item.fullUrl()).exchange((request, response) -> {
                if (!response.getStatusCode().is2xxSuccessful()) {
                    throw new MaterialCatalogException("图库原图请求失败");
                }
                MediaType value = response.getHeaders().getContentType();
                byte[] content = response.getBody().readNBytes(MAX_IMAGE_BYTES + 1);
                if (content.length == 0 || content.length > MAX_IMAGE_BYTES) {
                    throw new MaterialCatalogException("图库原图为空或超过大小限制");
                }
                MediaType mediaType = value == null ? MediaType.IMAGE_PNG : value;
                String type = (mediaType.getType() + "/" + mediaType.getSubtype()).toLowerCase(Locale.ROOT);
                if (!List.of("image/jpeg", "image/png", "image/webp").contains(type)) type = "image/png";
                return new FetchedMaterial(slot.name().toLowerCase(Locale.ROOT) + "-" + item.id() + extension(type), type, content);
            });
        } catch (MaterialCatalogException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new MaterialCatalogException("无法读取图库原图", exception);
        }
    }

    private byte[] fetchIndex(MaterialSlot slot, String origin) {
        String path = slot == MaterialSlot.FACE ? "/data/images.js" : "/";
        try {
            byte[] bytes = client.get().uri(origin + path).retrieve().body(byte[].class);
            if (bytes == null || bytes.length == 0 || bytes.length > MAX_INDEX_BYTES) {
                throw new MaterialCatalogException("图库目录为空或超过大小限制");
            }
            return bytes;
        } catch (MaterialCatalogException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new MaterialCatalogException("无法读取图库目录", exception);
        }
    }

    private MaterialCatalog parse(MaterialSlot slot, Source source, byte[] page) {
        try {
            String text = new String(page, java.nio.charset.StandardCharsets.UTF_8);
            String marker = slot == MaterialSlot.FACE ? "window.GALLERY_IMAGES =" : "const D=";
            int markerIndex = text.indexOf(marker);
            if (markerIndex < 0) throw new MaterialCatalogException("图库格式发生变化：未找到目录标记");
            JsonNode rows = objectMapper.readTree(extractArray(text, markerIndex + marker.length()));
            if (rows == null || !rows.isArray()) throw new MaterialCatalogException("图库目录格式无效");
            return switch (slot) {
                case FACE -> parseFaces(rows, source);
                case POSE -> parsePoses(rows, source);
                case GARMENT -> parseGarments(rows, source);
                case BACKGROUND -> new MaterialCatalog(slot, "FITMIX-BACKGROUNDS", "", List.of(), List.of());
            };
        } catch (MaterialCatalogException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new MaterialCatalogException("解析图库目录失败", exception);
        }
    }

    private MaterialCatalog parsePoses(JsonNode rows, Source source) {
        List<MaterialCatalogItem> items = new ArrayList<>();
        LinkedHashSet<String> groups = new LinkedHashSet<>();
        for (JsonNode row : rows) {
            String id = text(row, "id");
            String full = text(row, "原寸");
            if (id.isBlank() || full.isBlank()) continue;
            String line = text(row, "系統");
            String group = text(row, "アングル");
            boolean adult = line.equals("全身1人・セクシー系") || line.equals("2人絡み") || (line.equals("上半身1人") && List.of("セクシー・露骨寄り系", "胸寄せ・谷間強調系").contains(text(row, "分類")));
            if (!adult) groups.add(group);
            items.add(new MaterialCatalogItem(MaterialSlot.POSE, id, group, text(row, "ポーズ名"), url(source.origin(), text(row, "サムネ")), url(source.origin(), full), adult, line.startsWith("2人") ? 2 : 1, line + " " + text(row, "ポーズ番号")));
        }
        return nonEmpty(new MaterialCatalog(MaterialSlot.POSE, source.code(), source.origin(), new ArrayList<>(groups), items));
    }

    private MaterialCatalog parseGarments(JsonNode rows, Source source) {
        List<MaterialCatalogItem> items = new ArrayList<>();
        LinkedHashSet<String> groups = new LinkedHashSet<>();
        for (JsonNode row : rows) {
            String id = text(row, "id");
            String full = text(row, "原寸");
            if (id.isBlank() || full.isBlank()) continue;
            String group = text(row, "カテゴリ");
            boolean adult = List.of("ランジェリー", "セクシー").contains(group);
            if (!adult) groups.add(group);
            items.add(new MaterialCatalogItem(MaterialSlot.GARMENT, id, group, text(row, "キーワード"), url(source.origin(), text(row, "サムネ")), url(source.origin(), full), adult, 1, ""));
        }
        return nonEmpty(new MaterialCatalog(MaterialSlot.GARMENT, source.code(), source.origin(), new ArrayList<>(groups), items));
    }

    private MaterialCatalog parseFaces(JsonNode rows, Source source) {
        List<MaterialCatalogItem> items = new ArrayList<>();
        LinkedHashSet<String> groups = new LinkedHashSet<>();
        for (JsonNode row : rows) {
            if (!text(row, "section").equals("face")) continue;
            String id = text(row, "id");
            String full = text(row, "full");
            if (id.isBlank() || full.isBlank()) continue;
            String group = text(row, "hair");
            groups.add(group);
            items.add(new MaterialCatalogItem(MaterialSlot.FACE, id, group, text(row, "style"), url(source.origin(), text(row, "thumb")), url(source.origin(), full), false, 1, ""));
        }
        return nonEmpty(new MaterialCatalog(MaterialSlot.FACE, source.code(), source.origin(), new ArrayList<>(groups), items));
    }

    private MaterialCatalog nonEmpty(MaterialCatalog catalog) {
        if (catalog.items().isEmpty()) throw new MaterialCatalogException("图库目录没有可用素材");
        return catalog;
    }

    private String text(JsonNode node, String key) { return node.path(key).asText(""); }
    private String extractArray(String text, int from) {
        int start = text.indexOf('[', from);
        if (start < 0) throw new MaterialCatalogException("图库目录格式无效");
        int depth = 0;
        boolean quoted = false;
        boolean escaped = false;
        for (int index = start; index < text.length(); index++) {
            char current = text.charAt(index);
            if (quoted) {
                if (escaped) escaped = false;
                else if (current == '\\') escaped = true;
                else if (current == '"') quoted = false;
                continue;
            }
            if (current == '"') quoted = true;
            else if (current == '[') depth++;
            else if (current == ']' && --depth == 0) return text.substring(start, index + 1);
        }
        throw new MaterialCatalogException("图库目录格式无效");
    }
    private String url(String origin, String path) { return URI.create(origin + "/").resolve(path).toString(); }
    private String extension(String mediaType) { return switch (mediaType) { case "image/jpeg" -> ".jpg"; case "image/webp" -> ".webp"; default -> ".png"; }; }
    private record Source(String code, String origin) { }
    private record CachedCatalog(MaterialCatalog catalog, Instant expiresAt) { }
}
