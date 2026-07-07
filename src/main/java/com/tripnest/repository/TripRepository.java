package com.tripnest.repository;

import com.tripnest.entity.Trip;
import com.tripnest.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TripRepository extends JpaRepository<Trip, Long> {

    List<Trip> findByOwner(User owner);

    // Trips the user owns, plus trips they've been added to as a collaborator
    @Query("SELECT DISTINCT t FROM Trip t LEFT JOIN t.collaborators c " +
           "WHERE t.owner = :user OR c = :user " +
           "ORDER BY t.startDate ASC NULLS LAST")
    List<Trip> findAllVisibleToUser(@Param("user") User user);

    Optional<Trip> findByIdAndOwner(Long id, User owner);
}
