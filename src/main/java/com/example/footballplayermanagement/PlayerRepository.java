package com.example.footballplayermanagement;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long>, JpaSpecificationExecutor<Player> {

    @Query("SELECT DISTINCT p.team FROM Player p ORDER BY p.team ASC")
    List<String> findDistinctTeams();
}