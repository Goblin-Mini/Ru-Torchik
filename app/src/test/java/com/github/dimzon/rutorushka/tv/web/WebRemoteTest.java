package com.github.dimzon.rutorushka.tv.web;

import com.github.dimzon.rutorushka.tv.data.TorrentItem;
import com.github.dimzon.rutorushka.tv.web.dto.WebActionResponse;
import com.github.dimzon.rutorushka.tv.web.dto.WebCategory;
import com.github.dimzon.rutorushka.tv.web.dto.WebComment;
import com.github.dimzon.rutorushka.tv.web.dto.WebConfig;
import com.github.dimzon.rutorushka.tv.web.dto.WebError;
import com.github.dimzon.rutorushka.tv.web.dto.WebHistoryRemoveRequest;
import com.github.dimzon.rutorushka.tv.web.dto.WebItemRequest;
import com.github.dimzon.rutorushka.tv.web.dto.WebListResponse;
import com.github.dimzon.rutorushka.tv.web.dto.WebSection;
import com.github.dimzon.rutorushka.tv.web.dto.WebSortOption;
import com.github.dimzon.rutorushka.tv.web.dto.WebTorrentDetails;
import com.github.dimzon.rutorushka.tv.web.dto.WebTorrentItem;
import com.google.gson.Gson;

import org.junit.Test;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.Response;
import fi.iki.elonen.NanoHTTPD.Response.Status;
import io.nayuki.qrcodegen.QrCode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class WebRemoteTest {
    @Test
    public void serverUsesAssignedPort() {
        assertEquals(61616, WebRemoteServer.PORT);
    }

    @Test
    public void tokensAreUrlSafeAndUnique() {
        Set<String> tokens = new HashSet<>();
        for (int index = 0; index < 100; index++) {
            String token = WebRemoteSettings.generateToken();
            assertEquals(22, token.length());
            assertTrue(token.matches("[A-Za-z0-9_-]+"));
            tokens.add(token);
        }
        assertEquals(100, tokens.size());
    }

    @Test
    public void tokenPathRejectsMismatchedTokens() {
        assertEquals("", WebRemoteServer.pathWithinToken("/abc", "abc"));
        assertEquals("api/config",
                WebRemoteServer.pathWithinToken("/abc/api/config", "abc"));
        assertNull(WebRemoteServer.pathWithinToken("/wrong/api/config", "abc"));
        assertNull(WebRemoteServer.pathWithinToken("/abcother/api/config", "abc"));
        assertNull(WebRemoteServer.pathWithinToken(null, "abc"));
    }

    @Test
    public void responsesDisableCaching() {
        Response response = NanoHTTPD.newFixedLengthResponse(Status.OK,
                "application/json; charset=utf-8", "{}");
        WebRemoteServer.noStore(response);
        assertEquals("no-store", response.getHeader("Cache-Control"));
        assertEquals("no-cache", response.getHeader("Pragma"));
    }

    @Test
    public void listAndRequestDtosUseNumericIdContract() {
        WebTorrentItem item = new WebTorrentItem(1, "title", "1 GB", "2", "3", "", true);
        String json = new Gson().toJson(new WebListResponse(
                Collections.singletonList(item), true));
        assertTrue(json.contains("\"hasMore\":true"));
        assertTrue(json.contains("\"favorite\":true"));
        assertTrue(json.contains("\"id\":1"));
        assertFalse(json.contains("detailUrl"));

        WebItemRequest request = new Gson().fromJson(
                "{\"id\":1,\"item\":{\"id\":1,\"title\":\"title\"}}",
                WebItemRequest.class);
        assertNotNull(request.item);
        assertEquals(1, request.id);
        assertEquals(1, request.item.id);
    }

    @Test
    public void everyWebDtoIsKeptAndFullyAnnotated() throws Exception {
        Class<?>[] types = {
                WebCategory.class, WebSortOption.class, WebConfig.class,
                WebListResponse.class, WebComment.class, WebTorrentDetails.class,
                WebActionResponse.class, WebError.class, WebItemRequest.class,
                WebHistoryRemoveRequest.class, WebSection.class, WebTorrentItem.class
        };
        for (Class<?> type : types) {
            File source = new File("src/main/java/com/github/dimzon/rutorushka/tv/web/dto/"
                    + type.getSimpleName() + ".java");
            String text = new String(Files.readAllBytes(source.toPath()), StandardCharsets.UTF_8);
            assertTrue(type.getSimpleName() + " must be @Keep", text.contains("@Keep"));
            String[] lines = text.split("\\R");
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                boolean annotated = false;
                for (int index = 1; index < lines.length; index++) {
                    if (lines[index].matches(".*\\b" + field.getName() + "\\s*;.*")
                            && lines[index - 1].trim().startsWith("@SerializedName")) {
                        annotated = true;
                        break;
                    }
                }
                assertTrue(type.getSimpleName() + "." + field.getName()
                        + " must have @SerializedName", annotated);
            }
        }
    }

    @Test
    public void qrMatrixIsGeneratedForLocalUrl() {
        QrCode code = QrCode.encodeText("http://192.168.1.20:8088/token/", QrCode.Ecc.MEDIUM);
        assertTrue(code.size >= 21);
        int dark = 0;
        for (int y = 0; y < code.size; y++) {
            for (int x = 0; x < code.size; x++) {
                if (code.getModule(x, y)) {
                    dark++;
                }
            }
        }
        assertTrue(dark > 50);
    }

    @Test
    public void licenseNoticesAreBundled() throws Exception {
        File notices = new File("src/main/assets/THIRD_PARTY_NOTICES.txt");
        assertTrue(notices.isFile());
        String text = new String(Files.readAllBytes(notices.toPath()), StandardCharsets.UTF_8);
        assertTrue(text.contains("NanoHTTPD"));
        assertTrue(text.contains("qrcodegen"));
        assertTrue(text.contains("Copyright (c) Project Nayuki"));
    }

    @Test
    public void descriptionImagesAreRewrittenToLocalProxy() {
        String html = "<p>Text</p><img src=\"/uploads/poster.jpg\">";
        String result = WebApi.proxyDescriptionImages(html,
                "https://rutor.info/torrent/1");
        assertTrue(result.contains("api/image?url="));
        assertTrue(result.contains("rutor.info%2Fuploads%2Fposter.jpg")
                || result.contains("rutor.info/uploads/poster.jpg"));
        assertFalse(result.contains("<img src=\"/uploads/poster.jpg\">"));
    }
}
