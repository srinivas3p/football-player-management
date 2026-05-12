package com.example.footballplayermanagement;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class PlayerService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "name",
            "team",
            "position",
            "goalsScored",
            "assists"
    );

    private final PlayerRepository playerRepository;
    private final ApplicationEventPublisher applicationEventPublisher;

    public PlayerService(PlayerRepository playerRepository, ApplicationEventPublisher applicationEventPublisher) {
        this.playerRepository = playerRepository;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Transactional(readOnly = true)
    public Page<Player> getPlayers(String name,
                                   String team,
                                   Position position,
                                   String sortBy,
                                   String sortDirection,
                                   @NonNull Pageable pageable) {
        Pageable sortedPageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                buildSort(sortBy, sortDirection)
        );
        return playerRepository.findAll(buildSpecification(name, team, position), sortedPageable);
    }

    @Transactional(readOnly = true)
    public List<String> getDistinctTeams() {
        return playerRepository.findDistinctTeams();
    }

    @Transactional(readOnly = true)
    public Player getPlayerById(@NonNull Long id) {
        return getRequiredPlayer(id);
    }

    @Transactional
    public Player createPlayer(@NonNull Player player) {
        Player savedPlayer = playerRepository.save(player);
        publishActivity(PlayerActivityType.CREATED, savedPlayer);
        return savedPlayer;
    }

    @Transactional
    public Player updatePlayer(@NonNull Long id, @NonNull Player playerDetails) {
        Player player = getRequiredPlayer(id);
        player.setName(playerDetails.getName());
        player.setTeam(playerDetails.getTeam());
        player.setPosition(playerDetails.getPosition());
        player.setGoalsScored(playerDetails.getGoalsScored());
        player.setAssists(playerDetails.getAssists());

        Player updatedPlayer = playerRepository.save(player);
        publishActivity(PlayerActivityType.UPDATED, updatedPlayer);
        return updatedPlayer;
    }

    @Transactional
    public void deletePlayer(@NonNull Long id) {
        Player player = getRequiredPlayer(id);
        playerRepository.delete(player);
        publishActivity(PlayerActivityType.DELETED, player);
    }

    @Transactional(readOnly = true)
    public long getTotalPlayers() {
        return playerRepository.count();
    }

    private Player getRequiredPlayer(Long id) {
        return playerRepository.findById(id)
                .orElseThrow(() -> new PlayerNotFoundException(id));
    }

    private Specification<Player> buildSpecification(String name, String team, Position position) {
        return Specification.where(nameContains(name))
                .and(teamEquals(team))
                .and(positionEquals(position));
    }

    private Specification<Player> nameContains(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }

        String normalizedName = name.trim().toLowerCase(Locale.ROOT);
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), "%" + normalizedName + "%");
    }

    private Specification<Player> teamEquals(String team) {
        if (team == null || team.isBlank()) {
            return null;
        }

        String normalizedTeam = team.trim().toLowerCase(Locale.ROOT);
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(criteriaBuilder.lower(root.get("team")), normalizedTeam);
    }

    private Specification<Player> positionEquals(Position position) {
        if (position == null) {
            return null;
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("position"), position);
    }

    private Sort buildSort(String sortBy, String sortDirection) {
        String resolvedSortBy = sortBy == null || sortBy.isBlank() ? "id" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(resolvedSortBy)) {
            throw new IllegalArgumentException("Unsupported sort field: " + resolvedSortBy);
        }

        Sort.Direction direction;
        if (sortDirection == null || sortDirection.isBlank() || "asc".equalsIgnoreCase(sortDirection)) {
            direction = Sort.Direction.ASC;
        } else if ("desc".equalsIgnoreCase(sortDirection)) {
            direction = Sort.Direction.DESC;
        } else {
            throw new IllegalArgumentException("Unsupported sort direction: " + sortDirection);
        }

        List<Sort.Order> orders = new java.util.ArrayList<>();
        orders.add(new Sort.Order(direction, resolvedSortBy));
        if (!"id".equals(resolvedSortBy)) {
            orders.add(new Sort.Order(Sort.Direction.ASC, "id"));
        }
        return Sort.by(orders);
    }

    private void publishActivity(PlayerActivityType activityType, Player player) {
        applicationEventPublisher.publishEvent(new PlayerActivityEvent(activityType, player, java.time.Instant.now()));
    }
}