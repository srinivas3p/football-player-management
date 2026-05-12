package com.example.footballplayermanagement;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FootballPlayerManagementApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PlayerRepository playerRepository;

    @MockBean
    private JavaMailSender javaMailSender;

    @BeforeEach
    void setUp() {
        playerRepository.deleteAll();
        reset(javaMailSender);
    }

    @Test
    void contextLoads() {
    }

    @Test
    void getPlayersAppliesFiltersSortingAndPagination() throws Exception {
        createPlayer("Bukayo Saka", "Arsenal", Position.FORWARD, 18, 10);
        createPlayer("Kai Havertz", "Arsenal", Position.FORWARD, 12, 6);
        createPlayer("William Saliba", "Arsenal", Position.DEFENDER, 3, 1);
        createPlayer("Virgil van Dijk", "Liverpool", Position.DEFENDER, 4, 2);

        mockMvc.perform(get("/api/players")
                        .param("team", "Arsenal")
                        .param("position", "FORWARD")
                        .param("sortBy", "goalsScored")
                        .param("sortDirection", "desc")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Bukayo Saka"))
                .andExpect(jsonPath("$.content[0].goalsScored").value(18))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void createPlayerReturnsCreatedAndSendsNotification() throws Exception {
        Player player = new Player("Jude Bellingham", "Real Madrid", Position.MIDFIELDER, 14, 9);

        mockMvc.perform(post("/api/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(player)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Jude Bellingham"));

        verify(javaMailSender, timeout(1000)).send(any(SimpleMailMessage.class));
    }

    @Test
    void updatePlayerReturnsUpdatedAndSendsNotification() throws Exception {
        Player savedPlayer = createPlayer("Cole Palmer", "Chelsea", Position.MIDFIELDER, 10, 7);
        Player updatedPlayer = new Player("Cole Palmer", "Chelsea", Position.MIDFIELDER, 15, 11);

        mockMvc.perform(put("/api/players/{id}", savedPlayer.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedPlayer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalsScored").value(15))
                .andExpect(jsonPath("$.assists").value(11));

        verify(javaMailSender, timeout(1000)).send(any(SimpleMailMessage.class));
    }

    @Test
    void deletePlayerStillSucceedsWhenEmailFails() throws Exception {
        Player savedPlayer = createPlayer("Erling Haaland", "Manchester City", Position.FORWARD, 27, 5);
        doThrow(new MailSendException("Simulated SMTP failure"))
                .when(javaMailSender)
                .send(any(SimpleMailMessage.class));

        mockMvc.perform(delete("/api/players/{id}", savedPlayer.getId()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(javaMailSender, timeout(1000)).send(any(SimpleMailMessage.class));
        mockMvc.perform(get("/api/players/{id}", savedPlayer.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Player not found with id: " + savedPlayer.getId()));
    }

    @Test
    void getDashboardTotalReturnsPlayerCount() throws Exception {
        createPlayer("Aitana Bonmati", "Barcelona", Position.MIDFIELDER, 11, 13);
        createPlayer("Mary Earps", "PSG", Position.GOALKEEPER, 0, 0);

        mockMvc.perform(get("/api/players/dashboard/total"))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));
    }

    @Test
    void createPlayerWithInvalidInputReturnsValidationErrors() throws Exception {
        String payload = """
                {
                  "name": "",
                  "team": "",
                  "position": "FORWARD",
                  "goalsScored": -1,
                  "assists": -2
                }
                """;

        mockMvc.perform(post("/api/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.name").value("Name is required"))
                .andExpect(jsonPath("$.validationErrors.team").value("Team is required"))
                .andExpect(jsonPath("$.validationErrors.goalsScored").value("Goals scored must be 0 or more"))
                .andExpect(jsonPath("$.validationErrors.assists").value("Assists must be 0 or more"));
    }

    @Test
    void getPlayerByIdReturnsNotFoundForMissingPlayer() throws Exception {
        mockMvc.perform(get("/api/players/{id}", 9999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Player not found with id: 9999"));
    }

    private Player createPlayer(String name, String team, Position position, int goalsScored, int assists) {
        return playerRepository.save(new Player(name, team, position, goalsScored, assists));
    }
}