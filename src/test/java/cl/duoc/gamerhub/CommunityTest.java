package cl.duoc.gamerhub;

import cl.duoc.gamerhub.repository.EventRepository;
import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.service.Administration;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=${TEST_DB_URL:jdbc:h2:mem:communitytest}",
    "spring.datasource.username=${TEST_DB_USERNAME:sa}",
    "spring.datasource.password=${TEST_DB_PASSWORD:}",
    "spring.jpa.hibernate.ddl-auto=${TEST_DB_DDL:create-drop}",
    "DEMO_PASSWORD=Only-test-password-123",
    "ADMIN_PASSWORD=Only-test-password-123"})
@AutoConfigureMockMvc
class CommunityTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EventRepository events;
    @Autowired AccountRepository accounts;
    @Autowired Administration administration;

    @Test
    void creationPersistsOwnerAndValidatesFields() throws Exception {
        String token = token("player1");
        Long id = publish(token);
        assertNotNull(events.findById(id).orElseThrow().getOwner());
        mvc.perform(get("/api/eventos/" + id + "/comunidad").header("Authorization", token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.owner").value(true));
        mvc.perform(get("/api/eventos/" + id + "/comunidad").header("Authorization", token("player2")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.owner").value(false));
        var form = publication();
        form.put("date", LocalDate.now().minusDays(1).toString());
        mvc.perform(post("/api/eventos").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(form))).andExpect(status().isBadRequest());
        form.put("date", LocalDate.now().plusDays(1).toString());
        form.put("title", " ");
        mvc.perform(post("/api/eventos").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(form))).andExpect(status().isBadRequest());
    }

    @Test
    void commentsAreEscapedAndOnlyTheirAuthorCanDeleteThem() throws Exception {
        String owner = token("player1"), other = token("player2");
        Long id = publish(owner);
        String attack = "<script>alert('xss')</script>";
        Long commentId = responseId(mvc.perform(post("/api/eventos/" + id + "/comentarios")
            .header("Authorization", other).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("body", attack))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        administration.moderate(commentId, true);
        mvc.perform(get("/eventos/" + id).session(session("player1")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("&lt;script&gt;")))
            .andExpect(content().string(not(containsString("<script>"))));
        mvc.perform(delete("/api/eventos/" + id + "/comentarios/" + commentId).header("Authorization", owner))
            .andExpect(status().isForbidden());
        mvc.perform(delete("/api/eventos/" + publish(owner) + "/comentarios/" + commentId).header("Authorization", other))
            .andExpect(status().isNotFound());
        mvc.perform(delete("/api/eventos/" + id + "/comentarios/" + commentId).header("Authorization", other))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/eventos/" + id + "/comunidad").header("Authorization", owner))
            .andExpect(jsonPath("$.commentCount").value(0));
    }

    @Test
    void ratingsUpdateOneVotePerAccountAndRejectInvalidScores() throws Exception {
        String owner = token("player1"), other = token("player2");
        Long id = publish(owner);
        rate(id, owner, 2);
        rate(id, owner, 5);
        rate(id, other, 3);
        mvc.perform(get("/api/eventos/" + id + "/comunidad").header("Authorization", owner))
            .andExpect(jsonPath("$.average").value(4.0)).andExpect(jsonPath("$.ratingCount").value(2))
            .andExpect(jsonPath("$.ownRating").value(5));
        for (int score : new int[]{0, 6, -1}) {
            mvc.perform(put("/api/eventos/" + id + "/valoracion").header("Authorization", owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"score\":" + score + "}"))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void imageUploadPersistsBytesAndRequiresOwnership() throws Exception {
        String owner = token("player1"), other = token("player2");
        Long id = publish(owner);
        Long mediaId = responseId(mvc.perform(multipart("/api/eventos/" + id + "/media")
            .file(photo()).param("caption", "La final").header("Authorization", owner))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        byte[] bytes = mvc.perform(get("/api/eventos/" + id + "/media/" + mediaId).header("Authorization", other))
            .andExpect(status().isOk()).andExpect(content().contentType("image/png"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andReturn().getResponse().getContentAsByteArray();
        assertNotNull(ImageIO.read(new java.io.ByteArrayInputStream(bytes)));
        mvc.perform(get("/api/eventos/" + id + "/media/" + mediaId)).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/eventos/" + id + "/media").file(photo()).param("caption", "Ajena")
            .header("Authorization", other)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/eventos/" + id + "/media/" + mediaId).header("Authorization", other))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/eventos/" + publish(owner) + "/media/" + mediaId).header("Authorization", owner))
            .andExpect(status().isNotFound());
        mvc.perform(delete("/api/eventos/" + id + "/media/" + mediaId).header("Authorization", owner))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/eventos/" + id + "/media/" + mediaId).header("Authorization", owner))
            .andExpect(status().isNotFound());
    }

    @Test
    void mediaRejectsDisguisedFilesOversizeImagesAndNinthUpload() throws Exception {
        String owner = token("player1");
        Long id = publish(owner);
        for (MockMultipartFile file : new MockMultipartFile[]{
            new MockMultipartFile("file", "fake.png", "image/png", "<script>bad</script>".getBytes(StandardCharsets.UTF_8)),
            new MockMultipartFile("file", "fake.mp4", "video/mp4", new byte[100]),
            new MockMultipartFile("file", "image.svg", "image/svg+xml", "<svg/>".getBytes(StandardCharsets.UTF_8)),
            new MockMultipartFile("file", "big.png", "image/png", new byte[2 * 1024 * 1024 + 1]),
            new MockMultipartFile("file", "big.mp4", "video/mp4", new byte[6 * 1024 * 1024 + 1]),
            new MockMultipartFile("file", "empty.png", "image/png", new byte[0])}) {
            mvc.perform(multipart("/api/eventos/" + id + "/media").file(file).param("caption", "Foto")
                .header("Authorization", owner)).andExpect(status().isBadRequest());
        }
        for (int i = 0; i < 8; i++) {
            mvc.perform(multipart("/api/eventos/" + id + "/media").file(photo()).param("caption", "Foto " + i)
                .header("Authorization", owner)).andExpect(status().isCreated());
        }
        mvc.perform(multipart("/api/eventos/" + id + "/media").file(photo()).param("caption", "Novena")
            .header("Authorization", owner)).andExpect(status().isBadRequest());
    }

    @Test
    void mp4SupportsAuthenticatedRangeRequests() throws Exception {
        String owner = token("player1");
        Long id = publish(owner);
        byte[] mp4 = ByteBuffer.allocate(32).putInt(24).put("ftypisom".getBytes(StandardCharsets.US_ASCII))
            .putInt(0).put("isommp42".getBytes(StandardCharsets.US_ASCII))
            .putInt(8).put("mdat".getBytes(StandardCharsets.US_ASCII)).array();
        Long mediaId = responseId(mvc.perform(multipart("/api/eventos/" + id + "/media")
            .file(new MockMultipartFile("file", "clip.mp4", "video/mp4", mp4)).param("caption", "Clip")
            .header("Authorization", owner)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        mvc.perform(get("/api/eventos/" + id + "/media/" + mediaId).header("Authorization", owner).header("Range", "bytes=0-7"))
            .andExpect(status().isPartialContent()).andExpect(header().string("Content-Range", "bytes 0-7/32"))
            .andExpect(content().bytes(java.util.Arrays.copyOf(mp4, 8)));
    }

    @Test
    void sharingOnlyOwnEventsIsIdempotentAndBuildsSafeSocialLinks() throws Exception {
        String owner = token("player1"), other = token("player2");
        Long id = publish(owner);
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/eventos/" + id + "/compartir").header("Authorization", owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"channel\":\"sitio\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.url").value("/comunidad"));
        }
        var feed = json.readTree(mvc.perform(get("/api/comunidad").header("Authorization", other))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        int matches = 0;
        for (var item : feed) if (item.get("eventId").asLong() == id) matches++;
        assertEquals(1, matches);
        mvc.perform(get("/comunidad").session(session("player2"))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Encuentro de prueba")));
        mvc.perform(post("/api/eventos/" + id + "/compartir").header("Authorization", other)
            .contentType(MediaType.APPLICATION_JSON).content("{\"channel\":\"sitio\"}"))
            .andExpect(status().isForbidden());
        for (String channel : new String[]{"whatsapp", "facebook", "x"}) {
            mvc.perform(post("/api/eventos/" + id + "/compartir").header("Authorization", owner)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("channel", channel))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.url", startsWith("https://")))
                .andExpect(jsonPath("$.url", containsString("localhost%3A8080%2Feventos%2F" + id)));
        }
        mvc.perform(post("/api/eventos/" + id + "/compartir").header("Authorization", owner)
            .contentType(MediaType.APPLICATION_JSON).content("{\"channel\":\"https://evil.test\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void newPrivateRoutesRejectAnonymousRequestsAndCookieOnlyApiAccess() throws Exception {
        for (String path : new String[]{"/comunidad", "/eventos/nuevo", "/eventos/1/media/1"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection());
        }
        for (String path : new String[]{"/api/comunidad", "/api/eventos/1/comunidad", "/api/eventos/1/media/1"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).session(session("player1"))).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/eventos").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(publication()))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/eventos/1/comentarios").contentType(MediaType.APPLICATION_JSON)
            .content("{\"body\":\"Hola\"}")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/eventos/1/valoracion").contentType(MediaType.APPLICATION_JSON)
            .content("{\"score\":5}")).andExpect(status().isUnauthorized());
    }

    @Test
    void webFormsRenderAndMutationsRequireCsrf() throws Exception {
        var session = session("player1");
        String owner = token("player1");
        Long id = publish(owner);
        mvc.perform(get("/eventos/nuevo").session(session)).andExpect(status().isOk());
        mvc.perform(get("/eventos/" + id).session(session)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Comparte tu evento")));
        for (String path : new String[]{"/eventos/nuevo", "/eventos/" + id + "/comentarios",
            "/eventos/" + id + "/valoracion", "/eventos/" + id + "/compartir"}) {
            mvc.perform(post(path).session(session)).andExpect(status().isForbidden());
        }
        mvc.perform(multipart("/eventos/" + id + "/media").file(photo()).session(session).param("caption", "Foto"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/eventos/" + id + "/comentarios").session(session).with(csrf()).param("body", "Hola comunidad"))
            .andExpect(redirectedUrl("/eventos/" + id))
            .andExpect(flash().attribute("success", "Comentario enviado a moderación."));
        mvc.perform(post("/eventos/" + id + "/valoracion").session(session).with(csrf()).param("score", "4"))
            .andExpect(redirectedUrl("/eventos/" + id));
        mvc.perform(multipart("/eventos/" + id + "/media").file(photo()).session(session).with(csrf()).param("caption", "Foto"))
            .andExpect(redirectedUrl("/eventos/" + id));
        mvc.perform(get("/eventos/" + id).session(session)).andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Hola comunidad"))))
            .andExpect(content().string(containsString("<img")));
        mvc.perform(post("/eventos/" + id + "/compartir").session(session).with(csrf()).param("channel", "sitio"))
            .andExpect(redirectedUrl("/comunidad"));
        mvc.perform(post("/eventos/" + id + "/compartir").session(session).with(csrf()).param("channel", "whatsapp"))
            .andExpect(redirectedUrlPattern("https://wa.me/**"));
    }

    @Test
    void publicationFormSavesAndInvalidInputKeepsForm() throws Exception {
        var session = session("player1");
        mvc.perform(post("/eventos/nuevo").session(session).with(csrf())
            .param("title", "").param("category", "Esports")).andExpect(status().isOk())
            .andExpect(model().attributeHasErrors("publication"));
        var request = post("/eventos/nuevo").session(session).with(csrf());
        publication().forEach((key, value) -> request.param(key, value.toString()));
        mvc.perform(request).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("/eventos/*"));
    }

    @Test
    void commentsValidateLengthAndPagination() throws Exception {
        String owner = token("player1");
        Long id = publish(owner);
        for (String body : new String[]{" ", "x".repeat(1001)}) {
            mvc.perform(post("/api/eventos/" + id + "/comentarios").header("Authorization", owner)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("body", body))))
                .andExpect(status().isBadRequest());
        }
        for (int i = 0; i < 21; i++) {
            var response = mvc.perform(post("/api/eventos/" + id + "/comentarios").header("Authorization", owner)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("body", "Comentario " + i))))
                .andExpect(status().isCreated()).andReturn();
            administration.moderate(responseId(response.getResponse().getContentAsString()), true);
        }
        mvc.perform(get("/api/eventos/" + id + "/comunidad").header("Authorization", owner))
            .andExpect(jsonPath("$.comments", hasSize(20))).andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/api/eventos/" + id + "/comunidad?page=1").header("Authorization", owner))
            .andExpect(jsonPath("$.comments", hasSize(1))).andExpect(jsonPath("$.hasNext").value(false));
        mvc.perform(get("/api/eventos/" + id + "/comunidad?page=-1").header("Authorization", owner))
            .andExpect(status().isBadRequest());
    }

    @Test
    void onlyAdministratorsCanReviewCommentsAndPublishingRequiresApproval() throws Exception {
        var admin = session("admin");
        var player = session("player2");
        var token = token("player2");
        long event = publish(token);
        var discussion = "/api/eventos/" + event + "/comunidad";
        long comment = responseId(mvc.perform(post("/api/eventos/" + event + "/comentarios")
            .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"body\":\"Nos vemos en la final\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String decision = "/admin/comentarios/" + comment;

        mvc.perform(get("/admin")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin").session(player)).andExpect(status().isForbidden());
        mvc.perform(get("/admin").session(admin)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Nos vemos en la final")));
        mvc.perform(get(discussion).header("Authorization", token)).andExpect(jsonPath("$.commentCount").value(0));
        mvc.perform(post(decision).session(player).with(csrf()).param("approve", "true")).andExpect(status().isForbidden());
        mvc.perform(post(decision).session(admin).param("approve", "true")).andExpect(status().isForbidden());
        mvc.perform(post(decision).session(admin).with(csrf()).param("approve", "true")).andExpect(redirectedUrl("/admin"));
        mvc.perform(get(discussion).header("Authorization", token)).andExpect(jsonPath("$.commentCount").value(1));
        mvc.perform(post(decision).session(admin).with(csrf()).param("approve", "false")).andExpect(redirectedUrl("/admin"));
        mvc.perform(get(discussion).header("Authorization", token)).andExpect(jsonPath("$.commentCount").value(0));
    }

    @Test
    void changingUserAccessTakesEffectForExistingSessionsAndTokens() throws Exception {
        var admin = session("admin");
        var member = session("player3");
        var token = token("player3");
        long userId = accounts.findByEmail("player3@gamerhub.test").orElseThrow().getId();
        String update = "/admin/usuarios/" + userId;

        try {
            mvc.perform(post(update).session(admin).with(csrf()).param("administrator", "true").param("enabled", "true"))
                .andExpect(redirectedUrl("/admin"));
            mvc.perform(get("/admin").session(member)).andExpect(status().isOk());
            mvc.perform(post(update).session(member).with(csrf())).andExpect(status().isForbidden());
            mvc.perform(post(update).session(admin).with(csrf())).andExpect(redirectedUrl("/admin"));
            mvc.perform(get("/perfil").session(member)).andExpect(status().isForbidden());
            mvc.perform(get("/api/eventos/1").header("Authorization", token)).andExpect(status().isUnauthorized());
            mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"player3@gamerhub.test\",\"password\":\"Only-test-password-123\"}"))
                .andExpect(status().isUnauthorized());
        } finally {
            mvc.perform(post(update).session(admin).with(csrf()).param("enabled", "true"))
                .andExpect(redirectedUrl("/admin"));
        }
        mvc.perform(get("/admin").session(member)).andExpect(status().isForbidden());
    }

    private Map<String, Object> publication() {
        return new java.util.HashMap<>(Map.of("title", "Encuentro de prueba", "category", "Esports",
            "location", "Santiago", "address", "Av. Central 100", "date", LocalDate.now().plusDays(3).toString(),
            "time", "18:30", "description", "Una tarde de juegos.", "organizer", "Comunidad local",
            "services", "Cafetería", "exhibitors", "Jugadores"));
    }
    private Long publish(String token) throws Exception {
        return responseId(mvc.perform(post("/api/eventos").header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(publication())))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }
    private Long responseId(String response) throws Exception { return json.readTree(response).get("id").asLong(); }
    private String token(String player) throws Exception {
        String response = mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("email", player + "@gamerhub.test", "password", "Only-test-password-123"))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(response).get("token").asString();
    }
    private MockHttpSession session(String player) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf()).param("username", player + "@gamerhub.test")
            .param("password", "Only-test-password-123")).andExpect(redirectedUrl("/eventos"))
            .andReturn().getRequest().getSession(false);
    }
    private MockMultipartFile photo() throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB), "png", output);
        return new MockMultipartFile("file", "foto.png", "image/png", output.toByteArray());
    }
    private void rate(Long id, String token, int score) throws Exception {
        mvc.perform(put("/api/eventos/" + id + "/valoracion").header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"score\":" + score + "}"))
            .andExpect(status().isNoContent());
    }
}
